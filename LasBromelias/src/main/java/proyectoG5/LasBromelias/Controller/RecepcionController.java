package proyectoG5.LasBromelias.Controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import proyectoG5.LasBromelias.Domain.Cabaña;
import proyectoG5.LasBromelias.Domain.Pago;
import proyectoG5.LasBromelias.Domain.Reserva;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Service.CabañaService;
import proyectoG5.LasBromelias.Service.PagoService;
import proyectoG5.LasBromelias.Service.ReservaService;
import proyectoG5.LasBromelias.Service.UsuarioService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/recepcion/reservas")
public class RecepcionController {

    private final ReservaService reservaService;
    private final PagoService pagoService;
    private final CabañaService cabañaService;
    private final UsuarioService usuarioService;

    //Tabla de reservas de recepcion, con filtro por estado y por fechas
    @GetMapping
    public String listado(@RequestParam(required = false, defaultValue = "todas") String filtro,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                          Model model) {
        List<Reserva> reservas;
        try {
            reservas = reservaService.getReservasRecepcion(filtro, desde, hasta);
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorRecepcion", e.getMessage());
            desde = null;
            hasta = null;
            reservas = reservaService.getReservasRecepcion(filtro, null, null);
        }

        //Pago pendiente de revisar de cada reserva "por verificar"
        Map<Long, Pago> pagosPorVerificar = new HashMap<>();
        Map<Long, Boolean> vencidas = new HashMap<>();
        for (Reserva reserva : reservas) {
            vencidas.put(reserva.getId(), reservaService.estaVencida(reserva));
            if ("PAGO_POR_VERIFICAR".equals(reserva.getEstado())) {
                pagoService.getUltimoPagoPorVerificar(reserva.getId())
                        .ifPresent(pago -> pagosPorVerificar.put(reserva.getId(), pago));
            }
        }

        model.addAttribute("reservas", reservas);
        model.addAttribute("pagosPorVerificar", pagosPorVerificar);
        model.addAttribute("vencidas", vencidas);
        model.addAttribute("pagosPendientes", reservaService.getReservasPorEstado("PAGO_POR_VERIFICAR").size());
        model.addAttribute("cabanas", cabañaService.getCabanasDisponibles());
        model.addAttribute("filtro", filtro);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("hoy", LocalDate.now());
        return "Recepcion/listado";
    }

    //Reserva manual: el recepcionista puede crear reservas que no hayan sido solicitadas desde la pagina,
    //Puede agregar el nombre del cliente de forma manual
    @PostMapping("/crear")
    public String crear(@RequestParam(required = false) String nombreHuesped,
                        @RequestParam(required = false) Long cabanaId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntrada,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
                        @RequestParam(required = false) Integer cantidadHuespedes,
                        @RequestParam(required = false, defaultValue = "CRC") String moneda,
                        @RequestParam(required = false) String filtro,
                        @RequestParam(required = false) String desde,
                        @RequestParam(required = false) String hasta,
                        Principal principal,
                        RedirectAttributes redirectAttributes) {
        try {
            if (cabanaId == null) {
                throw new IllegalArgumentException("Debe elegir una cabaña.");
            }
            Cabaña cabana = new Cabaña();
            cabana.setId(cabanaId);

            Reserva reserva = new Reserva();
            reserva.setUsuario(getUsuario(principal));
            reserva.setCabana(cabana);
            reserva.setNombreHuesped(nombreHuesped);
            reserva.setFechaEntrada(fechaEntrada);
            reserva.setFechaSalida(fechaSalida);
            reserva.setCantidadHuespedes(cantidadHuespedes);
            reserva.setLlevaMascotas(false);
            reserva.setMoneda(moneda);
            reserva.setOrigen("MANUAL");

            Reserva nueva = reservaService.crearReserva(reserva);
            redirectAttributes.addFlashAttribute("mensajeRecepcion",
                    "Se creó la reserva " + nueva.getCodigo() + " a nombre de " + nueva.getNombreHuesped() + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {

            Map<String, Object> datos = new HashMap<>();
            datos.put("nombreHuesped", nombreHuesped);
            datos.put("cabanaId", cabanaId);
            datos.put("fechaEntrada", fechaEntrada);
            datos.put("fechaSalida", fechaSalida);
            datos.put("cantidadHuespedes", cantidadHuespedes);
            datos.put("moneda", moneda);
            redirectAttributes.addFlashAttribute("reservaManual", datos);
            redirectAttributes.addFlashAttribute("errorReservaManual", e.getMessage());
        }
        return volver(filtro, desde, hasta);
    }

    //Aceptar o rechazar el pago que reporto el cliente.
    //Al manejar solo efectivo o sinpe, debe utilizarse este sistema de confirmacion de pago.

    @PostMapping("/{idReserva:\\d+}/verificar-pago")
    public String verificarPago(@PathVariable Long idReserva,
                                @RequestParam String decision,
                                @RequestParam(required = false) String filtro,
                                @RequestParam(required = false) String desde,
                                @RequestParam(required = false) String hasta,
                                Principal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            if ("aprobar".equals(decision)) {
                pagoService.aprobarPago(idReserva, getUsuario(principal));
                redirectAttributes.addFlashAttribute("mensajeRecepcion", "Pago aceptado. La reserva quedó confirmada.");
            } else {
                pagoService.rechazarPago(idReserva, getUsuario(principal));
                redirectAttributes.addFlashAttribute("mensajeRecepcion", "Pago rechazado. La reserva volvió a pendiente de pago.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorRecepcion", e.getMessage());
        }
        return volver(filtro, desde, hasta);
    }


    //Pago realizado en el mostrador de recepcion si aun no se habia reportado por el cliente
    @PostMapping("/{idReserva:\\d+}/pago-mostrador")
    public String pagoMostrador(@PathVariable Long idReserva,
                                @RequestParam(required = false) String metodo,
                                @RequestParam(required = false) String numeroComprobante,
                                @RequestParam(required = false) String filtro,
                                @RequestParam(required = false) String desde,
                                @RequestParam(required = false) String hasta,
                                Principal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            pagoService.registrarPagoMostrador(idReserva, metodo, numeroComprobante, getUsuario(principal));
            redirectAttributes.addFlashAttribute("mensajeRecepcion", "Pago registrado. La reserva quedó confirmada.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorRecepcion", e.getMessage());
        }
        return volver(filtro, desde, hasta);
    }

    //Check-in, check-out y cancelar
    @PostMapping("/{idReserva:\\d+}/{accion:checkin|checkout|cancelar}")
    public String cambiarEstado(@PathVariable Long idReserva,
                                @PathVariable String accion,
                                @RequestParam(required = false) String filtro,
                                @RequestParam(required = false) String desde,
                                @RequestParam(required = false) String hasta,
                                Principal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = getUsuario(principal);
            switch (accion) {
                case "checkin":
                    reservaService.checkIn(idReserva, usuario);
                    redirectAttributes.addFlashAttribute("mensajeRecepcion", "Check-in registrado. La estadía está en curso.");
                    break;
                case "checkout":
                    reservaService.checkOut(idReserva, usuario);
                    redirectAttributes.addFlashAttribute("mensajeRecepcion", "Check-out registrado. La reserva quedó finalizada.");
                    break;
                default:
                    reservaService.cancelarPorRecepcion(idReserva, usuario);
                    redirectAttributes.addFlashAttribute("mensajeRecepcion", "La reserva se canceló correctamente.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorRecepcion", e.getMessage());
        }
        return volver(filtro, desde, hasta);
    }

    //Obtiene el Usuario de la BD a partir de la sesión actual
    //La idea es tener registro de que movimiento hizo cada Rol
    private Usuario getUsuario(Principal principal) {
        return usuarioService.getUsuarioPorUsername(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario de la sesión."));
    }

    //Regresa a la tabla conservando los filtros que estaban aplicados
    private String volver(String filtro, String desde, String hasta) {
        UriComponentsBuilder url = UriComponentsBuilder.fromPath("/recepcion/reservas");
        if (filtro != null && !filtro.isBlank() && !filtro.equals("todas")) {
            url.queryParam("filtro", filtro);
        }
        if (desde != null && !desde.isBlank()) {
            url.queryParam("desde", desde);
        }
        if (hasta != null && !hasta.isBlank()) {
            url.queryParam("hasta", hasta);
        }
        return "redirect:" + url.encode().toUriString();
    }
}

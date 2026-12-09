package proyectoG5.LasBromelias.Controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import proyectoG5.LasBromelias.Domain.Cabaña;
import proyectoG5.LasBromelias.Domain.Reserva;
import proyectoG5.LasBromelias.Domain.ReservaServicio;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Service.CabañaService;
import proyectoG5.LasBromelias.Service.PagoService;
import proyectoG5.LasBromelias.Service.ReservaService;
import proyectoG5.LasBromelias.Service.ServicioExtraService;
import proyectoG5.LasBromelias.Service.UsuarioService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cliente/reservas")
public class ReservaController {

    private final ReservaService reservaService;
    private final CabañaService cabañaService;
    private final UsuarioService usuarioService;
    private final ServicioExtraService servicioExtraService;
    private final PagoService pagoService;

    //LLenar el formulario con las cabañas disponibles
    @GetMapping("/nueva")
    public String mostrarFormulario(Model model) {
        model.addAttribute("cabanas", cabañaService.getCabanasDisponibles());
        return "Reserva/formulario";
    }

    //Cliente crea una nueva reserva
    @PostMapping("/crear")
    public String crearReserva(
            @RequestParam("fechaEntrada") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntrada,
            @RequestParam("fechaSalida") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
            @RequestParam("cabanaId") Long cabanaId,
            @RequestParam("cantidadHuespedes") Integer cantidadHuespedes,
            @RequestParam(value = "nombreHuesped", required = false) String nombreHuesped,
            Principal principal,
            Model model) {

        try {
            Optional<Usuario> resultadoUsuario = usuarioService.getUsuarioPorUsername(principal.getName());
            if (!resultadoUsuario.isPresent()) {
                throw new IllegalArgumentException("No se encontró el usuario de la sesión.");
            }

            Cabaña cabana = new Cabaña();
            cabana.setId(cabanaId);

            Reserva reserva = new Reserva();
            reserva.setUsuario(resultadoUsuario.get());
            reserva.setCabana(cabana);
            reserva.setNombreHuesped(nombreHuesped);
            reserva.setFechaEntrada(fechaEntrada);
            reserva.setFechaSalida(fechaSalida);
            reserva.setCantidadHuespedes(cantidadHuespedes);
            reserva.setLlevaMascotas(false);
            reserva.setMoneda("CRC");

            Reserva nuevaReserva = reservaService.crearReserva(reserva);
            //Al crearla queda PENDIENTE_PAGO: se lleva al cliente al detalle para agregar servicios y pagar
            return "redirect:/cliente/reservas/" + nuevaReserva.getId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("errorReserva", e.getMessage());
            model.addAttribute("cabanas", cabañaService.getCabanasDisponibles());
            return "Reserva/formulario";
        }
    }

    //Detalle de una reserva del cliente (servicios extra, pago y cancelación)
    @GetMapping("/{idReserva:\\d+}")
    public String detalle(@PathVariable Long idReserva, Principal principal, Model model) {
        Optional<Reserva> resultado = reservaService.getReservaDeUsuario(idReserva, principal.getName());
        if (!resultado.isPresent()) {
            return "redirect:/acceso_denegado";
        }
        Reserva reserva = resultado.get();
        List<ReservaServicio> servicios = reservaService.getServiciosDeReserva(idReserva);

        //Cantidad que tiene cada servicio en la reserva (para marcar las casillas)
        Map<Long, Integer> cantidades = new HashMap<>();
        for (ReservaServicio detalle : servicios) {
            cantidades.put(detalle.getServicio().getId(), detalle.getCantidad());
        }

        model.addAttribute("reserva", reserva);
        model.addAttribute("servicios", servicios);
        model.addAttribute("cantidades", cantidades);
        model.addAttribute("serviciosDisponibles", servicioExtraService.getServiciosActivos());
        model.addAttribute("noches", reservaService.getNoches(reserva));
        model.addAttribute("totalCabana", reservaService.getTotalCabana(reserva));
        model.addAttribute("pagos", pagoService.getPagosDeReserva(idReserva));
        model.addAttribute("pendientePago", "PENDIENTE_PAGO".equals(reserva.getEstado()));
        return "Reserva/detalle";
    }

    //Guardar los servicios extra elegidos (casilla + cantidad)
    @PostMapping("/{idReserva:\\d+}/servicios")
    public String guardarServicios(@PathVariable Long idReserva,
                                   @RequestParam(value = "servicioIds", required = false) List<Long> servicioIds,
                                   @RequestParam Map<String, String> parametros,
                                   Principal principal,
                                   RedirectAttributes redirectAttributes) {
        if (!reservaService.getReservaDeUsuario(idReserva, principal.getName()).isPresent()) {
            return "redirect:/acceso_denegado";
        }
        try {
            //Cada casilla marcada trae su cantidad en el campo "cantidad_{idServicio}"
            Map<Long, Integer> seleccion = new HashMap<>();
            if (servicioIds != null) {
                for (Long idServicio : servicioIds) {
                    String cantidad = parametros.get("cantidad_" + idServicio);
                    seleccion.put(idServicio, cantidad == null || cantidad.isBlank() ? 1 : Integer.parseInt(cantidad.trim()));
                }
            }
            reservaService.actualizarServicios(idReserva, seleccion);
            redirectAttributes.addFlashAttribute("mensaje", "Los servicios extra se actualizaron.");
        } catch (NumberFormatException e) {
            redirectAttributes.addFlashAttribute("error", "La cantidad de cada servicio debe ser un número.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cliente/reservas/" + idReserva;
    }

    //Reportar el pago (ventana modal "Detalle de Pago")
    @PostMapping("/{idReserva:\\d+}/pagar")
    public String pagar(@PathVariable Long idReserva,
                        @RequestParam(value = "metodo", required = false) String metodo,
                        @RequestParam(value = "numeroComprobante", required = false) String numeroComprobante,
                        Principal principal,
                        RedirectAttributes redirectAttributes) {
        Optional<Reserva> resultado = reservaService.getReservaDeUsuario(idReserva, principal.getName());
        if (!resultado.isPresent()) {
            return "redirect:/acceso_denegado";
        }
        try {
            pagoService.registrarPago(idReserva, metodo, numeroComprobante, resultado.get().getUsuario());
            redirectAttributes.addFlashAttribute("mensaje", "Recibimos tu pago. Lo verificaremos y confirmaremos tu reserva.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("abrirModalPago", true);
        }
        return "redirect:/cliente/reservas/" + idReserva;
    }

    //Cancelar la reserva (solo mientras esta pendiente de pago)
    @PostMapping("/{idReserva:\\d+}/cancelar")
    public String cancelar(@PathVariable Long idReserva, Principal principal, RedirectAttributes redirectAttributes) {
        Optional<Reserva> resultado = reservaService.getReservaDeUsuario(idReserva, principal.getName());
        if (!resultado.isPresent()) {
            return "redirect:/acceso_denegado";
        }
        try {
            reservaService.cancelarReserva(idReserva, resultado.get().getUsuario());
            redirectAttributes.addFlashAttribute("mensaje", "Tu reserva fue cancelada.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cliente/reservas/" + idReserva;
    }
}

package proyectoG5.LasBromelias.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.Cabaña;
import proyectoG5.LasBromelias.Domain.Reserva;
import proyectoG5.LasBromelias.Domain.ReservaServicio;
import proyectoG5.LasBromelias.Domain.ServicioExtra;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Repository.CabanaRepository;
import proyectoG5.LasBromelias.Repository.ReservaRepository;
import proyectoG5.LasBromelias.Repository.ReservaServicioRepository;
import proyectoG5.LasBromelias.Repository.ServicioExtraRepository;
import proyectoG5.LasBromelias.Repository.UsuarioRepository;

@Service
@RequiredArgsConstructor
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final ReservaServicioRepository reservaServicioRepository;
    private final ServicioExtraRepository servicioExtraRepository;
    private final CabanaRepository cabanaRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraReservaService bitacoraReservaService;

    //Obtener Reservas
    @Transactional(readOnly = true)
    public List<Reserva> getReservas() {
        return reservaRepository.findAll();
    }

    //Obtener las reservas del usuario que inició sesión
    @Transactional(readOnly = true)
    public List<Reserva> getReservasPorUsuario(String username) {
        return reservaRepository.findByUsuario_UsernameOrderByFechaCreacionDesc(username);
    }

    //Obtener solo una reserva
    @Transactional(readOnly = true)
    public Optional<Reserva> getReserva(Long idReserva) {
        return reservaRepository.findById(idReserva);
    }

    //Obtener una reserva solo si pertenece al usuario indicado (para que nadie vea reservas ajenas)
    @Transactional(readOnly = true)
    public Optional<Reserva> getReservaDeUsuario(Long idReserva, String username) {
        if (idReserva == null || username == null) {
            return Optional.empty();
        }
        return reservaRepository.findById(idReserva)
                .filter(reserva -> reserva.getUsuario().getUsername().equals(username));
    }

    //Obtener los servicios extra que tiene una reserva
    @Transactional(readOnly = true)
    public List<ReservaServicio> getServiciosDeReserva(Long idReserva) {
        return reservaServicioRepository.findByReserva_Id(idReserva);
    }

    //Cantidad de noches de la reserva
    public long getNoches(Reserva reserva) {
        return ChronoUnit.DAYS.between(reserva.getFechaEntrada(), reserva.getFechaSalida());
    }

    //Total solo de la cabaña (precio por noche aplicado x noches)
    public BigDecimal getTotalCabana(Reserva reserva) {
        return reserva.getPrecioNocheAplicado().multiply(BigDecimal.valueOf(getNoches(reserva)));
    }

    //Obtener reservas segun su estado usando parametros
    @Transactional(readOnly = true)
    public List<Reserva> getReservasPorEstado(String estado) {
        return reservaRepository.findByEstadoOrderByFechaEntradaAsc(estado);
    }

    //Validar si la cabaña esta disponible en la fecha solicitada
    @Transactional(readOnly = true)
    public boolean estaDisponible(Long idCabana, java.time.LocalDate entrada, java.time.LocalDate salida) {

        if (entrada == null || salida == null || !salida.isAfter(entrada)) {
            throw new IllegalArgumentException("La fecha de salida debe ser posterior a la de entrada.");
        }

        List<String> bloqueoEstados = Arrays.asList("PENDIENTE_PAGO", "PAGO_POR_VERIFICAR", "CONFIRMADA", "EN_CURSO");

        boolean noExisteSuperposicion = reservaRepository.existsByCabana_IdAndEstadoInAndFechaEntradaLessThanAndFechaSalidaGreaterThan(idCabana, bloqueoEstados, salida, entrada);

        return !noExisteSuperposicion;
    }

    //Metodo de crear Reserva
    @Transactional
    public Reserva crearReserva(Reserva reserva) {
        //Validaciones de datos
        if (reserva == null || reserva.getUsuario() == null || reserva.getCabana() == null) {
            throw new IllegalArgumentException("Debe indicar la reserva, el cliente y la cabaña.");
        }
        if (reserva.getUsuario().getId() == null || reserva.getCabana().getId() == null) {
            throw new IllegalArgumentException("El cliente y la cabaña deben existir previamente.");
        }
        if (reserva.getFechaEntrada() == null || reserva.getFechaSalida() == null
                || !reserva.getFechaSalida().isAfter(reserva.getFechaEntrada())) {
            throw new IllegalArgumentException("La fecha de salida debe ser posterior a la de entrada.");
        }
        if (reserva.getCantidadHuespedes() == null || reserva.getCantidadHuespedes() <= 0) {
            throw new IllegalArgumentException("La cantidad de huéspedes debe ser mayor a cero.");
        }
        //Nombre de la persona que se hospeda (obligatorio, tambien en reservas manuales de recepcion)
        String nombreHuesped = reserva.getNombreHuesped() == null ? "" : reserva.getNombreHuesped().trim();
        if (nombreHuesped.isEmpty()) {
            throw new IllegalArgumentException("Debe indicar el nombre de la persona que se hospeda.");
        }
        if (nombreHuesped.length() > 100) {
            throw new IllegalArgumentException("El nombre del huésped no puede superar los 100 caracteres.");
        }
        reserva.setNombreHuesped(nombreHuesped);

        //Validar si el cliente existe o si esta activo

        Optional<Usuario> resultadoUsuario = usuarioRepository.findById(reserva.getUsuario().getId());
        if (!resultadoUsuario.isPresent()) {
            throw new IllegalArgumentException("El cliente no existe.");
        }
        Usuario usuario = resultadoUsuario.get();
        if (!usuario.getActivo()) {
            throw new IllegalArgumentException("El cliente está inactivo.");
        }

        //Validar que la cabaña exista y que cumpla validaciones(Utilizando el mismo tipo de estructura anterior)
        Optional<Cabaña> resultadoCabana = cabanaRepository.findById(reserva.getCabana().getId());
        if (!resultadoCabana.isPresent()) {
            throw new IllegalArgumentException("La cabaña no existe.");
        }

        Cabaña cabana = resultadoCabana.get(); //Usamos el get para obtener el objeto del optional

        if (!"ACTIVA".equalsIgnoreCase(cabana.getEstado())) {
            throw new IllegalArgumentException("La cabaña está inactiva.");
        }
        if (reserva.getCantidadHuespedes() > cabana.getCapacidad()) {
            throw new IllegalArgumentException("La cantidad de huéspedes supera la capacidad de la cabaña.");
        }

        //Usamos el metodo de esta disponible para validad disponibilidad
        if (!estaDisponible(cabana.getId(), reserva.getFechaEntrada(), reserva.getFechaSalida())) {
            throw new IllegalStateException("La cabaña ya está reservada para esas fechas.");
        }

        //Validar la moneda, el sistema admite tanto USD como CRC
        String moneda = reserva.getMoneda();

        BigDecimal precioNoche;
        if ("CRC".equals(moneda)) {
            precioNoche = cabana.getPrecioCrc();
        } else if ("USD".equals(moneda)) {
            precioNoche = cabana.getPrecioUsd();
        } else {
            throw new IllegalArgumentException("La moneda debe ser CRC o USD.");
        }


        long noches = ChronoUnit.DAYS.between(reserva.getFechaEntrada(), reserva.getFechaSalida());
        BigDecimal total = precioNoche.multiply(BigDecimal.valueOf(noches));

        //Ahora si, luego de las validaciones, establecemos los atributos de la reserva que se creara
        reserva.setUsuario(usuario);
        reserva.setCabana(cabana);
        reserva.setCodigo("RES-#" + System.currentTimeMillis()); //Generacion de un codigo unico
        reserva.setPrecioNocheAplicado(precioNoche);
        reserva.setTotal(total);
        reserva.setEstado("PENDIENTE_PAGO");
        reserva.setOrigen("MANUAL".equals(reserva.getOrigen()) ? "MANUAL" : "WEB"); //MANUAL = creada por recepcion
        reserva.setFechaCreacion(LocalDateTime.now());
        reserva.setFechaLimitePago(LocalDateTime.now().plusHours(48)); //Establecimos 48 horas como fecha de limite de pago

        Reserva reservaGuardada = reservaRepository.save(reserva);
        bitacoraReservaService.registrarCambioEstado(reservaGuardada, null, "PENDIENTE_PAGO", null);
        return reservaGuardada;
    }

    //Metodo para modificar estado de la cabaña durante Check-in/Check-out
    @Transactional
    public Reserva cambiarEstado(Long idReserva, String estadoNuevo, Usuario usuario) {
        Optional<Reserva> resultado = reservaRepository.findById(idReserva);
        if (!resultado.isPresent()) {
            throw new IllegalArgumentException("La reserva no existe.");
        }
        if (estadoNuevo == null || estadoNuevo.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe indicar el estado nuevo.");
        }

        Reserva reserva = resultado.get();
        String estadoAnterior = reserva.getEstado();
        String nuevo = estadoNuevo.trim().toUpperCase();

        //Validamos no hacer cambios de estado que no tengan sentido con el metodo transicionPermitida()
        if (!transicionPermitida(estadoAnterior, nuevo)) {
            throw new IllegalStateException("No se permite cambiar de " + estadoAnterior + " a " + nuevo + ".");
        }

        reserva.setEstado(nuevo);
        Reserva reservaGuardada = reservaRepository.save(reserva);
        bitacoraReservaService.registrarCambioEstado(reservaGuardada, estadoAnterior, nuevo, usuario);
        return reservaGuardada;
    }

    //Metodo para agregar servicios extra y actualizar el total de la reserva
    @Transactional
    public Reserva agregarServiciosExtra(Long idReserva, List<ReservaServicio> serviciosSeleccionados) {
        if (idReserva == null) {
            throw new IllegalArgumentException("Debe indicar el ID de la reserva.");
        }
        Optional<Reserva> resultadoReserva = reservaRepository.findById(idReserva);
        if (!resultadoReserva.isPresent()) {
            throw new IllegalArgumentException("La reserva no existe.");
        }
        Reserva reserva = resultadoReserva.get();

        if (serviciosSeleccionados == null || serviciosSeleccionados.isEmpty()) {
            return reserva;
        }

        if (!"PENDIENTE_PAGO".equals(reserva.getEstado())) {
            throw new IllegalStateException("Solo se pueden agregar servicios a una reserva pendiente de pago.");
        }
        if (reserva.getTotal() == null) {
            throw new IllegalStateException("La reserva no tiene un total calculado.");
        }

        //Calculamos el nuevo total con los servicios extra
        BigDecimal nuevoTotal = reserva.getTotal();
        List<ReservaServicio> detalles = new ArrayList<>();
        List<Long> idsServicios = new ArrayList<>();

        for (ReservaServicio seleccionado : serviciosSeleccionados) {
            if (seleccionado == null || seleccionado.getServicio() == null
                    || seleccionado.getServicio().getId() == null
                    || seleccionado.getCantidad() == null || seleccionado.getCantidad() <= 0) {
                throw new IllegalArgumentException("Cada servicio debe tener un ID y una cantidad mayor a cero.");
            }

            //Verificar si ya existe
            Long idServicio = seleccionado.getServicio().getId();
            if (idsServicios.contains(idServicio) || reservaServicioRepository.existsByReserva_IdAndServicio_Id(idReserva, idServicio)) {
                throw new IllegalArgumentException("El servicio ya fue agregado a esta reserva.");
            }
            idsServicios.add(idServicio);

            //Verificar que los servicos extra existan y esten activos
            Optional<ServicioExtra> resultadoServicio = servicioExtraRepository.findById(idServicio);
            if (!resultadoServicio.isPresent()) {
                throw new IllegalArgumentException("El servicio seleccionado no existe.");
            }
            ServicioExtra servicio = resultadoServicio.get();
            if (!servicio.getActivo()) {
                throw new IllegalArgumentException("El servicio " + servicio.getNombre() + " está inactivo.");
            }

            //Validar monedas
            BigDecimal precioUnitario;
            if ("CRC".equals(reserva.getMoneda())) {
                precioUnitario = servicio.getPrecioCrc();
            } else if ("USD".equals(reserva.getMoneda())) {
                precioUnitario = servicio.getPrecioUsd();
            } else {
                throw new IllegalArgumentException("La moneda de la reserva debe ser CRC o USD.");
            }

            //Establecemos el detalle (la tabla ReservaServicio funciona como el detalle, relaciona servicioExtra con reserva)
            ReservaServicio detalle = new ReservaServicio();
            detalle.setReserva(reserva);
            detalle.setServicio(servicio);
            detalle.setCantidad(seleccionado.getCantidad());
            detalle.setPrecioUnitario(precioUnitario);
            detalles.add(detalle);

            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(seleccionado.getCantidad()));
            nuevoTotal = nuevoTotal.add(subtotal);
        }

        reservaServicioRepository.saveAll(detalles);
        reserva.setTotal(nuevoTotal);
        return reservaRepository.save(reserva);
    }


    @Transactional
    public Reserva actualizarServicios(Long idReserva, Map<Long, Integer> seleccion) {
        Optional<Reserva> resultadoReserva = reservaRepository.findById(idReserva);
        if (!resultadoReserva.isPresent()) {
            throw new IllegalArgumentException("La reserva no existe.");
        }
        Reserva reserva = resultadoReserva.get();
        if (!"PENDIENTE_PAGO".equals(reserva.getEstado())) {
            throw new IllegalStateException("Solo se pueden modificar los servicios de una reserva pendiente de pago.");
        }

        Map<Long, ReservaServicio> actuales = new HashMap<>();
        for (ReservaServicio detalle : reservaServicioRepository.findByReserva_Id(idReserva)) {
            actuales.put(detalle.getServicio().getId(), detalle);
        }

        for (Map.Entry<Long, ReservaServicio> actual : actuales.entrySet()) {
            Integer cantidad = seleccion.get(actual.getKey());
            if (cantidad == null || cantidad <= 0) {
                reservaServicioRepository.delete(actual.getValue());
            }
        }

        BigDecimal total = getTotalCabana(reserva);
        for (Map.Entry<Long, Integer> elegido : seleccion.entrySet()) {
            Integer cantidad = elegido.getValue();
            if (cantidad == null || cantidad <= 0) {
                continue;
            }
            if (cantidad > 99) {
                throw new IllegalArgumentException("La cantidad de un servicio no puede ser mayor a 99.");
            }

            ReservaServicio detalle = actuales.get(elegido.getKey());
            if (detalle == null) {
                Optional<ServicioExtra> resultadoServicio = servicioExtraRepository.findById(elegido.getKey());
                if (!resultadoServicio.isPresent() || !resultadoServicio.get().getActivo()) {
                    throw new IllegalArgumentException("Uno de los servicios seleccionados no está disponible.");
                }
                ServicioExtra servicio = resultadoServicio.get();
                detalle = new ReservaServicio();
                detalle.setReserva(reserva);
                detalle.setServicio(servicio);
                detalle.setPrecioUnitario("USD".equals(reserva.getMoneda()) ? servicio.getPrecioUsd() : servicio.getPrecioCrc());
            }
            detalle.setCantidad(cantidad);
            reservaServicioRepository.save(detalle);

            total = total.add(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(cantidad)));
        }

        reserva.setTotal(total);
        return reservaRepository.save(reserva);
    }

    //El cliente cancela su reserva. Solo se permite mientras no haya reportado el pago.
    @Transactional
    public Reserva cancelarReserva(Long idReserva, Usuario usuario) {
        Optional<Reserva> resultado = reservaRepository.findById(idReserva);
        if (!resultado.isPresent()) {
            throw new IllegalArgumentException("La reserva no existe.");
        }
        if (!"PENDIENTE_PAGO".equals(resultado.get().getEstado())) {
            throw new IllegalStateException("Solo se puede cancelar una reserva que está pendiente de pago.");
        }
        return cambiarEstado(idReserva, "CANCELADA", usuario);
    }

    // ===================== Recepcion =====================

    //Reservas para la tabla de recepcion, filtradas por estado y por rango de fechas (ambos opcionales)
    @Transactional(readOnly = true)
    public List<Reserva> getReservasRecepcion(String filtro, LocalDate desde, LocalDate hasta) {
        List<Reserva> reservas;
        if (desde != null || hasta != null) {
            LocalDate inicio = desde != null ? desde : hasta;
            LocalDate fin = hasta != null ? hasta : desde;
            if (fin.isBefore(inicio)) {
                throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial.");
            }
            reservas = reservaRepository.findByFechaEntradaLessThanEqualAndFechaSalidaGreaterThanEqualOrderByFechaEntradaAsc(fin, inicio);
        } else {
            reservas = reservaRepository.findAllByOrderByFechaEntradaAsc();
        }

        List<Reserva> resultado = new ArrayList<>();
        for (Reserva reserva : reservas) {
            if (cumpleFiltro(reserva, filtro)) {
                resultado.add(reserva);
            }
        }
        return resultado;
    }

    private boolean cumpleFiltro(Reserva reserva, String filtro) {
        if (filtro == null || filtro.isBlank() || filtro.equals("todas")) {
            return true;
        }
        switch (filtro) {
            case "pendientes":  return "PENDIENTE_PAGO".equals(reserva.getEstado()) && !estaVencida(reserva);
            case "vencidas":    return estaVencida(reserva);
            case "verificar":   return "PAGO_POR_VERIFICAR".equals(reserva.getEstado());
            case "confirmadas": return "CONFIRMADA".equals(reserva.getEstado());
            case "en_curso":    return "EN_CURSO".equals(reserva.getEstado());
            case "finalizadas": return "FINALIZADA".equals(reserva.getEstado()) || "CANCELADA".equals(reserva.getEstado());
            default:            return true;
        }
    }

    //Una reserva esta vencida si sigue pendiente de pago y ya paso su fecha limite
    public boolean estaVencida(Reserva reserva) {
        return "PENDIENTE_PAGO".equals(reserva.getEstado())
                && reserva.getFechaLimitePago() != null
                && reserva.getFechaLimitePago().isBefore(LocalDateTime.now());
    }

    //Check-in: la reserva confirmada pasa a EN_CURSO (no antes del dia de entrada)
    @Transactional
    public Reserva checkIn(Long idReserva, Usuario usuario) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new IllegalArgumentException("La reserva no existe."));
        if (!"CONFIRMADA".equals(reserva.getEstado())) {
            throw new IllegalStateException("Solo se puede hacer check-in a una reserva confirmada.");
        }
        if (LocalDate.now().isBefore(reserva.getFechaEntrada())) {
            throw new IllegalStateException("El check-in se puede hacer a partir del día de entrada.");
        }
        return cambiarEstado(idReserva, "EN_CURSO", usuario);
    }

    //Check-out: la estadia en curso pasa a FINALIZADA (libera la cabaña)
    @Transactional
    public Reserva checkOut(Long idReserva, Usuario usuario) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new IllegalArgumentException("La reserva no existe."));
        if (!"EN_CURSO".equals(reserva.getEstado())) {
            throw new IllegalStateException("Solo se puede hacer check-out a una estadía en curso.");
        }
        return cambiarEstado(idReserva, "FINALIZADA", usuario);
    }

    //Recepcion puede cancelar mientras el huesped no haya llegado (pendiente, por verificar o confirmada)
    @Transactional
    public Reserva cancelarPorRecepcion(Long idReserva, Usuario usuario) {
        return cambiarEstado(idReserva, "CANCELADA", usuario);
    }

    //Metodo para validar cambios de estado
    private boolean transicionPermitida(String anterior, String nuevo) {
        if (anterior == null || anterior.equals(nuevo)) {
            return false;
        }

        if (anterior.equals("PENDIENTE_PAGO")) {
            //CONFIRMADA directo: cuando recepcion recibe el pago en el mostrador
            return nuevo.equals("PAGO_POR_VERIFICAR") || nuevo.equals("CONFIRMADA") || nuevo.equals("CANCELADA");
        }
        if (anterior.equals("PAGO_POR_VERIFICAR")) {
            return nuevo.equals("CONFIRMADA") || nuevo.equals("PENDIENTE_PAGO")
                    || nuevo.equals("CANCELADA");
        }
        if (anterior.equals("CONFIRMADA")) {
            return nuevo.equals("EN_CURSO") || nuevo.equals("CANCELADA");
        }
        if (anterior.equals("EN_CURSO")) {
            return nuevo.equals("FINALIZADA");
        }
        return false;
    }


}





package proyectoG5.LasBromelias.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.Pago;
import proyectoG5.LasBromelias.Domain.Reserva;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Repository.PagoRepository;
import proyectoG5.LasBromelias.Repository.ReservaRepository;

@Service
@RequiredArgsConstructor
public class PagoService {

    //Metodos de pago que admite la tabla pago
    private static final List<String> METODOS = List.of("SINPE", "EFECTIVO");

    private final PagoRepository pagoRepository;
    private final ReservaRepository reservaRepository;
    private final ReservaService reservaService;


    //Se registra el Pago como POR_VERIFICAR y la reserva pasa a PAGO_POR_VERIFICAR,
    //hasta que recepción lo apruebe (CONFIRMADA) o lo rechace (vuelve a PENDIENTE_PAGO).

    @Transactional
    public Pago registrarPago(Long idReserva, String metodo, String numeroComprobante, Usuario usuario) {
        Optional<Reserva> resultado = reservaRepository.findById(idReserva);
        if (!resultado.isPresent()) {
            throw new IllegalArgumentException("La reserva no existe.");
        }
        Reserva reserva = resultado.get();

        if (!"PENDIENTE_PAGO".equals(reserva.getEstado())) {
            throw new IllegalStateException("Esta reserva no está pendiente de pago.");
        }
        if (reserva.getFechaLimitePago() != null && reserva.getFechaLimitePago().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("La fecha límite de pago de esta reserva ya pasó.");
        }

        //Validar el metodo de pago
        String metodoNormalizado = metodo == null ? "" : metodo.trim().toUpperCase();
        if (!METODOS.contains(metodoNormalizado)) {
            throw new IllegalArgumentException("Debe elegir un método de pago válido.");
        }

        //En SINPE el comprobante es obligatorio; en efectivo no aplica
        String comprobante = numeroComprobante == null ? null : numeroComprobante.trim();
        if ("SINPE".equals(metodoNormalizado)) {
            if (comprobante == null || comprobante.isEmpty()) {
                throw new IllegalArgumentException("Debe indicar el número de comprobante del SINPE.");
            }
            if (comprobante.length() > 50) {
                throw new IllegalArgumentException("El número de comprobante no puede tener más de 50 caracteres.");
            }
        } else {
            comprobante = null;
        }

        Pago pago = new Pago();
        pago.setReserva(reserva);
        pago.setMetodo(metodoNormalizado);
        pago.setMoneda(reserva.getMoneda());
        pago.setNumeroComprobante(comprobante);
        pago.setMonto(reserva.getTotal());
        pago.setEstado("POR_VERIFICAR");
        pago.setFechaReporte(LocalDateTime.now());
        Pago pagoGuardado = pagoRepository.save(pago);

        //Cambiar el estado de la reserva (queda registrado en la bitacora)
        reservaService.cambiarEstado(reserva.getId(), "PAGO_POR_VERIFICAR", usuario);
        return pagoGuardado;
    }

    // ===================== Recepcion =====================

    //Recepcion acepta el pago reportado: Pago APROBADO y reserva CONFIRMADA
    @Transactional
    public Pago aprobarPago(Long idReserva, Usuario usuario) {
        Pago pago = getPagoPorVerificar(idReserva);
        pago.setEstado("APROBADO");
        pago.setFechaVerificacion(LocalDateTime.now());
        pago.setRegistradoPor(usuario);
        Pago pagoGuardado = pagoRepository.save(pago);
        reservaService.cambiarEstado(idReserva, "CONFIRMADA", usuario);
        return pagoGuardado;
    }

    //Recepcion rechaza el pago: Pago RECHAZADO y la reserva vuelve a PENDIENTE_PAGO.
    //Si la fecha limite ya paso, se le dan 24 horas mas para que el cliente pueda volver a pagar.
    @Transactional
    public Pago rechazarPago(Long idReserva, Usuario usuario) {
        Pago pago = getPagoPorVerificar(idReserva);
        pago.setEstado("RECHAZADO");
        pago.setFechaVerificacion(LocalDateTime.now());
        pago.setRegistradoPor(usuario);
        Pago pagoGuardado = pagoRepository.save(pago);

        Reserva reserva = reservaService.cambiarEstado(idReserva, "PENDIENTE_PAGO", usuario);
        if (reserva.getFechaLimitePago() == null || reserva.getFechaLimitePago().isBefore(LocalDateTime.now())) {
            reserva.setFechaLimitePago(LocalDateTime.now().plusHours(24));
            reservaRepository.save(reserva);
        }
        return pagoGuardado;
    }

    //Pago recibido en el mostrador: queda APROBADO de una vez y la reserva pasa a CONFIRMADA.
    //Recepcion lo puede registrar aunque la fecha limite haya pasado (es quien decide).
    @Transactional
    public Pago registrarPagoMostrador(Long idReserva, String metodo, String numeroComprobante, Usuario usuario) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new IllegalArgumentException("La reserva no existe."));
        if (!"PENDIENTE_PAGO".equals(reserva.getEstado())) {
            throw new IllegalStateException("Esta reserva no está pendiente de pago.");
        }

        String metodoNormalizado = metodo == null ? "" : metodo.trim().toUpperCase();
        if (!METODOS.contains(metodoNormalizado)) {
            throw new IllegalArgumentException("Debe elegir un método de pago válido.");
        }
        String comprobante = numeroComprobante == null ? null : numeroComprobante.trim();
        if ("SINPE".equals(metodoNormalizado)) {
            if (comprobante == null || comprobante.isEmpty()) {
                throw new IllegalArgumentException("Debe indicar el número de comprobante del SINPE.");
            }
            if (comprobante.length() > 50) {
                throw new IllegalArgumentException("El número de comprobante no puede tener más de 50 caracteres.");
            }
        } else {
            comprobante = null;
        }

        Pago pago = new Pago();
        pago.setReserva(reserva);
        pago.setMetodo(metodoNormalizado);
        pago.setMoneda(reserva.getMoneda());
        pago.setNumeroComprobante(comprobante);
        pago.setMonto(reserva.getTotal());
        pago.setEstado("APROBADO");
        pago.setFechaReporte(LocalDateTime.now());
        pago.setFechaVerificacion(LocalDateTime.now());
        pago.setRegistradoPor(usuario);
        Pago pagoGuardado = pagoRepository.save(pago);

        reservaService.cambiarEstado(idReserva, "CONFIRMADA", usuario);
        return pagoGuardado;
    }

    //Ultimo pago POR_VERIFICAR de la reserva (el que recepcion debe revisar)
    @Transactional(readOnly = true)
    public Optional<Pago> getUltimoPagoPorVerificar(Long idReserva) {
        return pagoRepository.findFirstByReserva_IdAndEstadoOrderByFechaReporteDesc(idReserva, "POR_VERIFICAR");
    }

    private Pago getPagoPorVerificar(Long idReserva) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new IllegalArgumentException("La reserva no existe."));
        if (!"PAGO_POR_VERIFICAR".equals(reserva.getEstado())) {
            throw new IllegalStateException("Esta reserva no tiene un pago por verificar.");
        }
        return getUltimoPagoPorVerificar(idReserva)
                .orElseThrow(() -> new IllegalStateException("No se encontró el pago reportado de esta reserva."));
    }

    //Pagos reportados de una reserva, del mas reciente al mas antiguo
    @Transactional(readOnly = true)
    public List<Pago> getPagosDeReserva(Long idReserva) {
        return pagoRepository.findByReserva_IdOrderByFechaReporteDesc(idReserva);
    }
}

package proyectoG5.LasBromelias.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import proyectoG5.LasBromelias.Domain.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByReserva_IdOrderByFechaReporteDesc(Long reservaId);

    Optional<Pago> findFirstByReserva_IdAndEstadoOrderByFechaReporteDesc(Long reservaId, String estado);
}

package proyectoG5.LasBromelias.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import proyectoG5.LasBromelias.Domain.ReservaServicio;

public interface ReservaServicioRepository extends JpaRepository<ReservaServicio, Long> {

    boolean existsByReserva_IdAndServicio_Id(Long reservaId, Long servicioId);

    //Servicios extra (detalle) de una reserva
    List<ReservaServicio> findByReserva_Id(Long reservaId);
}


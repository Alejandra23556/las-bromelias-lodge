package proyectoG5.LasBromelias.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import proyectoG5.LasBromelias.Domain.ServicioExtra;

public interface ServicioExtraRepository extends JpaRepository<ServicioExtra, Long> {

    //Servicios activos para mostrarlos en el detalle de la reserva
    List<ServicioExtra> findByActivoTrueOrderByNombreAsc();
}

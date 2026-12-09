package proyectoG5.LasBromelias.Service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.ServicioExtra;
import proyectoG5.LasBromelias.Repository.ServicioExtraRepository;

@Service
@RequiredArgsConstructor
public class ServicioExtraService {

    private final ServicioExtraRepository servicioExtraRepository;

    //Servicios que el cliente puede agregar a su reserva
    @Transactional(readOnly = true)
    public List<ServicioExtra> getServiciosActivos() {
        return servicioExtraRepository.findByActivoTrueOrderByNombreAsc();
    }
}

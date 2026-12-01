package proyectoG5.LasBromelias.Service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.Rol;
import proyectoG5.LasBromelias.Domain.Ruta;
import proyectoG5.LasBromelias.Repository.RolRepository;
import proyectoG5.LasBromelias.Repository.RutaRepository;

@Service
@RequiredArgsConstructor
public class RutaService {

    private final RutaRepository rutaRepository;
    private final RolRepository rolRepository;

    @Transactional
    public List<Ruta> getRutas() {
        Rol usuario = obtenerRol("USER");
        Rol recepcion = obtenerRol("RECEPCION");
        Rol admin = obtenerRol("ADMIN");

        guardarRuta("/cliente/**", usuario);
        guardarRuta("/recepcion/**", recepcion);
        guardarRuta("/admin", admin);
        guardarRuta("/admin/**", admin);

        return rutaRepository.findAllByOrderByRequiereRolAsc();
    }

    private Rol obtenerRol(String nombre) {
        return rolRepository.findByRolIgnoreCase(nombre).orElseGet(() -> {
            Rol rol = new Rol();
            rol.setRol(nombre);
            return rolRepository.save(rol);
        });
    }

    private void guardarRuta(String patron, Rol rol) {
        Ruta ruta = rutaRepository.findByRuta(patron).orElseGet(Ruta::new);
        ruta.setRuta(patron);
        ruta.setRequiereRol(true);
        ruta.setRol(rol);
        rutaRepository.save(ruta);
    }
}

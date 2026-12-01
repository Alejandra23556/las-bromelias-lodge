package proyectoG5.LasBromelias.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import proyectoG5.LasBromelias.Domain.Ruta;

import java.util.List;

@Repository
public interface RutaRepository extends JpaRepository<Ruta, Integer> {

    public List<Ruta> findAllByOrderByRequiereRolAsc();
    java.util.Optional<Ruta> findByRuta(String ruta);

}


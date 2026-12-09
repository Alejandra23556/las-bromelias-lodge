package proyectoG5.LasBromelias.Repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import proyectoG5.LasBromelias.Domain.Rol;
public interface RolRepository extends JpaRepository<Rol, Integer> {

    Optional<Rol> findByRolIgnoreCase(String rol);
}

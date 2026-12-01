package proyectoG5.LasBromelias.Repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import proyectoG5.LasBromelias.Domain.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoAndActivoTrue(String correo);
    Optional<Usuario> findByUsernameAndActivoTrue(String username);
    Optional<Usuario> findByUsername(String username);
    Optional<Usuario> findByUsernameOrCorreo(String username, String correo);
    boolean existsByUsernameOrCorreo(String username, String correo);
    Optional<Usuario> findByCorreo(String correo);
    boolean existsByCorreo(String correo);
    boolean existsByCorreoAndIdNot(String correo, Long id);
    List<Usuario> findByActivoTrue();
    boolean existsByUsername(String username);
    boolean existsByUsernameAndIdNot(String username, Long id);
}


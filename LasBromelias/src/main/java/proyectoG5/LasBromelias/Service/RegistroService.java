package proyectoG5.LasBromelias.Service;

import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.Usuario;

@Service
@RequiredArgsConstructor
public class RegistroService {

    private final UsuarioService usuarioService;

    @Transactional
    public Usuario registrar(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("Debe indicar los datos del usuario.");
        }

        usuario.setId(null);
        usuario.setActivo(null);
        usuario.setFechaRegistro(null);
        usuario.setRoles(new HashSet<>());


        return usuarioService.save(usuario);
    }
}

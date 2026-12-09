package proyectoG5.LasBromelias.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.Rol;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Repository.RolRepository;
import proyectoG5.LasBromelias.Repository.UsuarioRepository;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    //Traer Usuarios
    @Transactional(readOnly = true)
    public List<Usuario> getUsuarios(boolean soloActivos) {
        return soloActivos ? usuarioRepository.findByActivoTrue() : usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Rol> getRoles() {
        return rolRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuario(Long idUsuario) { return usuarioRepository.findById(idUsuario); }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsername(String username) {
        if (username == null || username.isBlank()) return Optional.empty();
        return usuarioRepository.findByUsernameAndActivoTrue(username.trim());
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorCorreo(String correo) {
        if (correo == null || correo.isBlank()) return Optional.empty();
        return usuarioRepository.findByCorreo(correo.trim().toLowerCase());
    }

    //Get usuario por username o correo
    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsernameOCorreo(String username, String correo) {
        String usernameNormalizado = limpiarOpcional(username);
        String correoNormalizado = limpiarOpcional(correo);

        if (correoNormalizado != null) correoNormalizado = correoNormalizado.toLowerCase(java.util.Locale.ROOT);
        if (usernameNormalizado == null && correoNormalizado == null) return Optional.empty();

        return usuarioRepository.findByUsernameOrCorreo(usernameNormalizado, correoNormalizado);
    }

    @Transactional(readOnly = true)
    public boolean existeUsuarioPorUsernameOCorreo(String username, String correo) {
        String usernameNormalizado = limpiarOpcional(username);
        String correoNormalizado = limpiarOpcional(correo);

        if (correoNormalizado != null) correoNormalizado = correoNormalizado.toLowerCase(java.util.Locale.ROOT);
        if (usernameNormalizado == null && correoNormalizado == null) return false;

        return usuarioRepository.existsByUsernameOrCorreo(usernameNormalizado, correoNormalizado);
    }

    //Guardar usuario nuevo al registrarse, o permite editar datos de un usuario existente.
    @Transactional
    public Usuario save(Usuario usuario) {
        if (usuario == null) throw new IllegalArgumentException("Debe indicar los datos del usuario.");
        if (usuario.getUsername() == null || usuario.getUsername().isBlank()) throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        if (usuario.getCorreo() == null || usuario.getCorreo().isBlank()) throw new IllegalArgumentException("El correo es obligatorio.");

        usuario.setUsername(usuario.getUsername().trim());
        usuario.setCorreo(usuario.getCorreo().trim().toLowerCase());
        usuario.setTelefono(limpiarOpcional(usuario.getTelefono()));
        if (usuario.getTelefono() != null && usuario.getTelefono().length() > 20) throw new IllegalArgumentException("El teléfono no puede tener más de 20 caracteres.");

        //Validaciones en la creación del usuario
        if (usuario.getId() == null) {
            if (usuarioRepository.existsByCorreo(usuario.getCorreo())) throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
            if (usuarioRepository.existsByUsername(usuario.getUsername())) throw new IllegalArgumentException("Ya existe ese nombre de usuario.");
            if (usuario.getPassword() == null || usuario.getPassword().isBlank()) throw new IllegalArgumentException("La contraseña es obligatoria.");

            usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
            usuario.setActivo(true);
            usuario.setFechaRegistro(LocalDateTime.now());

            Rol rolUsuario = rolRepository.findByRolIgnoreCase("USER").orElseGet(() -> {
                Rol rol = new Rol();
                rol.setRol("USER");
                return rolRepository.save(rol);
            });

            usuario.getRoles().clear();
            usuario.getRoles().add(rolUsuario);


        } else {
            Usuario actual = usuarioRepository.findById(usuario.getId()).orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
            if (usuarioRepository.existsByCorreoAndIdNot(usuario.getCorreo(), usuario.getId())) throw new IllegalArgumentException("Ya existe otro usuario con ese correo.");
            if (usuarioRepository.existsByUsernameAndIdNot(usuario.getUsername(), usuario.getId())) throw new IllegalArgumentException("Ese nombre de usuario ya está en uso.");

            actual.setUsername(usuario.getUsername());
            actual.setCorreo(usuario.getCorreo());
            actual.setTelefono(usuario.getTelefono());

            if (usuario.getPassword() != null && !usuario.getPassword().isBlank()) actual.setPassword(passwordEncoder.encode(usuario.getPassword()));
            if (usuario.getActivo() != null) actual.setActivo(usuario.getActivo());

            return usuarioRepository.save(actual);
        }
        return usuarioRepository.save(usuario);
    }

    //Guardar o actualizar desde el panel administrativo y reemplazar los roles elegidos.
    @Transactional
    public Usuario saveAdministrado(Usuario usuario, List<Integer> idsRoles) {
        if (idsRoles == null || idsRoles.isEmpty()) {
            throw new IllegalArgumentException("Debe asignar al menos un rol.");
        }

        Usuario guardado = save(usuario);
        List<Rol> rolesSeleccionados = rolRepository.findAllById(idsRoles);
        long idsUnicos = idsRoles.stream().distinct().count();
        if (rolesSeleccionados.size() != idsUnicos) {
            throw new IllegalArgumentException("Uno o más roles seleccionados no existen.");
        }

        guardado.getRoles().clear();
        guardado.getRoles().addAll(rolesSeleccionados);
        return usuarioRepository.save(guardado);
    }

    //Registro público: crea el usuario inactivo con una clave temporal hasta que active su cuenta por correo.
    @Transactional
    public Usuario registrarPendiente(Usuario usuario, String claveTemporal) {
        usuario.setId(null);
        usuario.setPassword(claveTemporal);
        Usuario guardado = save(usuario);
        guardado.setActivo(false);
        return usuarioRepository.save(guardado);
    }

    //Busca un usuario pendiente de activación validando la clave temporal enviada por correo.
    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsernameYClave(String username, String clave) {
        if (username == null || username.isBlank() || clave == null || clave.isBlank()) return Optional.empty();
        return usuarioRepository.findByUsername(username.trim())
                .filter(u -> !Boolean.TRUE.equals(u.getActivo()))
                .filter(u -> passwordEncoder.matches(clave, u.getPassword()));
    }

    //Asigna una nueva contraseña (o clave temporal) y el estado de la cuenta.
    @Transactional
    public Usuario cambiarPassword(Usuario usuario, String nuevaPassword, boolean activo) {
        if (nuevaPassword == null || nuevaPassword.isBlank()) throw new IllegalArgumentException("La contraseña es obligatoria.");
        usuario.setPassword(passwordEncoder.encode(nuevaPassword));
        usuario.setActivo(activo);
        return usuarioRepository.save(usuario);
    }

    //Eliminar Usuario
    @Transactional
    public void delete(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario).orElseThrow(() -> new IllegalArgumentException("El usuario con ID " + idUsuario + " no existe."));
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    //Añadir un rol a un usuario existente. El controlador debe restringir esta operación a ADMIN.
    @Transactional
    public Usuario asignarRolPorUsername(String username, String nombreRol) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el nombre de usuario.");
        }
        if (nombreRol == null || nombreRol.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el rol.");
        }

        Usuario usuario = usuarioRepository.findByUsername(username.trim())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));
        String nombreNormalizado = nombreRol.trim().replaceFirst("^ROLE_", "");
        Rol rol = rolRepository.findByRolIgnoreCase(nombreNormalizado)
                .orElseThrow(() -> new IllegalArgumentException("El rol no existe: " + nombreRol));

        usuario.getRoles().add(rol);
        return usuarioRepository.save(usuario);
    }

    private String limpiarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}




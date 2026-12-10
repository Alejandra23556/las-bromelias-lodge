package proyectoG5.LasBromelias.Service;

import jakarta.mail.MessagingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.util.HtmlUtils;
import proyectoG5.LasBromelias.Domain.Usuario;

@Service
public class RegistroService {

    private static final String CARACTERES = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CorreoService correoService;
    private final UsuarioService usuarioService;
    private final MessageSource messageSource;

    @Value("${servidor.http}")
    private String servidor;

    public RegistroService(CorreoService correoService, UsuarioService usuarioService, MessageSource messageSource) {
        this.correoService = correoService;
        this.usuarioService = usuarioService;
        this.messageSource = messageSource;
    }

    //Busca el texto de la clave en messages.properties según el idioma actual
    private String msg(String clave, Object... parametros) {
        return messageSource.getMessage(clave, parametros, LocaleContextHolder.getLocale());
    }


    public Model activar(Model model, String username, String clave) {
        Optional<Usuario> usuario = usuarioService.getUsuarioPorUsernameYClave(username, clave);
        if (usuario.isPresent()) {
            model.addAttribute("usuario", usuario.get());
            model.addAttribute("clave", clave);
        } else {
            model.addAttribute("titulo", msg("registro.activar.titulo"));
            model.addAttribute("mensaje", msg("registro.activar.error"));
        }
        return model;
    }

    @Transactional
    public void activar(String username, String clave, String password, String confirmacion) {
        Usuario usuario = usuarioService.getUsuarioPorUsernameYClave(username, clave)
                .orElseThrow(() -> new IllegalStateException(msg("registro.activar.error")));
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(msg("registro.error.password.longitud"));
        }
        if (!password.equals(confirmacion)) {
            throw new IllegalArgumentException(msg("registro.error.password.coincide"));
        }
        usuarioService.cambiarPassword(usuario, password, true);
    }


    @Transactional(rollbackFor = MessagingException.class)
    public Model crearUsuario(Model model, Usuario usuario) throws MessagingException {
        String clave = demeClave();
        Usuario guardado = usuarioService.registrarPendiente(usuario, clave);
        enviaCorreoActivar(guardado, clave);
        model.addAttribute("titulo", msg("registro.activar.titulo"));
        model.addAttribute("mensaje", msg("registro.activar.ok", guardado.getCorreo()));
        return model;
    }

    @Transactional(rollbackFor = MessagingException.class)
    public Model recordarUsuario(Model model, Usuario usuario) throws MessagingException {
        String mensaje;
        Optional<Usuario> usuarioOpt = usuarioService.getUsuarioPorUsernameOCorreo(usuario.getUsername(), usuario.getCorreo());
        if (usuarioOpt.isPresent()) {
            Usuario encontrado = usuarioOpt.get();
            String clave = demeClave();
            usuarioService.cambiarPassword(encontrado, clave, false);
            enviaCorreoRecordar(encontrado, clave);
            mensaje = msg("registro.recordar.ok", encontrado.getCorreo());
        } else {
            mensaje = msg("registro.recordar.noEncontrado");
        }
        model.addAttribute("titulo", msg("registro.recordar.titulo"));
        model.addAttribute("mensaje", mensaje);
        return model;
    }

    private String demeClave() {
        StringBuilder clave = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            clave.append(CARACTERES.charAt(RANDOM.nextInt(CARACTERES.length())));
        }
        return clave.toString();
    }

    private String enlace(Usuario usuario, String clave) {
        String base = servidor.endsWith("/") ? servidor.substring(0, servidor.length() - 1) : servidor;
        return base + "/registro/activacion/"
                + URLEncoder.encode(usuario.getUsername(), StandardCharsets.UTF_8).replace("+", "%20")
                + "/" + clave;
    }

    private void enviaCorreoActivar(Usuario usuario, String clave) throws MessagingException {
        String mensaje = plantillaCorreo(usuario, msg("registro.correo.activar.texto"),
                msg("registro.correo.activar.boton"), enlace(usuario, clave));
        correoService.enviarCorreoHtml(usuario.getCorreo(), msg("registro.correo.activar.asunto"), mensaje);
    }

    private void enviaCorreoRecordar(Usuario usuario, String clave) throws MessagingException {
        String mensaje = plantillaCorreo(usuario, msg("registro.correo.recordar.texto"),
                msg("registro.correo.recordar.boton"), enlace(usuario, clave));
        correoService.enviarCorreoHtml(usuario.getCorreo(), msg("registro.correo.recordar.asunto"), mensaje);
    }

    //Correo personalizado que se enviara a los usuarios
    private String plantillaCorreo(Usuario usuario, String texto, String boton, String url) {
        return """
                <div style="font-family:Arial,sans-serif;max-width:520px;margin:auto;color:#2D1A0E;">
                  <h2 style="color:#4A2E1B;">Las Bromelias Lodge</h2>
                  <p>%s <strong>%s</strong>,</p>
                  <p>%s</p>
                  <p style="text-align:center;margin:28px 0;">
                    <a href="%s" style="background:#4A2E1B;color:#ffffff;padding:12px 24px;border-radius:6px;text-decoration:none;">%s</a>
                  </p>
                  <p style="font-size:12px;color:#6c757d;">%s</p>
                </div>
                """.formatted(msg("registro.correo.hola"), HtmlUtils.htmlEscape(usuario.getUsername()), texto, url, boton, msg("registro.correo.ignorar"));
    }
}

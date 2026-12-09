package proyectoG5.LasBromelias.Controller;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Service.RegistroService;

@Controller
@RequestMapping("/registro")
@RequiredArgsConstructor
public class RegistroController {

    private final RegistroService registroService;
    private final MessageSource messageSource;

    private String msg(String clave) {
        return messageSource.getMessage(clave, null, LocaleContextHolder.getLocale());
    }

    //Formulario de nuevo usuario
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuarioRegistro", new Usuario());
        return "Registro/nuevo";
    }

    //Crea el usuario inactivo y envía el correo de activación
    @PostMapping("/crearUsuario")
    public String crearUsuario(@ModelAttribute("usuarioRegistro") Usuario usuario, Model model) {
        try {
            registroService.crearUsuario(model, usuario);
            return "Registro/salida";
        } catch (IllegalArgumentException e) {
            model.addAttribute("registroError", e.getMessage());
        } catch (MessagingException | RuntimeException e) {
            model.addAttribute("registroError", msg("registro.error.correo"));
        }
        usuario.setPassword(null);
        return "Registro/nuevo";
    }

    //Enlace que llega por correo
    @GetMapping("/activacion/{username}/{clave}")
    public String activacion(@PathVariable String username, @PathVariable String clave, Model model) {
        registroService.activar(model, username, clave);
        return model.containsAttribute("usuario") ? "Registro/activa" : "Registro/salida";
    }

    //El usuario define su contraseña y se activa la cuenta
    @PostMapping("/activar")
    public String activar(@RequestParam String username,
                          @RequestParam String clave,
                          @RequestParam String password,
                          @RequestParam String confirmacion,
                          Model model) {
        try {
            registroService.activar(username, clave, password, confirmacion);
            return "redirect:/login?activado";
        } catch (IllegalArgumentException e) {
            registroService.activar(model, username, clave);
            model.addAttribute("activaError", e.getMessage());
            return model.containsAttribute("usuario") ? "Registro/activa" : "Registro/salida";
        } catch (IllegalStateException e) {
            model.addAttribute("titulo", msg("registro.activar.titulo"));
            model.addAttribute("mensaje", e.getMessage());
            return "Registro/salida";
        }
    }

    //Formulario para recuperar la contraseña
    @GetMapping("/recordar")
    public String recordar(Model model) {
        model.addAttribute("usuarioRecordar", new Usuario());
        return "Registro/recordar";
    }

    @PostMapping("/recordarUsuario")
    public String recordarUsuario(@ModelAttribute("usuarioRecordar") Usuario usuario, Model model) {
        try {
            registroService.recordarUsuario(model, usuario);
            return "Registro/salida";
        } catch (MessagingException | RuntimeException e) {
            model.addAttribute("recordarError", msg("registro.error.correo"));
            return "Registro/recordar";
        }
    }
}

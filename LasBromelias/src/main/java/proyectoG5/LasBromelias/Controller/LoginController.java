package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class LoginController {

    private final MessageSource messageSource;

    private String msg(String clave) {
        return messageSource.getMessage(clave, null, LocaleContextHolder.getLocale());
    }

    // Spring Security procesa el POST de inicio de sesión; este controller muestra las vistas.

    //Metodo para mostrar mensajes en el login
    @GetMapping("/login")
    public String login(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            @RequestParam(value = "registro", required = false) String registro,
            @RequestParam(value = "activado", required = false) String activado,
            Model model) {

        if (error != null) {
            model.addAttribute("error", msg("login.error"));
        }
        if (logout != null) {
            model.addAttribute("mensaje", msg("login.logout"));
        }
        if (registro != null) {
            model.addAttribute("mensaje", msg("login.registro"));
        }
        if (activado != null) {
            model.addAttribute("mensaje", msg("login.activado"));
        }

        return "Registro/login";
    }

    //Redireccionar a acceso denegado
    @GetMapping("/acceso_denegado")
    public String accesoDenegado() {
        return "Registro/acceso_denegado";
    }


}





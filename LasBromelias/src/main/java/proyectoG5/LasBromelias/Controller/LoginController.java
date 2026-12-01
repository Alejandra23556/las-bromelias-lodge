package proyectoG5.LasBromelias.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    // Spring Security procesa el POST de inicio de sesión; este controller muestra las vistas.

    //Metodo para mostrar mensajes en el login
    @GetMapping("/login")
    public String login(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            @RequestParam(value = "registro", required = false) String registro,
            Model model) {

        if (error != null) {
            model.addAttribute("error", "Nombre de usuario o contraseña incorrectos.");
        }
        if (logout != null) {
            model.addAttribute("mensaje", "La sesión se cerró correctamente.");
        }
        if (registro != null) {
            model.addAttribute("mensaje", "Tu cuenta se creó correctamente. Ya puedes iniciar sesión.");
        }

        return "Registro/login";
    }

    //Redireccionar a acceso denegado
    @GetMapping("/acceso_denegado")
    public String accesoDenegado() {
        return "Registro/acceso_denegado";
    }


}





package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Service.RegistroService;

@Controller
@RequiredArgsConstructor
public class RegistroController {

    private final RegistroService registroService;

    @GetMapping("/registro/nuevo")
    public String mostrarRegistro(Model model) {
        model.addAttribute("usuarioRegistro", new Usuario());
        return "Registro/registro";
    }

    @PostMapping("/registro")
    public String registrar(@ModelAttribute("usuarioRegistro") Usuario usuario, Model model) {
        try {
            registroService.registrar(usuario);
            return "redirect:/login?registro";
        } catch (IllegalArgumentException e) {
            usuario.setPassword(null);
            model.addAttribute("registroError", e.getMessage());
            model.addAttribute("usuarioRegistro", usuario);
            return "Registro/registro";
        }
    }
}

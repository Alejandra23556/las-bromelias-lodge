package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import proyectoG5.LasBromelias.Domain.Consulta;
import proyectoG5.LasBromelias.Service.ConsultaService;

@Controller
@RequiredArgsConstructor
public class ConsultaController {

    private final ConsultaService consultaService;

    @GetMapping("/contacto")
    public String mostrarFormulario(Model model) {
        model.addAttribute("consulta", new Consulta());
        return "Visitante/Formulario";
    }

    @PostMapping("/contacto")
    public String guardarConsulta(@ModelAttribute("consulta") Consulta consulta, Model model) {
        try {
            consultaService.guardar(consulta);
            return "redirect:/contacto?enviado";
        } catch (IllegalArgumentException e) {
            model.addAttribute("consultaError", e.getMessage());
            return "Visitante/Formulario";
        }
    }
}

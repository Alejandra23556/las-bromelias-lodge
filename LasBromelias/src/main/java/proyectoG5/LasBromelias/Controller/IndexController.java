package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import proyectoG5.LasBromelias.Service.CabañaService;

@Controller
@RequiredArgsConstructor
public class IndexController {

    //Controller de las paginas de inicio (para Visitantes)

    private final CabañaService cabañaService;

    //Pagina de inicio
    @GetMapping("/")
    public String inicio(Model model) {
        return "index";
    }

    //Pagina de cabañas disponibles
    @GetMapping("/cabanas")
    public String mostrarCabanas(Model model) {
        model.addAttribute("cabanas", cabañaService.getCabanasDisponibles());
        return "Visitante/VisitaCabaña";
    }

    //Pagina de informacion de clima y mapa del lugar
    @GetMapping("/informacion")
    public String mostrarInformacion() {
        return "Visitante/informacion";
    }
}


package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import proyectoG5.LasBromelias.Service.BitacoraReservaService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/recepcion/bitacora")
public class BitacoraController {

    //Solo recepcion puede ver la bitacora (es de solo lectura)

    private final BitacoraReservaService bitacoraReservaService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("bitacoras", bitacoraReservaService.getBitacoras());
        return "Recepcion/bitacora";
    }
}

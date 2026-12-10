package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import proyectoG5.LasBromelias.Domain.Cabaña;
import proyectoG5.LasBromelias.Service.CabañaService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/cabanas")
public class CabanaController {

    //Solo un usuarios ADMIN puede ingresar al modulo de cabañas

    private final CabañaService cabañaService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("cabanas", cabañaService.getCabanas());
        return "Admin/Cabanas/listado";
    }

    //Metodo para guardar o editar una cabaña
    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute("cabana") Cabaña cabana,
            @RequestParam(name = "imagenFile", required = false) MultipartFile imagenFile,
            Model model) {
        try {
            cabañaService.save(cabana, imagenFile);
            return "redirect:/admin/cabanas?guardado";
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("errorCabana", e.getMessage());
            return listar(model);
        }
    }

    //Metodo para eliminar una cabaña
    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Long id, RedirectAttributes redirectAttributes) {
        try {
            cabañaService.delete(id);
            return "redirect:/admin/cabanas?eliminado";
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorCabana", e.getMessage());
            return "redirect:/admin/cabanas";
        }
    }
}

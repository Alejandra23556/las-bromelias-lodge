package proyectoG5.LasBromelias.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Service.UsuarioService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public String listar(@RequestParam(defaultValue = "true") boolean activo, Model model) {
        model.addAttribute("usuarios", usuarioService.getUsuarios(activo));
        model.addAttribute("activo", activo);
        return "Admin/usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuario", new Usuario());
        return "Admin/usuario_formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        Usuario usuario = usuarioService.getUsuario(id)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
        model.addAttribute("usuario", usuario);
        return "Admin/usuario_formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Usuario usuario, Model model) {
        try {
            usuarioService.save(usuario);
            return "redirect:/admin/usuarios?guardado";
        } catch (IllegalArgumentException e) {
            model.addAttribute("usuario", usuario);
            model.addAttribute("errorUsuario", e.getMessage());
            return "Admin/usuario_formulario";
        }
    }

    @PostMapping("/eliminar/{id}")
    public String desactivar(@PathVariable Long id) {
        usuarioService.delete(id);
        return "redirect:/admin/usuarios?desactivado";
    }

    @PostMapping("/rol")
    public String asignarRol(@RequestParam String username, @RequestParam String rol) {
        usuarioService.asignarRolPorUsername(username, rol);
        return "redirect:/admin/usuarios?rolActualizado";
    }
}

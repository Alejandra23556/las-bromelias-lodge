package proyectoG5.LasBromelias.Controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import proyectoG5.LasBromelias.Domain.Usuario;
import proyectoG5.LasBromelias.Service.UsuarioService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/usuarios")
public class UsuarioController {

    //Solo un usuarios ADMIN puede ingresar al modulo de usuarios

    private final UsuarioService usuarioService;

    //Traer lista de usuarios
    @GetMapping
    public String listar(@RequestParam(defaultValue = "false") boolean activo, Model model) {
        List<Usuario> usuarios = usuarioService.getUsuarios(activo);
        Map<Long, String> rolesPorUsuario = new HashMap<>();
        for (Usuario usuario : usuarios) {
            rolesPorUsuario.put(usuario.getId(), usuario.getRoles().stream()
                    .map(rol -> rol.getIdRol().toString())
                    .collect(Collectors.joining(",")));
        }
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("rolesDisponibles", usuarioService.getRoles());
        model.addAttribute("rolesPorUsuario", rolesPorUsuario);
        model.addAttribute("activo", activo);
        return "Admin/Usuarios/listado";
    }

    //Guardar o actualizar Usuarios
    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Usuario usuario,
                          @RequestParam(name = "rolesIds", required = false) List<Integer> rolesIds,
                          RedirectAttributes redirectAttributes) {
        try {
            usuarioService.saveAdministrado(usuario, rolesIds);
            return "redirect:/admin/usuarios?guardado";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorUsuario", e.getMessage());
            return "redirect:/admin/usuarios";
        }
    }

    //Eliminar usuarios
    @PostMapping("/eliminar")
    public String desactivar(@RequestParam Long id, RedirectAttributes redirectAttributes) {
        try {
            usuarioService.delete(id);
            return "redirect:/admin/usuarios?desactivado";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorUsuario", e.getMessage());
            return "redirect:/admin/usuarios";
        }
    }
}

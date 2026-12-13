package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.CategoriaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.CategoriaData;
import madstodolist.model.ColorCategoria;
import madstodolist.service.CategoriaService;
import madstodolist.service.CategoriaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Página "Mis categorías" de la historia 019: listar, crear, editar y borrar categorías.
// Cada usuario solo puede tocar sus propias categorías (si no, error 401)
@Controller
public class CategoriaController {

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    // Lanza 401 si el usuario logeado no es el indicado
    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado))
            throw new UsuarioNoLogeadoException();
    }

    // Devuelve la categoría si existe (si no, 404) y es del usuario logeado (si no, 401)
    private CategoriaData getCategoriaPropia(Long idCategoria) {
        CategoriaData categoria = categoriaService.findById(idCategoria);
        if (categoria == null)
            throw new CategoriaNotFoundException();
        comprobarUsuarioLogeado(categoria.getUsuarioId());
        return categoria;
    }

    // Lista de categorías del usuario + formulario para crear una nueva
    @GetMapping("/usuarios/{id}/categorias")
    public String listadoCategorias(@PathVariable(value = "id") Long idUsuario,
                                    @ModelAttribute CategoriaData categoriaData, Model model) {
        comprobarUsuarioLogeado(idUsuario);
        model.addAttribute("usuario", usuarioService.findById(idUsuario));
        model.addAttribute("categorias", categoriaService.categoriasUsuario(idUsuario));
        model.addAttribute("colores", ColorCategoria.values());
        categoriaData.setColor(ColorCategoria.AZUL); // color elegido por defecto en el formulario
        return "listaCategorias";
    }

    @PostMapping("/usuarios/{id}/categorias")
    public String nuevaCategoria(@PathVariable(value = "id") Long idUsuario,
                                 @ModelAttribute CategoriaData categoriaData, RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        try {
            categoriaService.crearCategoria(idUsuario, categoriaData.getNombre(), categoriaData.getColor());
            flash.addFlashAttribute("mensaje", "Categoría creada correctamente");
        } catch (CategoriaServiceException e) {
            // Nombre vacío o repetido: volvemos a la lista mostrando el motivo
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + idUsuario + "/categorias";
    }

    @GetMapping("/categorias/{id}/editar")
    public String formEditarCategoria(@PathVariable(value = "id") Long idCategoria,
                                      @ModelAttribute CategoriaData categoriaData, Model model) {
        CategoriaData categoria = getCategoriaPropia(idCategoria);
        model.addAttribute("categoria", categoria);
        model.addAttribute("colores", ColorCategoria.values());
        // El formulario sale relleno con los datos actuales
        categoriaData.setNombre(categoria.getNombre());
        categoriaData.setColor(categoria.getColor());
        return "formEditarCategoria";
    }

    @PostMapping("/categorias/{id}/editar")
    public String grabarCategoriaModificada(@PathVariable(value = "id") Long idCategoria,
                                            @ModelAttribute CategoriaData categoriaData, RedirectAttributes flash) {
        CategoriaData categoria = getCategoriaPropia(idCategoria);
        try {
            categoriaService.modificarCategoria(idCategoria, categoriaData.getNombre(), categoriaData.getColor());
        } catch (CategoriaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/categorias/" + idCategoria + "/editar";
        }
        flash.addFlashAttribute("mensaje", "Categoría modificada correctamente");
        return "redirect:/usuarios/" + categoria.getUsuarioId() + "/categorias";
    }

    // Borra la categoría; sus tareas se quedan sin categoría (lo hace el servicio)
    @PostMapping("/categorias/{id}/borrar")
    public String borrarCategoria(@PathVariable(value = "id") Long idCategoria, RedirectAttributes flash) {
        CategoriaData categoria = getCategoriaPropia(idCategoria);
        categoriaService.borrarCategoria(idCategoria);
        flash.addFlashAttribute("mensaje", "Categoría borrada. Sus tareas se han quedado sin categoría");
        return "redirect:/usuarios/" + categoria.getUsuarioId() + "/categorias";
    }
}

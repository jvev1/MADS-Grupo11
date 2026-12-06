package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.service.ResumenService;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Historia 028: página "Mi resumen" con las cifras y los gráficos de las tareas del usuario.
// Solo el propio usuario puede verla (si no, error 401)
@Controller
public class ResumenController {

    @Autowired
    ResumenService resumenService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    @GetMapping("/usuarios/{id}/resumen")
    public String resumen(@PathVariable(value = "id") Long idUsuario, Model model) {
        if (!idUsuario.equals(managerUserSession.usuarioLogeado()))
            throw new UsuarioNoLogeadoException();

        model.addAttribute("usuario", usuarioService.findById(idUsuario));
        model.addAttribute("resumen", resumenService.resumenUsuario(idUsuario));
        return "resumenUsuario";
    }
}

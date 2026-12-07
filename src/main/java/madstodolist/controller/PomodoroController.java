package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.PomodoroData;
import madstodolist.service.PomodoroService;
import madstodolist.service.PomodoroServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 029 Pomodoro en las tareas: configuración del pomodoro del usuario logeado
@Controller
public class PomodoroController {

    @Autowired
    private PomodoroService pomodoroService;

    @Autowired
    private ManagerUserSession managerUserSession;

    // Id del usuario logeado; si no hay sesión, error 401
    private Long usuarioLogeado() {
        Long idUsuario = managerUserSession.usuarioLogeado();
        if (idUsuario == null)
            throw new UsuarioNoLogeadoException();
        return idUsuario;
    }

    @GetMapping("/pomodoro")
    public String formConfiguracion(Model model) {
        Long idUsuario = usuarioLogeado();
        model.addAttribute("pomodoroData", pomodoroService.configuracion(idUsuario));
        model.addAttribute("idUsuario", idUsuario);
        return "formPomodoro";
    }

    @PostMapping("/pomodoro")
    public String guardarConfiguracion(@ModelAttribute PomodoroData pomodoroData, Model model, RedirectAttributes flash) {
        Long idUsuario = usuarioLogeado();
        try {
            pomodoroService.guardarConfiguracion(idUsuario, pomodoroData);
        } catch (PomodoroServiceException e) {
            // Se queda en el formulario con lo que había escrito y el motivo del error
            model.addAttribute("error", e.getMessage());
            model.addAttribute("idUsuario", idUsuario);
            return "formPomodoro";
        }
        flash.addFlashAttribute("mensaje", "Configuración del pomodoro guardada");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }
}

package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.PomodoroData;
import madstodolist.dto.TareaData;
import madstodolist.service.PomodoroService;
import madstodolist.service.PomodoroServiceException;
import madstodolist.service.TareaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.Map;

// 029 Pomodoro en las tareas: configuración del pomodoro del usuario logeado
@Controller
public class PomodoroController {

    @Autowired
    private PomodoroService pomodoroService;

    @Autowired
    private TareaService tareaService;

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

    // API JSON: el temporizador (pomodoro.js) la llama al terminar un pomodoro de concentración.
    // Responde {"pomodoros": n} con el total de la tarea. 404 si no existe, 401 si no es del usuario logeado
    @PostMapping("/tareas/{id}/pomodoro")
    @ResponseBody
    public Map<String, Integer> registrarPomodoro(@PathVariable(value = "id") Long idTarea) {
        Long idUsuario = usuarioLogeado();
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null)
            throw new TareaNotFoundException();
        if (!idUsuario.equals(tarea.getUsuarioId()))
            throw new UsuarioNoLogeadoException();
        return Collections.singletonMap("pomodoros", pomodoroService.registrarPomodoro(idTarea));
    }
}

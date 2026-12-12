package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.EventoCalendarioData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.stream.Collectors;

// Calendario de tareas con fecha límite (historia 022)
@Controller
public class CalendarioController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ManagerUserSession managerUserSession;

    // Solo se puede ver el calendario propio
    private void comprobarUsuarioLogeado(Long idUsuario) {
        if (!idUsuario.equals(managerUserSession.usuarioLogeado()))
            throw new UsuarioNoLogeadoException();
    }

    // Página del calendario. Las tareas las pide después calendario.js al endpoint JSON
    @GetMapping("/usuarios/{id}/calendario")
    public String calendario(@PathVariable(value = "id") Long idUsuario, Model model) {
        comprobarUsuarioLogeado(idUsuario);
        UsuarioData usuario = usuarioService.findById(idUsuario);
        model.addAttribute("usuario", usuario);
        return "calendario";
    }

    // Endpoint JSON: tareas con fecha límite del usuario (personales y de equipo asignadas a él)
    @GetMapping("/api/usuarios/{id}/calendario")
    @ResponseBody
    public List<EventoCalendarioData> eventos(@PathVariable(value = "id") Long idUsuario) {
        comprobarUsuarioLogeado(idUsuario);
        return tareaService.tareasConFechaLimite(idUsuario).stream()
                .map(EventoCalendarioData::de)
                .collect(Collectors.toList());
    }
}
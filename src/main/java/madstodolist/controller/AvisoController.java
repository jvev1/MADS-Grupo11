package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.EquipoNotFoundException;
import madstodolist.controller.exception.UsuarioNoAutorizadoException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.service.AvisoService;
import madstodolist.service.AvisoServiceException;
import madstodolist.service.EquipoService;
import madstodolist.service.EquipoServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Avisos de incumplimiento de fechas para el responsable del equipo (historia 023)
@Controller
public class AvisoController {

    @Autowired
    AvisoService avisoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    ManagerUserSession managerUserSession;

    private Long comprobarUsuarioLogeado() {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (idUsuarioLogeado == null)
            throw new UsuarioNoLogeadoException();
        return idUsuarioLogeado;
    }

    // Solo el responsable del equipo decide sobre los avisos de su equipo
    private void comprobarResponsable(Long idEquipo) {
        Long idUsuario = comprobarUsuarioLogeado();
        try {
            equipoService.recuperarEquipo(idEquipo);
        } catch (EquipoServiceException e) {
            throw new EquipoNotFoundException();
        }
        if (!equipoService.esResponsable(idEquipo, idUsuario))
            throw new UsuarioNoAutorizadoException();
    }

    @GetMapping("/avisos")
    public String avisos(Model model) {
        Long idUsuario = comprobarUsuarioLogeado();
        model.addAttribute("avisos", avisoService.avisosPendientes(idUsuario));
        return "avisos";
    }

    @PostMapping("/equipos/{idEquipo}/avisos/{idMiembro}/expulsar")
    public String expulsar(@PathVariable(value = "idEquipo") Long idEquipo,
                           @PathVariable(value = "idMiembro") Long idMiembro,
                           RedirectAttributes flash) {
        comprobarResponsable(idEquipo);
        try {
            String nombre = avisoService.expulsarPorIncumplimiento(idEquipo, idMiembro);
            flash.addFlashAttribute("mensaje", nombre + " ha sido expulsado del equipo");
        } catch (AvisoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/avisos";
    }

    @PostMapping("/equipos/{idEquipo}/avisos/{idMiembro}/descartar")
    public String descartar(@PathVariable(value = "idEquipo") Long idEquipo,
                            @PathVariable(value = "idMiembro") Long idMiembro,
                            RedirectAttributes flash) {
        comprobarResponsable(idEquipo);
        try {
            String nombre = avisoService.descartarAviso(idEquipo, idMiembro);
            flash.addFlashAttribute("mensaje", "Aviso de " + nombre + " descartado");
        } catch (AvisoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/avisos";
    }
}
package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.dto.CategoriaData;
import madstodolist.dto.ProgresoData;
import madstodolist.model.EstadoTarea;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.PrioridadTarea;
import madstodolist.service.CategoriaService;
import madstodolist.service.CategoriaServiceException;
import madstodolist.service.CreacionRapidaService;
import madstodolist.service.PomodoroService;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;

@Controller
public class TareaController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ManagerUserSession managerUserSession;

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    CreacionRapidaService creacionRapidaService;

    @Autowired
    PomodoroService pomodoroService;   // 029

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado))
            throw new UsuarioNoLogeadoException();
    }

    // 019: si se ha elegido categoría, tiene que existir y ser del usuario indicado (si no, 401)
    private void comprobarCategoriaPropia(Long idUsuario, Long idCategoria) {
        if (idCategoria == null) return;
        CategoriaData categoria = categoriaService.findById(idCategoria);
        if (categoria == null || !idUsuario.equals(categoria.getUsuarioId()))
            throw new UsuarioNoLogeadoException();
    }

    @GetMapping("/usuarios/{id}/tareas/nueva")
    public String formNuevaTarea(@PathVariable(value="id") Long idUsuario,
                                 @ModelAttribute TareaData tareaData, Model model,
                                 HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        model.addAttribute("usuario", usuario);
        tareaData.setPrioridad(PrioridadTarea.MEDIA); // 016: el desplegable sale con Media elegida
        model.addAttribute("categorias", categoriaService.categoriasUsuario(idUsuario)); // 019: para el desplegable
        return "formNuevaTarea";
    }

    @PostMapping("/usuarios/{id}/tareas/nueva")
    public String nuevaTarea(@PathVariable(value="id") Long idUsuario, @ModelAttribute TareaData tareaData,
                             Model model, RedirectAttributes flash,
                             HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        // 019: antes de crear nada, comprobamos que la categoría elegida es del usuario
        comprobarCategoriaPropia(idUsuario, tareaData.getCategoriaId());

        // 016: la prioridad llega del desplegable del formulario
        TareaData tarea = tareaService.nuevaTareaUsuario(idUsuario, tareaData.getTitulo(), tareaData.getPrioridad());
        // 022: la fecha límite es opcional
        if (tareaData.getFechaLimite() != null)
            tareaService.establecerFechaLimite(tarea.getId(), tareaData.getFechaLimite());
        // 019: categoría elegida en el desplegable (si es "Sin categoría" llega null)
        if (tareaData.getCategoriaId() != null)
            tareaService.asignarCategoria(tarea.getId(), tareaData.getCategoriaId());
        flash.addFlashAttribute("mensaje", "Tarea creada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
     }

    // 018: los filtros llegan opcionalmente en la URL: ?q=texto&prioridad=ALTA&orden=prioridad
    @GetMapping("/usuarios/{id}/tareas")
    public String listadoTareas(@PathVariable(value="id") Long idUsuario,
                                @RequestParam(name = "q", required = false) String q,
                                @RequestParam(name = "prioridad", required = false) PrioridadTarea prioridad,
                                @RequestParam(name = "categoria", required = false) Long categoria,
                                @RequestParam(name = "orden", required = false) String orden,
                                Model model, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.buscarTareasUsuario(idUsuario, q, prioridad, categoria, orden);
        model.addAttribute("usuario", usuario);
        model.addAttribute("tareas", tareas);
        // 018: total sin filtrar, para distinguir "no tienes tareas" de "ninguna coincide"
        model.addAttribute("totalTareas", tareaService.allTareasUsuario(idUsuario).size());
        // 018: devolvemos los filtros a la página para que el formulario los conserve
        model.addAttribute("q", q);
        model.addAttribute("prioridadFiltro", prioridad);
        model.addAttribute("categoriaFiltro", categoria);                                // 019
        List<CategoriaData> categorias = categoriaService.categoriasUsuario(idUsuario);
        model.addAttribute("categorias", categorias); // 019: para el filtro
        // 027: para la vista previa de la creación rápida: nombre en minúsculas -> [nombre, color]
        Map<String, List<String>> categoriasColores = new LinkedHashMap<>();
        for (CategoriaData categoriaUsuario : categorias) {
            categoriasColores.put(categoriaUsuario.getNombre().toLowerCase(),
                    Arrays.asList(categoriaUsuario.getNombre(), categoriaUsuario.getColor().getHex()));
        }
        model.addAttribute("categoriasColores", categoriasColores);
        model.addAttribute("colorNuevaCategoria", creacionRapidaService.colorParaNuevaCategoria(idUsuario).getHex());
        model.addAttribute("orden", orden);
        boolean hayFiltros = (q != null && !q.trim().isEmpty()) || prioridad != null || categoria != null
                || (orden != null && !orden.isEmpty());
        model.addAttribute("hayFiltros", hayFiltros);
                model.addAttribute("tareasAsignadas", tareaService.tareasAsignadas(idUsuario));
        model.addAttribute("progreso", tareaService.progresoUsuario(idUsuario)); // 020: barra de progreso
        model.addAttribute("pomodoro", pomodoroService.configuracion(idUsuario)); // 029: minutos del pomodoro
        return "listaTareas";
    }

    @GetMapping("/tareas/{id}/editar")
    public String formEditaTarea(@PathVariable(value="id") Long idTarea, @ModelAttribute TareaData tareaData,
                                 Model model, HttpSession session) {

        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        model.addAttribute("tarea", tarea);
        tareaData.setTitulo(tarea.getTitulo());
        tareaData.setPrioridad(tarea.getPrioridad()); // 016: el desplegable sale con la prioridad actual
        tareaData.setFechaLimite(tarea.getFechaLimite()); // 022: el campo de fecha sale con la fecha actual
        tareaData.setCategoriaId(tarea.getCategoriaId()); // 019: y la categoría actual
        model.addAttribute("categorias", categoriaService.categoriasUsuario(tarea.getUsuarioId()));
        return "formEditarTarea";
    }

    @PostMapping("/tareas/{id}/editar")
    public String grabaTareaModificada(@PathVariable(value="id") Long idTarea, @ModelAttribute TareaData tareaData,
                                       Model model, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        Long idUsuario = tarea.getUsuarioId();

        comprobarUsuarioLogeado(idUsuario);

        comprobarCategoriaPropia(idUsuario, tareaData.getCategoriaId()); // 019

        tareaService.modificaTarea(idTarea, tareaData.getTitulo(), tareaData.getPrioridad());
        // 022: si el campo de fecha llega vacío, se quita la fecha límite
        tareaService.establecerFechaLimite(idTarea, tareaData.getFechaLimite());
        // 019: guarda la categoría elegida; "Sin categoría" (null) se la quita
        tareaService.asignarCategoria(idTarea, tareaData.getCategoriaId());
        flash.addFlashAttribute("mensaje", "Tarea modificada correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    // 017: botón de la estrella. Marca o desmarca la tarea y vuelve al listado.
    // Solo el propietario puede hacerlo (si no, comprobarUsuarioLogeado lanza el error 401)
    @PostMapping("/tareas/{id}/destacar")
    public String cambiarDestacada(@PathVariable(value="id") Long idTarea, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        tareaService.cambiarDestacada(idTarea);
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    // 027: creación rápida. La línea ("Preparar informe !alta #Trabajo") la interpreta el servicio
    @PostMapping("/usuarios/{id}/tareas/rapida")
    public String nuevaTareaRapida(@PathVariable(value="id") Long idUsuario,
                                   @RequestParam(name = "linea", required = false) String linea,
                                   RedirectAttributes flash, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        try {
            TareaData tarea = creacionRapidaService.crearTareaRapida(idUsuario, linea);
            flash.addFlashAttribute("mensaje", "Tarea \"" + tarea.getTitulo() + "\" creada");
        } catch (TareaServiceException | CategoriaServiceException e) {
            // Por ejemplo, una línea sin título: volvemos al listado explicando el motivo
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    // 020: casilla de una tarea personal. La marca como hecha o la vuelve a pendiente.
    // Solo el propietario puede hacerlo (si no, comprobarUsuarioLogeado lanza el error 401)
    @PostMapping("/tareas/{id}/hecha")
    public String cambiarHecha(@PathVariable(value="id") Long idTarea, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        try {
            TareaData cambiada = tareaService.cambiarHecha(idTarea);
            // 028: si con esta tarea ya están todas hechas, "Mis tareas" lanza el confeti
            ProgresoData progreso = tareaService.progresoUsuario(tarea.getUsuarioId());
            if (cambiada.getEstado() == EstadoTarea.HECHA && progreso.getTotal() > 0
                    && progreso.getHechas() == progreso.getTotal()) {
                flash.addFlashAttribute("celebrar", true);
                flash.addFlashAttribute("mensaje", "¡Enhorabuena! Has terminado todas tus tareas");
            }
        } catch (TareaServiceException e) {
            // Una tarea de equipo: su estado se cambia en el tablero
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @DeleteMapping("/tareas/{id}")
    @ResponseBody
    // La anotación @ResponseBody sirve para que la cadena devuelta sea la resupuesta
    // de la petición HTTP, en lugar de una plantilla thymeleaf
    public String borrarTarea(@PathVariable(value="id") Long idTarea, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        tareaService.borraTarea(idTarea);
        return "";
    }
}


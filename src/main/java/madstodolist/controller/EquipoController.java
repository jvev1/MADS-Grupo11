package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.ComentarioNotFoundException;
import madstodolist.controller.exception.EquipoNotFoundException;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoAutorizadoException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.CambioEstadoData;
import madstodolist.dto.ComentarioData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.ProgresoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Comentario;
import madstodolist.model.EstadoTarea;
import madstodolist.service.ComentarioService;
import madstodolist.service.ComentarioServiceException;
import madstodolist.service.EquipoService;
import madstodolist.service.EquipoServiceException;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class EquipoController {

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ComentarioService comentarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    private Long comprobarUsuarioLogeado() {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (idUsuarioLogeado == null)
            throw new UsuarioNoLogeadoException();
        return idUsuarioLogeado;
    }

    private boolean esAdministrador(Long idUsuario) {
        UsuarioData usuario = usuarioService.findById(idUsuario);
        return usuario != null && usuario.isAdmin();
    }

    private void comprobarUsuarioAdministrador() {
        Long idUsuarioLogeado = comprobarUsuarioLogeado();
        if (!esAdministrador(idUsuarioLogeado))
            throw new UsuarioNoAutorizadoException();
    }

    private void comprobarPuedeGestionar(Long idEquipo) {
        Long idUsuario = comprobarUsuarioLogeado();
        comprobarEquipoExiste(idEquipo);
        if (!esAdministrador(idUsuario) && !equipoService.esResponsable(idEquipo, idUsuario))
            throw new UsuarioNoAutorizadoException();
    }

    private void comprobarEquipoExiste(Long idEquipo) {
        try {
            equipoService.recuperarEquipo(idEquipo);
        } catch (EquipoServiceException e) {
            throw new EquipoNotFoundException();
        }
    }


    // Comprueba que el usuario logeado es miembro del equipo y que la tarea pertenece a ese equipo.
    // Lanza 401 si no es miembro y 404 si la tarea no existe o es de otro equipo
    private void comprobarMiembroYTareaDelEquipo(Long idEquipo, Long idTarea) {
        Long idUsuario = comprobarUsuarioLogeado();
        comprobarEquipoExiste(idEquipo);
        if (!equipoService.esMiembro(idEquipo, idUsuario))
            throw new UsuarioNoAutorizadoException();
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null || !idEquipo.equals(tarea.getEquipoId()))
            throw new TareaNotFoundException();
    }

    private Long comprobarComentarioPropio(Long idEquipo, Long idTarea, Long idComentario) {
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        ComentarioData comentario = comentarioService.findById(idComentario);
        if (comentario == null || !idTarea.equals(comentario.getTareaId()))
            throw new ComentarioNotFoundException();
        Long idUsuario = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(comentario.getAutorId()))
            throw new UsuarioNoAutorizadoException();
        return idUsuario;
    }

    @GetMapping("/equipos")
    public String listadoEquipos(Model model) {
        Long idUsuario = comprobarUsuarioLogeado();
        List<EquipoData> equipos = equipoService.findAllOrdenadoPorNombre();
        Map<Long,Integer> numUsuarios = new HashMap<>();
        Map<Long,Integer> progresoEquipos = new HashMap<>();
        for(EquipoData equipo : equipos){
            numUsuarios.put(equipo.getId(),equipoService.numUsuariosEquipo(equipo.getId()));
            progresoEquipos.put(equipo.getId(), tareaService.progresoEquipo(equipo.getId()).getPorcentaje());
        }
        boolean esAdmin = esAdministrador(idUsuario);
        // Equipos que el usuario puede gestionar: todos si es admin; si no, de los que es responsable
        Set<Long> equiposGestionables = equipos.stream()
                .filter(equipo -> esAdmin || idUsuario.equals(equipo.getResponsableId()))
                .map(EquipoData::getId)
                .collect(Collectors.toSet());
        model.addAttribute("equipos", equipos);
        model.addAttribute("equiposUsuario", equipoService.equiposUsuario(idUsuario));
        model.addAttribute("esAdmin", esAdmin);
        model.addAttribute("idUsuario", idUsuario);
        model.addAttribute("equiposGestionables", equiposGestionables);
        model.addAttribute("numUsuarios", numUsuarios);
        model.addAttribute("progresoEquipos", progresoEquipos);
        return "listaEquipos";
    }

    @GetMapping("/equipos/{id}")
    public String miembrosEquipo(@PathVariable(value="id") Long idEquipo, Model model) {
        Long idUsuario = comprobarUsuarioLogeado();
        try {
            model.addAttribute("equipo", equipoService.recuperarEquipo(idEquipo));
            model.addAttribute("usuarios", equipoService.usuariosEquipo(idEquipo));
            // Responsable del equipo (null en los equipos antiguos) y permisos del usuario logeado
            boolean esResponsable = equipoService.esResponsable(idEquipo, idUsuario);
            model.addAttribute("responsable", equipoService.responsableEquipo(idEquipo));
            model.addAttribute("esResponsable", esResponsable);
            model.addAttribute("puedeGestionar", esResponsable || esAdministrador(idUsuario));
            // Solo los miembros ven las tareas del equipo
            boolean esMiembro = equipoService.esMiembro(idEquipo, idUsuario);
            model.addAttribute("esMiembro", esMiembro);
            if (esMiembro) {
                List<TareaData> tareasEquipo = tareaService.tareasEquipo(idEquipo);
                model.addAttribute("tareasEquipo", tareasEquipo);
                model.addAttribute("progreso", tareaService.progresoEquipo(idEquipo));
                // 026: número de comentarios de cada tarea
                model.addAttribute("numComentarios", comentarioService.numComentarios(
                        tareasEquipo.stream().map(TareaData::getId).collect(Collectors.toList())));
            }
        } catch (EquipoServiceException e) {
            throw new EquipoNotFoundException();
        }
        return "listaMiembrosEquipo";
    }


    @GetMapping("/equipos/{id}/tablero")
    public String tableroEquipo(@PathVariable(value="id") Long idEquipo, Model model) {
        Long idUsuario = comprobarUsuarioLogeado();
        comprobarEquipoExiste(idEquipo);
        if (!equipoService.esMiembro(idEquipo, idUsuario))
            throw new UsuarioNoAutorizadoException();
        model.addAttribute("equipo", equipoService.recuperarEquipo(idEquipo));
        Map<EstadoTarea, List<TareaData>> columnas = tareaService.tareasEquipoPorEstado(idEquipo);
        model.addAttribute("columnas", columnas);
        model.addAttribute("progreso", tareaService.progresoEquipo(idEquipo));
        // 026: número de comentarios de cada tarea
        model.addAttribute("numComentarios", comentarioService.numComentarios(columnas.values().stream()
                .flatMap(List::stream).map(TareaData::getId).collect(Collectors.toList())));
        return "tableroEquipo";
    }


    @PostMapping("/equipos/{id}/tareas/nueva")
    public String nuevaTareaEquipo(@PathVariable(value="id") Long idEquipo,
                                   @RequestParam(value="titulo") String titulo,
                                   @RequestParam(value="fechaLimite", required=false)
                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaLimite,
                                   RedirectAttributes flash) {
        Long idUsuario = comprobarUsuarioLogeado();
        comprobarEquipoExiste(idEquipo);
        // El permiso se comprueba aquí (401) y también en el servicio
        if (!equipoService.esMiembro(idEquipo, idUsuario))
            throw new UsuarioNoAutorizadoException();
        try {
            TareaData nueva = tareaService.nuevaTareaEquipo(idEquipo, idUsuario, titulo);
            // 022: la fecha límite es opcional
            if (fechaLimite != null)
                tareaService.establecerFechaLimite(nueva.getId(), fechaLimite);
            flash.addFlashAttribute("mensaje", "Tarea añadida al equipo");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo;
    }

    @GetMapping("/equipos/{idEquipo}/tareas/{idTarea}")
    public String detalleTareaEquipo(@PathVariable(value="idEquipo") Long idEquipo,
                                     @PathVariable(value="idTarea") Long idTarea,
                                     Model model) {
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        model.addAttribute("equipo", equipoService.recuperarEquipo(idEquipo));
        model.addAttribute("tarea", tareaService.findById(idTarea));
        model.addAttribute("comentarios", comentarioService.comentariosTarea(idTarea));
        model.addAttribute("idUsuario", managerUserSession.usuarioLogeado());
        model.addAttribute("longitudMaxima", Comentario.LONGITUD_MAXIMA);
        return "detalleTareaEquipo";
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/comentarios")
    public String nuevoComentario(@PathVariable(value="idEquipo") Long idEquipo,
                                  @PathVariable(value="idTarea") Long idTarea,
                                  @RequestParam(value="texto", required=false) String texto,
                                  RedirectAttributes flash) {
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        try {
            comentarioService.nuevoComentario(idTarea, managerUserSession.usuarioLogeado(), texto);
            flash.addFlashAttribute("mensaje", "Comentario añadido");
        } catch (ComentarioServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo + "/tareas/" + idTarea;
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/comentarios/{idComentario}/borrar")
    public String borrarComentario(@PathVariable(value="idEquipo") Long idEquipo,
                                   @PathVariable(value="idTarea") Long idTarea,
                                   @PathVariable(value="idComentario") Long idComentario,
                                   RedirectAttributes flash) {
        Long idUsuario = comprobarComentarioPropio(idEquipo, idTarea, idComentario);
        comentarioService.borrarComentario(idComentario, idUsuario);
        flash.addFlashAttribute("mensaje", "Comentario borrado");
        return "redirect:/equipos/" + idEquipo + "/tareas/" + idTarea;
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/comentarios/{idComentario}/editar")
    public String editarComentario(@PathVariable(value="idEquipo") Long idEquipo,
                                   @PathVariable(value="idTarea") Long idTarea,
                                   @PathVariable(value="idComentario") Long idComentario,
                                   @RequestParam(value="texto", required=false) String texto,
                                   RedirectAttributes flash) {
        Long idUsuario = comprobarComentarioPropio(idEquipo, idTarea, idComentario);
        try {
            comentarioService.modificarComentario(idComentario, idUsuario, texto);
            flash.addFlashAttribute("mensaje", "Comentario modificado");
        } catch (ComentarioServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo + "/tareas/" + idTarea;
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/responsable")
    public String asignarResponsable(@PathVariable(value="idEquipo") Long idEquipo,
                                     @PathVariable(value="idTarea") Long idTarea,
                                     @RequestParam(value="responsableId", required=false) Long idResponsable,
                                     RedirectAttributes flash) {
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        try {
            tareaService.asignarResponsable(idTarea, idResponsable);
            flash.addFlashAttribute("mensaje", "Responsable actualizado");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo;
    }

    // 022: pone, cambia o quita (si llega vacía) la fecha límite de una tarea del equipo
    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/fecha")
    public String cambiarFechaLimite(@PathVariable(value="idEquipo") Long idEquipo,
                                     @PathVariable(value="idTarea") Long idTarea,
                                     @RequestParam(value="fechaLimite", required=false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaLimite,
                                     RedirectAttributes flash) {
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        tareaService.establecerFechaLimite(idTarea, fechaLimite);
        flash.addFlashAttribute("mensaje", "Fecha límite actualizada");
        return "redirect:/equipos/" + idEquipo;
    }


    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/estado")
    public String cambiarEstadoTarea(@PathVariable(value="idEquipo") Long idEquipo,
                                     @PathVariable(value="idTarea") Long idTarea,
                                     @RequestParam(value="estado") EstadoTarea estado,
                                     RedirectAttributes flash) {
        // Si "estado" no es PENDIENTE, EN_CURSO o HECHA, Spring responde 400 antes de entrar aquí
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        tareaService.cambiarEstado(idTarea, estado);
        flash.addFlashAttribute("mensaje", "Estado actualizado");
        return "redirect:/equipos/" + idEquipo;
    }

    @GetMapping("/equipos/nuevo")
    public String formNuevoEquipo(@ModelAttribute EquipoData equipoData) {
        comprobarUsuarioLogeado();
        return "formNuevoEquipo";
    }

    @PostMapping("/equipos/nuevo")
    public String nuevoEquipo(@ModelAttribute EquipoData equipoData, RedirectAttributes flash) {
        Long idUsuario = comprobarUsuarioLogeado();
        try {
            // Quien crea el equipo queda como miembro y responsable
            equipoService.crearEquipo(equipoData.getNombre(), equipoData.getDescripcion(), idUsuario);
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/equipos/nuevo";
        }
        flash.addFlashAttribute("mensaje", "Equipo creado correctamente");
        return "redirect:/equipos";
    }

    @GetMapping("/equipos/{id}/editar")
    public String formEditarEquipo(@PathVariable(value="id") Long idEquipo, @ModelAttribute EquipoData equipoData,
                                   Model model) {
        comprobarPuedeGestionar(idEquipo);
        try {
            EquipoData equipo = equipoService.recuperarEquipo(idEquipo);
            model.addAttribute("equipo", equipo);
            equipoData.setNombre(equipo.getNombre());
            equipoData.setDescripcion(equipo.getDescripcion());
        } catch (EquipoServiceException e) {
            throw new EquipoNotFoundException();
        }
        return "formEditarEquipo";
    }

    @PostMapping("/equipos/{id}/editar")
    public String grabarEquipoModificado(@PathVariable(value="id") Long idEquipo, @ModelAttribute EquipoData equipoData,
                                         RedirectAttributes flash) {
        comprobarPuedeGestionar(idEquipo);
        try {
            equipoService.modificarEquipo(idEquipo, equipoData.getNombre(), equipoData.getDescripcion());
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/equipos/" + idEquipo + "/editar";
        }
        flash.addFlashAttribute("mensaje", "Equipo modificado correctamente");
        return "redirect:/equipos";
    }

    @DeleteMapping("/equipos/{id}")
    @ResponseBody
    public String borrarEquipo(@PathVariable(value="id") Long idEquipo) {
        comprobarUsuarioAdministrador();
        try {
            equipoService.borrarEquipo(idEquipo);
        } catch (EquipoServiceException e) {
            throw new EquipoNotFoundException();
        }
        return "";
    }

    @PostMapping("/equipos/{id}/unirme")
    public String unirmeAEquipo(@PathVariable(value="id") Long idEquipo, RedirectAttributes flash) {
        Long idUsuario = comprobarUsuarioLogeado();
        comprobarEquipoExiste(idEquipo);
        try {
            equipoService.añadirUsuarioAEquipo(idEquipo, idUsuario);
            flash.addFlashAttribute("mensaje", "Te has unido al equipo");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos";
    }

    @PostMapping("/equipos/{id}/salir")
    public String salirDeEquipo(@PathVariable(value="id") Long idEquipo, RedirectAttributes flash) {
        Long idUsuario = comprobarUsuarioLogeado();
        comprobarEquipoExiste(idEquipo);
        try {
            equipoService.eliminarUsuarioDeEquipo(idEquipo, idUsuario);
            flash.addFlashAttribute("mensaje", "Has salido del equipo");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos";
    }

    // El responsable (o el admin) expulsa a un miembro. Sus tareas del equipo quedan sin asignar
    @PostMapping("/equipos/{id}/miembros/{idUsuario}/expulsar")
    public String expulsarMiembro(@PathVariable(value="id") Long idEquipo,
                                  @PathVariable(value="idUsuario") Long idMiembro,
                                  RedirectAttributes flash) {
        comprobarPuedeGestionar(idEquipo);
        try {
            equipoService.eliminarUsuarioDeEquipo(idEquipo, idMiembro);
            flash.addFlashAttribute("mensaje", "Miembro expulsado del equipo");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo;
    }

    @PostMapping("/equipos/{id}/traspasar")
    public String traspasarResponsabilidad(@PathVariable(value="id") Long idEquipo,
                                           @RequestParam(value="idUsuario") Long idNuevoResponsable,
                                           RedirectAttributes flash) {
        comprobarPuedeGestionar(idEquipo);
        try {
            equipoService.traspasarResponsabilidad(idEquipo, idNuevoResponsable);
            UsuarioData nuevo = equipoService.responsableEquipo(idEquipo);
            String nombre = (nuevo.getNombre() == null || nuevo.getNombre().trim().isEmpty())
                    ? nuevo.getEmail() : nuevo.getNombre();
            flash.addFlashAttribute("mensaje", "Ahora el responsable del equipo es " + nombre);
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo;
    }

    // Endpoint JSON del tablero Kanban: cambia el estado de la tarea y devuelve el progreso
    // actualizado del equipo, para que la página lo pinte sin recargar
    @PatchMapping("/api/equipos/{idEquipo}/tareas/{idTarea}/estado")
    @ResponseBody
    public ProgresoData cambiarEstadoDesdeTablero(@PathVariable(value="idEquipo") Long idEquipo,
                                                  @PathVariable(value="idTarea") Long idTarea,
                                                  @RequestBody CambioEstadoData cambio) {
        // Un estado que no existe en el enum hace que Spring responda 400 al leer el JSON
        comprobarMiembroYTareaDelEquipo(idEquipo, idTarea);
        if (cambio.getEstado() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta el estado");
        tareaService.cambiarEstado(idTarea, cambio.getEstado());
        return tareaService.progresoEquipo(idEquipo);
    }
}

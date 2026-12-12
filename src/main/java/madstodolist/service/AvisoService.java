package madstodolist.service;

import madstodolist.dto.AvisoData;
import madstodolist.model.Equipo;
import madstodolist.model.PlazoTarea;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Avisos de incumplimiento de fechas (historia 023).
// No se guardan: se calculan cada vez a partir de las tareas del equipo. Hay aviso cuando un
// miembro (que no es el responsable) tiene una tarea del equipo asignada, vencida y sin hacer,
// y el responsable no ha descartado ese aviso. Así, si el miembro termina la tarea, cambia la
// fecha o la tarea se reasigna, el aviso desaparece solo
@Service
public class AvisoService {

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private EquipoRepository equipoRepository;
    @Autowired
    private EquipoService equipoService;

    // Tareas vencidas, sin hacer y con aviso sin descartar que un miembro tiene en un equipo
    private List<Tarea> tareasConAviso(Equipo equipo, Usuario miembro, LocalDate hoy) {
        return equipo.getTareas().stream()
                .filter(t -> miembro.equals(t.getResponsable()))
                .filter(t -> !t.isAvisoDescartado())
                .filter(t -> PlazoTarea.de(t.getFechaLimite(), t.getEstado(), hoy) == PlazoTarea.VENCIDA)
                .sorted(Comparator.comparing(Tarea::getFechaLimite).thenComparing(Tarea::getId))
                .collect(Collectors.toList());
    }

    // Avisos pendientes de los equipos de los que el usuario es responsable.
    // Ordenados por equipo y, dentro de cada equipo, por el miembro más atrasado primero
    @Transactional(readOnly = true)
    public List<AvisoData> avisosPendientes(Long idResponsable) {
        return avisosPendientes(idResponsable, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<AvisoData> avisosPendientes(Long idResponsable, LocalDate hoy) {
        List<AvisoData> avisos = new ArrayList<>();
        Usuario usuario = idResponsable == null ? null : usuarioRepository.findById(idResponsable).orElse(null);
        if (usuario == null) return avisos;

        List<Equipo> equipos = usuario.getEquipos().stream()
                .filter(e -> usuario.equals(e.getResponsable()))
                .sorted(Comparator.comparing(Equipo::getNombre).thenComparing(Equipo::getId))
                .collect(Collectors.toList());
        for (Equipo equipo : equipos) {
            // tareas con aviso agrupadas por el miembro que las tiene asignadas
            Map<Usuario, List<Tarea>> porMiembro = new LinkedHashMap<>();
            for (Usuario miembro : equipo.getUsuarios()) {
                if (miembro.equals(usuario)) continue;   // el responsable no se avisa a sí mismo
                List<Tarea> tareas = tareasConAviso(equipo, miembro, hoy);
                if (!tareas.isEmpty()) porMiembro.put(miembro, tareas);
            }
            List<AvisoData> delEquipo = new ArrayList<>();
            porMiembro.forEach((miembro, tareas) -> delEquipo.add(crearAviso(equipo, miembro, tareas, hoy)));
            delEquipo.sort(Comparator.comparingLong(AvisoData::getMaxDiasRetraso).reversed()
                    .thenComparing(AvisoData::getMiembroNombre));
            avisos.addAll(delEquipo);
        }
        return avisos;
    }

    private AvisoData crearAviso(Equipo equipo, Usuario miembro, List<Tarea> tareas, LocalDate hoy) {
        AvisoData aviso = new AvisoData();
        aviso.setEquipoId(equipo.getId());
        aviso.setEquipoNombre(equipo.getNombre());
        aviso.setMiembroId(miembro.getId());
        aviso.setMiembroNombre(nombreVisible(miembro));
        for (Tarea t : tareas) {
            aviso.getTareas().add(new AvisoData.TareaVencida(t.getId(), t.getTitulo(), t.getFechaLimite(),
                    ChronoUnit.DAYS.between(t.getFechaLimite(), hoy)));
        }
        return aviso;
    }

    // Si el usuario es responsable de algún equipo. El menú solo enseña el enlace "Avisos" a esos usuarios,
    // porque son los únicos que reciben avisos
    @Transactional(readOnly = true)
    public boolean esResponsableDeAlgunEquipo(Long idUsuario) {
        Usuario usuario = idUsuario == null ? null : usuarioRepository.findById(idUsuario).orElse(null);
        return usuario != null && usuario.getEquipos().stream().anyMatch(e -> usuario.equals(e.getResponsable()));
    }


    // Número de avisos pendientes de un usuario (es el número que sale en el menú).
    // Si no hay usuario o no es responsable de ningún equipo, 0
    @Transactional(readOnly = true)
    public int numAvisosPendientes(Long idUsuario) {
        return avisosPendientes(idUsuario).size();
    }

    // Quita un aviso sin expulsar: sus tareas vencidas dejan de avisar (hasta que cambie la fecha
    // o el responsable de la tarea). Devuelve el nombre del miembro
    @Transactional
    public String descartarAviso(Long idEquipo, Long idMiembro) {
        Equipo equipo = getEquipo(idEquipo);
        Usuario miembro = getMiembro(equipo, idMiembro);
        List<Tarea> tareas = tareasConAviso(equipo, miembro, LocalDate.now());
        if (tareas.isEmpty())
            throw new AvisoServiceException("Este aviso ya no está pendiente");
        tareas.forEach(t -> t.setAvisoDescartado(true));
        return nombreVisible(miembro);
    }

    // Expulsa del equipo a un miembro que tiene un aviso pendiente. Sus tareas del equipo quedan sin
    // asignar. Devuelve el nombre del miembro
    @Transactional
    public String expulsarPorIncumplimiento(Long idEquipo, Long idMiembro) {
        Equipo equipo = getEquipo(idEquipo);
        Usuario miembro = getMiembro(equipo, idMiembro);
        if (tareasConAviso(equipo, miembro, LocalDate.now()).isEmpty())
            throw new AvisoServiceException("Este aviso ya no está pendiente");
        equipoService.eliminarUsuarioDeEquipo(idEquipo, idMiembro);
        return nombreVisible(miembro);
    }

    private String nombreVisible(Usuario usuario) {
        return usuario.getNombre() == null || usuario.getNombre().isEmpty() ? usuario.getEmail() : usuario.getNombre();
    }

    private Equipo getEquipo(Long idEquipo) {
        return equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new AvisoServiceException("No existe el equipo " + idEquipo));
    }

    // El miembro tiene que pertenecer al equipo y no puede ser su responsable (a él no se le avisa)
    private Usuario getMiembro(Equipo equipo, Long idMiembro) {
        Usuario miembro = equipo.getUsuarios().stream()
                .filter(u -> u.getId().equals(idMiembro))
                .findFirst()
                .orElseThrow(() -> new AvisoServiceException("El usuario " + idMiembro + " no pertenece al equipo"));
        if (miembro.equals(equipo.getResponsable()))
            throw new AvisoServiceException("El responsable del equipo no recibe avisos");
        return miembro;
    }
}
package madstodolist.service;

import madstodolist.model.Tarea;
import madstodolist.repository.TareaRepository;
import madstodolist.model.Usuario;
import madstodolist.repository.UsuarioRepository;
import madstodolist.dto.TareaData;
import madstodolist.dto.ProgresoData;
import madstodolist.model.EstadoTarea;
import madstodolist.model.PrioridadTarea;
import madstodolist.model.Equipo;
import madstodolist.model.Categoria;
import madstodolist.repository.CategoriaRepository;
import madstodolist.repository.EquipoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.modelmapper.ModelMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

import java.util.stream.Collectors;


@Service
public class TareaService {

    Logger logger = LoggerFactory.getLogger(TareaService.class);

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private EquipoRepository equipoRepository;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private CategoriaRepository categoriaRepository;

    // Crea una tarea con la prioridad por defecto (MEDIA). Se mantiene para no romper el código existente
    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea) {
        return nuevaTareaUsuario(idUsuario, tituloTarea, PrioridadTarea.MEDIA);
    }

    // 016: crea una tarea con la prioridad indicada (si llega null, MEDIA)
    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, PrioridadTarea prioridad) {
        logger.debug("Añadiendo tarea " + tituloTarea + " al usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al crear tarea " + tituloTarea);
        }
        Tarea tarea = new Tarea(usuario, tituloTarea);
        tarea.setPrioridad(prioridad != null ? prioridad : PrioridadTarea.MEDIA);
        tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuario(Long idUsuario) {
        logger.debug("Devolviendo todas las tareas del usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar tareas ");
        }
        // Hacemos uso de Java Stream API para mapear la lista de entidades a DTOs.
                // Solo las tareas personales: las de equipo se ven en la página del equipo
        List<TareaData> tareas = usuario.getTareas().stream()
                .filter(tarea -> tarea.getEquipo() == null)
                .map(tarea -> modelMapper.map(tarea, TareaData.class))
                .collect(Collectors.toList());
        // 017: primero las destacadas y, dentro de cada grupo, por id (orden de creación)
        tareas.sort(Comparator.comparing((TareaData t) -> !t.isDestacada())
                .thenComparing(TareaData::getId));
        return tareas;
    }

    // 018: tareas personales del usuario filtradas y ordenadas.
    //  - texto: si no está vacío, solo las tareas cuyo título lo contiene (sin distinguir mayúsculas)
    //  - prioridad: si no es null, solo las tareas de esa prioridad
    //  - orden: "prioridad" (alta > media > baja), "alfabetico" o cualquier otro valor (destacadas primero)
    @Transactional(readOnly = true)
    public List<TareaData> buscarTareasUsuario(Long idUsuario, String texto, PrioridadTarea prioridad, String orden) {
        return buscarTareasUsuario(idUsuario, texto, prioridad, null, orden);
    }

    // 019: igual que el anterior, y además idCategoria: si no es null, solo las tareas de esa categoría
    @Transactional(readOnly = true)
    public List<TareaData> buscarTareasUsuario(Long idUsuario, String texto, PrioridadTarea prioridad,
                                               Long idCategoria, String orden) {
        // Partimos del listado normal, que ya viene con las destacadas primero
        List<TareaData> tareas = allTareasUsuario(idUsuario);
        String buscado = texto == null ? "" : texto.trim().toLowerCase();

        List<TareaData> resultado = tareas.stream()
                .filter(tarea -> buscado.isEmpty() || tarea.getTitulo().toLowerCase().contains(buscado))
                .filter(tarea -> prioridad == null || tarea.getPrioridad() == prioridad)
                .filter(tarea -> idCategoria == null || idCategoria.equals(tarea.getCategoriaId()))
                .collect(Collectors.toList());

        if ("prioridad".equals(orden)) {
            // El enum se compara por su orden de declaración: ALTA, MEDIA, BAJA
            resultado.sort(Comparator.comparing(TareaData::getPrioridad).thenComparing(TareaData::getId));
        } else if ("alfabetico".equals(orden)) {
            resultado.sort(Comparator.comparing(TareaData::getTitulo, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(TareaData::getId));
        }
        return resultado;
    }

    // 019: pone a la tarea la categoría indicada, o se la quita si idCategoria es null.
    // La categoría tiene que ser del mismo usuario que la tarea
    @Transactional
    public TareaData asignarCategoria(Long idTarea, Long idCategoria) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        if (idCategoria == null) {
            tarea.setCategoria(null);
        } else {
            Categoria categoria = categoriaRepository.findById(idCategoria)
                    .orElseThrow(() -> new TareaServiceException("No existe la categoría " + idCategoria));
            if (!categoria.getUsuario().getId().equals(tarea.getUsuario().getId()))
                throw new TareaServiceException("La categoría no pertenece al usuario de la tarea");
            tarea.setCategoria(categoria);
        }
        return modelMapper.map(tarea, TareaData.class);
    }

    // 017: marca la tarea como destacada o, si ya lo estaba, la desmarca (como un interruptor)
    @Transactional
    public TareaData cambiarDestacada(Long idTarea) {
        logger.debug("Cambiando destacada de la tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        tarea.setDestacada(!tarea.isDestacada());
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional(readOnly = true)
    public TareaData findById(Long tareaId) {
        logger.debug("Buscando tarea " + tareaId);
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        if (tarea == null) return null;
        else return modelMapper.map(tarea, TareaData.class);
    }

    // Cambia solo el título y deja la prioridad como estaba
    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo) {
        return modificaTarea(idTarea, nuevoTitulo, null);
    }

    // 016: cambia el título y la prioridad (si la prioridad llega null, no se toca)
    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, PrioridadTarea nuevaPrioridad) {
        logger.debug("Modificando tarea " + idTarea + " - " + nuevoTitulo);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        tarea.setTitulo(nuevoTitulo);
        if (nuevaPrioridad != null) tarea.setPrioridad(nuevaPrioridad);
        tarea = tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public void borraTarea(Long idTarea) {
        logger.debug("Borrando tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        tareaRepository.delete(tarea);
    }

    @Transactional
    public boolean usuarioContieneTarea(Long usuarioId, Long tareaId) {
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (tarea == null || usuario == null) {
            throw new TareaServiceException("No existe tarea o usuario id");
        }
        return usuario.getTareas().contains(tarea);
    }



    // Crea una tarea dentro de un equipo. Solo pueden crearla sus miembros
    @Transactional
    public TareaData nuevaTareaEquipo(Long idEquipo, Long idUsuario, String tituloTarea) {
        logger.debug("Añadiendo tarea " + tituloTarea + " al equipo " + idEquipo);
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaServiceException("No existe el equipo " + idEquipo));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new TareaServiceException("No existe el usuario " + idUsuario));
        if (!equipo.getUsuarios().contains(usuario))
            throw new TareaServiceException("El usuario " + idUsuario + " no es miembro del equipo " + idEquipo);
        if (tituloTarea == null || tituloTarea.trim().isEmpty())
            throw new TareaServiceException("El título de la tarea no puede estar vacío");
        Tarea tarea = new Tarea(usuario, tituloTarea);
        tarea.setEquipo(equipo);
        tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    // Devuelve las tareas de un equipo ordenadas por id
    @Transactional(readOnly = true)
    public List<TareaData> tareasEquipo(Long idEquipo) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaServiceException("No existe el equipo " + idEquipo));
        return equipo.getTareas().stream()
                .sorted(Comparator.comparing(Tarea::getId))
                .map(tarea -> modelMapper.map(tarea, TareaData.class))
                .collect(Collectors.toList());
    }


    // Asigna (o quita, si idResponsable es null) el responsable de una tarea de equipo.
    // El responsable tiene que ser miembro del equipo de la tarea
    @Transactional
    public TareaData asignarResponsable(Long idTarea, Long idResponsable) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        if (tarea.getEquipo() == null)
            throw new TareaServiceException("Solo se pueden asignar tareas de equipo");
        if (idResponsable == null) {
            tarea.setResponsable(null);
        } else {
            Usuario responsable = usuarioRepository.findById(idResponsable)
                    .orElseThrow(() -> new TareaServiceException("No existe el usuario " + idResponsable));
            if (!tarea.getEquipo().getUsuarios().contains(responsable))
                throw new TareaServiceException("El responsable tiene que ser miembro del equipo");
            tarea.setResponsable(responsable);
        }
        tarea.setAvisoDescartado(false);
        return modelMapper.map(tarea, TareaData.class);
    }

    // Tareas de equipo de las que se encarga un usuario, ordenadas por id
    @Transactional(readOnly = true)
    public List<TareaData> tareasAsignadas(Long idUsuario) {
        return tareaRepository.findByResponsableId(idUsuario).stream()
                .sorted(Comparator.comparing(Tarea::getId))
                .map(tarea -> modelMapper.map(tarea, TareaData.class))
                .collect(Collectors.toList());
    }



    // Cambia el estado de una tarea de equipo
    @Transactional
    public TareaData cambiarEstado(Long idTarea, EstadoTarea estado) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        if (tarea.getEquipo() == null)
            throw new TareaServiceException("Solo se puede cambiar el estado de las tareas de equipo");
        if (estado == null)
            throw new TareaServiceException("El estado no puede estar vacío");
        tarea.setEstado(estado);
        return modelMapper.map(tarea, TareaData.class);
    }

    // 020: marca una tarea personal como hecha o, si ya lo estaba, la vuelve a pendiente.
    // Las tareas de equipo no: su estado se cambia en el tablero del equipo (historia 013)
    @Transactional
    public TareaData cambiarHecha(Long idTarea) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        if (tarea.getEquipo() != null)
            throw new TareaServiceException("Las tareas de equipo cambian de estado en el tablero del equipo");
        tarea.setEstado(tarea.getEstado() == EstadoTarea.HECHA ? EstadoTarea.PENDIENTE : EstadoTarea.HECHA);
        return modelMapper.map(tarea, TareaData.class);
    }

    // 020: progreso del usuario: sus tareas personales más las de equipo asignadas a él
    // (las dos listas de "Mis tareas"), contando cuántas están hechas
    @Transactional(readOnly = true)
    public ProgresoData progresoUsuario(Long idUsuario) {
        List<TareaData> tareas = new ArrayList<>(allTareasUsuario(idUsuario));
        tareas.addAll(tareasAsignadas(idUsuario));
        int hechas = (int) tareas.stream()
                .filter(tarea -> tarea.getEstado() == EstadoTarea.HECHA)
                .count();
        return new ProgresoData(hechas, tareas.size());
    }

    // Cuántas tareas del equipo están hechas sobre el total
    @Transactional(readOnly = true)
    public ProgresoData progresoEquipo(Long idEquipo) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaServiceException("No existe el equipo " + idEquipo));
        int total = equipo.getTareas().size();
        int hechas = (int) equipo.getTareas().stream()
                .filter(tarea -> tarea.getEstado() == EstadoTarea.HECHA)
                .count();
        return new ProgresoData(hechas, total);
    }

    // Tareas del equipo agrupadas por estado, en el orden de las columnas del tablero.
    // Todas las columnas aparecen aunque estén vacías
    @Transactional(readOnly = true)
    public Map<EstadoTarea, List<TareaData>> tareasEquipoPorEstado(Long idEquipo) {
        Map<EstadoTarea, List<TareaData>> columnas = new EnumMap<>(EstadoTarea.class);
        for (EstadoTarea estado : EstadoTarea.values())
            columnas.put(estado, new ArrayList<>());
        for (TareaData tarea : tareasEquipo(idEquipo))
            columnas.get(tarea.getEstado()).add(tarea);
        return columnas;
    }


    // 022: pone, cambia o quita (si fechaLimite es null) la fecha límite de una tarea.
    // Vale para tareas personales y de equipo
    @Transactional
    public TareaData establecerFechaLimite(Long idTarea, LocalDate fechaLimite) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        tarea.setFechaLimite(fechaLimite);
        tarea.setAvisoDescartado(false);
        return modelMapper.map(tarea, TareaData.class);
    }

    // 022: tareas con fecha límite que ve un usuario en su calendario: las personales y las
    // de equipo que tiene asignadas. Ordenadas por fecha y, a igualdad de fecha, por id
    @Transactional(readOnly = true)
    public List<TareaData> tareasConFechaLimite(Long idUsuario) {
        List<TareaData> tareas = new ArrayList<>(allTareasUsuario(idUsuario));
        tareas.addAll(tareasAsignadas(idUsuario));
        return tareas.stream()
                .filter(tarea -> tarea.getFechaLimite() != null)
                .sorted(Comparator.comparing(TareaData::getFechaLimite).thenComparing(TareaData::getId))
                .collect(Collectors.toList());
    }
}
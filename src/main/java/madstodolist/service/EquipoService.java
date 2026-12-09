package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Equipo;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.UsuarioRepository;
import madstodolist.repository.TareaRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EquipoService {

    @Autowired
    EquipoRepository equipoRepository;

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Transactional(readOnly = true)
    public EquipoData recuperarEquipo(Long id) {
        Equipo equipo = getEquipoOrThrow(id);
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional
    public EquipoData modificarNombreEquipo(Long idEquipo, String nuevoNombre) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        comprobarNombreValido(nuevoNombre);
        equipo.setNombre(nuevoNombre);
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional
    public void borrarEquipo(Long idEquipo) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        // Primero se borran las tareas del equipo, para no dejar tareas huérfanas
        // ni violar la clave ajena tareas.equipo_id
        for (Tarea tarea : new ArrayList<>(equipo.getTareas())) {
            tarea.getUsuario().getTareas().remove(tarea);
            tareaRepository.delete(tarea);
        }
        for (Usuario usuario : new ArrayList<>(equipo.getUsuarios())) {
            equipo.removeUsuario(usuario);
        }
        equipoRepository.delete(equipo);
    }

    @Transactional(readOnly = true)
    public List<EquipoData> findAllOrdenadoPorNombre() {
        return equipoRepository.findAll().stream()
                .sorted(Comparator.comparing(Equipo::getNombre))
                .map(equipo -> modelMapper.map(equipo, EquipoData.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public void añadirUsuarioAEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        if (equipo.getUsuarios().contains(usuario))
            throw new EquipoServiceException("El usuario " + idUsuario + " ya pertenece al equipo " + idEquipo);
        equipo.addUsuario(usuario);
    }

    @Transactional
    public void eliminarUsuarioDeEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        if (!equipo.getUsuarios().contains(usuario))
            throw new EquipoServiceException("El usuario " + idUsuario + " no pertenece al equipo " + idEquipo);
        if (usuario.equals(equipo.getResponsable()))
            throw new EquipoServiceException("El responsable no puede abandonar ni ser expulsado del equipo");
        equipo.removeUsuario(usuario);
            // Las tareas del equipo de las que se encargaba quedan sin asignar
        for (Tarea tarea : equipo.getTareas()) {
            if (usuario.equals(tarea.getResponsable()))
                tarea.setResponsable(null);
        }
    }

    @Transactional(readOnly = true)
    public List<UsuarioData> usuariosEquipo(Long id) {
        Equipo equipo = getEquipoOrThrow(id);
        // Hacemos uso de Java Stream API para mapear la lista de entidades a DTOs.
        return equipo.getUsuarios().stream()
                .map(usuario -> modelMapper.map(usuario, UsuarioData.class))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EquipoData> equiposUsuario(Long idUsuario) {
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        return usuario.getEquipos().stream()
                .map(equipo -> modelMapper.map(equipo, EquipoData.class))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public int numUsuariosEquipo(Long id) {
        Equipo equipo = getEquipoOrThrow(id);
        return equipo.getUsuarios().size();
    }

    @Transactional(readOnly = true)
    public boolean esMiembro(Long idEquipo, Long idUsuario) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        return equipo.getUsuarios().stream().anyMatch(u -> u.getId().equals(idUsuario));
    }

    // Devuelve si el usuario es el responsable del equipo (false si el equipo no tiene responsable)
    @Transactional(readOnly = true)
    public boolean esResponsable(Long idEquipo, Long idUsuario) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        Usuario responsable = equipo.getResponsable();
        return responsable != null && responsable.getId().equals(idUsuario);
    }

    // Devuelve el responsable del equipo, o null si es un equipo antiguo sin responsable
    @Transactional(readOnly = true)
    public UsuarioData responsableEquipo(Long idEquipo) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        if (equipo.getResponsable() == null) return null;
        return modelMapper.map(equipo.getResponsable(), UsuarioData.class);
    }

    // 031: pone como responsable del equipo a uno de sus miembros. El antiguo responsable sigue siendo miembro.
    // Quién puede hacerlo (responsable o admin) se comprueba en el controller, como al editar o expulsar
    @Transactional
    public EquipoData traspasarResponsabilidad(Long idEquipo, Long idNuevoResponsable) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        Usuario nuevo = getUsuarioOrThrow(idNuevoResponsable);
        if (!equipo.getUsuarios().contains(nuevo))
            throw new EquipoServiceException("El nuevo responsable tiene que ser miembro del equipo");
        if (nuevo.equals(equipo.getResponsable()))
            throw new EquipoServiceException("Ese usuario ya es el responsable del equipo");
        equipo.setResponsable(nuevo);
        return modelMapper.map(equipo, EquipoData.class);
    }


    private void comprobarNombreValido(String nombre) {
        if (nombre == null || nombre.trim().isEmpty())
            throw new EquipoServiceException("El nombre del equipo no puede estar vacío");
    }

    private Equipo getEquipoOrThrow(Long idEquipo) {
        return equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));
    }

    private Usuario getUsuarioOrThrow(Long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuario));
    }

    @Transactional
    public EquipoData crearEquipo(String nombre) {
        return crearEquipo(nombre, null);
    }

    @Transactional
    public EquipoData crearEquipo(String nombre, String descripcion) {
        comprobarNombreValido(nombre);
        Equipo equipo = new Equipo(nombre, descripcion);
        equipo = equipoRepository.save(equipo);
        return modelMapper.map(equipo, EquipoData.class);
    }

    // Crea un equipo cuyo creador queda como miembro y responsable
    @Transactional
    public EquipoData crearEquipo(String nombre, String descripcion, Long idCreador) {
        comprobarNombreValido(nombre);
        Usuario creador = getUsuarioOrThrow(idCreador);
        Equipo equipo = new Equipo(nombre, descripcion);
        equipo.setResponsable(creador);
        equipo.addUsuario(creador);
        equipo = equipoRepository.save(equipo);
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional
    public EquipoData modificarEquipo(Long idEquipo, String nuevoNombre, String nuevaDescripcion) {
        Equipo equipo = getEquipoOrThrow(idEquipo);
        comprobarNombreValido(nuevoNombre);
        equipo.setNombre(nuevoNombre);
        equipo.setDescripcion(nuevaDescripcion);
        return modelMapper.map(equipo, EquipoData.class);
    }
}

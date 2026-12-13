package madstodolist.service;

import madstodolist.dto.ComentarioData;
import madstodolist.model.Comentario;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.ComentarioRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ComentarioService {

    @Autowired
    private ComentarioRepository comentarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ModelMapper modelMapper;


    @Transactional
    public ComentarioData nuevoComentario(Long idTarea, Long idAutor, String texto) {
        Tarea tarea = getTareaOrThrow(idTarea);
        if (tarea.getEquipo() == null)
            throw new ComentarioServiceException("Las tareas personales no tienen comentarios");
        Usuario autor = usuarioRepository.findById(idAutor)
                .orElseThrow(() -> new ComentarioServiceException("No existe el usuario " + idAutor));
        if (!tarea.getEquipo().getUsuarios().contains(autor))
            throw new ComentarioServiceException("Solo los miembros del equipo pueden comentar sus tareas");
        String textoLimpio = comprobarTexto(texto);
        Comentario comentario = comentarioRepository.save(new Comentario(tarea, autor, textoLimpio));
        return modelMapper.map(comentario, ComentarioData.class);
    }

    @Transactional(readOnly = true)
    public List<ComentarioData> comentariosTarea(Long idTarea) {
        getTareaOrThrow(idTarea);
        return comentarioRepository.findByTareaIdOrderByFechaAscIdAsc(idTarea).stream()
                .map(comentario -> modelMapper.map(comentario, ComentarioData.class))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> numComentarios(List<Long> idsTareas) {
        Map<Long, Long> numComentarios = new HashMap<>();
        for (Long idTarea : idsTareas)
            numComentarios.put(idTarea, comentarioRepository.countByTareaId(idTarea));
        return numComentarios;
    }

    @Transactional(readOnly = true)
    public ComentarioData findById(Long idComentario) {
        return comentarioRepository.findById(idComentario)
                .map(comentario -> modelMapper.map(comentario, ComentarioData.class))
                .orElse(null);
    }

    @Transactional
    public void borrarComentario(Long idComentario, Long idUsuario) {
        Comentario comentario = comentarioRepository.findById(idComentario)
                .orElseThrow(() -> new ComentarioServiceException("No existe el comentario " + idComentario));
        if (!comentario.getAutor().getId().equals(idUsuario))
            throw new ComentarioServiceException("Solo puedes borrar tus propios comentarios");
        comentario.getTarea().getComentarios().remove(comentario);
        comentarioRepository.delete(comentario);
    }

    @Transactional
    public ComentarioData modificarComentario(Long idComentario, Long idUsuario, String nuevoTexto) {
        Comentario comentario = comentarioRepository.findById(idComentario)
                .orElseThrow(() -> new ComentarioServiceException("No existe el comentario " + idComentario));
        if (!comentario.getAutor().getId().equals(idUsuario))
            throw new ComentarioServiceException("Solo puedes editar tus propios comentarios");
        String textoLimpio = comprobarTexto(nuevoTexto);
        if (!textoLimpio.equals(comentario.getTexto())) {
            comentario.setTexto(textoLimpio);
            comentario.setFechaEdicion(LocalDateTime.now());
        }
        return modelMapper.map(comentario, ComentarioData.class);
    }

    private String comprobarTexto(String texto) {
        if (texto == null || texto.trim().isEmpty())
            throw new ComentarioServiceException("El comentario no puede estar vacío");
        String textoLimpio = texto.trim();
        if (textoLimpio.length() > Comentario.LONGITUD_MAXIMA)
            throw new ComentarioServiceException("El comentario no puede tener más de "
                    + Comentario.LONGITUD_MAXIMA + " caracteres");
        return textoLimpio;
    }

    private Tarea getTareaOrThrow(Long idTarea) {
        return tareaRepository.findById(idTarea)
                .orElseThrow(() -> new ComentarioServiceException("No existe la tarea " + idTarea));
    }
}

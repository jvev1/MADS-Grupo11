package madstodolist.repository;

import madstodolist.model.Comentario;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface ComentarioRepository extends CrudRepository<Comentario, Long> {
    List<Comentario> findByTareaIdOrderByFechaAscIdAsc(Long tareaId);

    // Número de comentarios de una tarea
    long countByTareaId(Long tareaId);
}

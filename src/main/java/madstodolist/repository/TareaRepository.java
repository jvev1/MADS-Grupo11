package madstodolist.repository;

import madstodolist.model.Tarea;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface TareaRepository extends CrudRepository<Tarea, Long> {
    // Spring Data genera la consulta a partir del nombre del método:
    // tareas cuyo responsable tiene el id indicado
    List<Tarea> findByResponsableId(Long idUsuario);

    // 019: tareas que tienen la categoría indicada
    List<Tarea> findByCategoriaId(Long idCategoria);
}
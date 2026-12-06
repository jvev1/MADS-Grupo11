package madstodolist.repository;

import madstodolist.model.Categoria;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

// Acceso a la tabla categorias (historia 019)
public interface CategoriaRepository extends CrudRepository<Categoria, Long> {
    // Spring Data genera la consulta a partir del nombre del método:
    // categorías del usuario indicado, ordenadas por nombre
    List<Categoria> findByUsuarioIdOrderByNombreAsc(Long usuarioId);
}

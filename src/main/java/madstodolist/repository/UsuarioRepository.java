package madstodolist.repository;

import madstodolist.model.Usuario;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface UsuarioRepository extends CrudRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String s);
    boolean existsByAdminTrue();
    // 024: si el usuario tiene foto, sin cargar sus bytes
    boolean existsByIdAndFotoIsNotNull(Long id);
}

package madstodolist.controller.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// 019: se lanza cuando se pide una categoría que no existe. Spring responde con un error 404
@ResponseStatus(value = HttpStatus.NOT_FOUND, reason="Categoría no encontrada")
public class CategoriaNotFoundException extends RuntimeException {
}

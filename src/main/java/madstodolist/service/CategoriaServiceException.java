package madstodolist.service;

// Error de las reglas de las categorías (historia 019): nombre vacío, repetido, categoría inexistente...
public class CategoriaServiceException extends RuntimeException {

    public CategoriaServiceException(String message) {
        super(message);
    }
}

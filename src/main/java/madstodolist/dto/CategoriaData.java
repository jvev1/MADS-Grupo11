package madstodolist.dto;

import madstodolist.model.ColorCategoria;

import java.io.Serializable;
import java.util.Objects;

// Data Transfer Object de Categoria (historia 019): los datos que viajan a las vistas y formularios
public class CategoriaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String nombre;
    private ColorCategoria color;
    private Long usuarioId;   // id del propietario (ModelMapper lo rellena desde categoria.usuario.id)

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public ColorCategoria getColor() {
        return color;
    }

    public void setColor(ColorCategoria color) {
        this.color = color;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    // Dos CategoriaData son iguales si tienen el mismo id
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CategoriaData)) return false;
        return Objects.equals(id, ((CategoriaData) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

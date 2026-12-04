package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Objects;

// Categoría personalizada de un usuario, con nombre y color (historia 019).
// Cada categoría pertenece a un único usuario; sus tareas la referencian con categoria_id
@Entity
@Table(name = "categorias")
public class Categoria implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false)
    private String nombre;

    // Color de la paleta. Se guarda como texto (AZUL, VERDE...)
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ColorCategoria color;

    // Usuario propietario: solo él puede verla, editarla y usarla
    @NotNull
    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    // Constructor vacío necesario para JPA/Hibernate. No debe usarse desde la aplicación
    public Categoria() {}

    public Categoria(Usuario usuario, String nombre, ColorCategoria color) {
        this.usuario = usuario;
        this.nombre = nombre;
        this.color = color;
    }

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

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    // Dos categorías son iguales si tienen el mismo id; sin id, solo si son el mismo objeto
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Categoria categoria = (Categoria) o;
        return id != null && Objects.equals(id, categoria.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre);
    }
}

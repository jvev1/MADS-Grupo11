package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

// Cada comentario pertenece a una tarea y tiene un autor, una fecha y un texto
@Entity
@Table(name = "comentarios")
public class Comentario implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int LONGITUD_MAXIMA = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false, length = LONGITUD_MAXIMA)
    private String texto;

    // Fecha y hora en que se escribió
    @NotNull
    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(name = "fecha_edicion")
    private LocalDateTime fechaEdicion;

    // Tarea comentada (siempre una tarea de equipo)
    @NotNull
    @ManyToOne
    @JoinColumn(name = "tarea_id", nullable = false)
    private Tarea tarea;

    // Quien escribió el comentario
    @NotNull
    @ManyToOne
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    // Constructor vacío necesario para JPA/Hibernate. No debe usarse desde la aplicación
    public Comentario() {}

    // Al crear un comentario se añade a la lista de comentarios de la tarea
    // y se le pone la fecha y hora actuales
    public Comentario(Tarea tarea, Usuario autor, String texto) {
        this.autor = autor;
        this.texto = texto;
        this.fecha = LocalDateTime.now();
        setTarea(tarea);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public LocalDateTime getFechaEdicion() {
        return fechaEdicion;
    }

    public void setFechaEdicion(LocalDateTime fechaEdicion) {
        this.fechaEdicion = fechaEdicion;
    }

    public Tarea getTarea() {
        return tarea;
    }

    // Actualiza también la relación inversa (la lista de comentarios de la tarea)
    public void setTarea(Tarea tarea) {
        if (this.tarea == tarea || tarea == null) return;
        this.tarea = tarea;
        if (!tarea.getComentarios().contains(this))
            tarea.getComentarios().add(this);
    }

    public Usuario getAutor() {
        return autor;
    }

    public void setAutor(Usuario autor) {
        this.autor = autor;
    }

    // Dos comentarios son iguales si tienen el mismo id; sin id, solo si son el mismo objeto
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Comentario comentario = (Comentario) o;
        return id != null && Objects.equals(id, comentario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(texto);
    }
}

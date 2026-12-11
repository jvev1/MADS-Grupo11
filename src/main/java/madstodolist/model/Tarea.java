package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "tareas")
public class Tarea implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    private String titulo;

    @NotNull
    // Relación muchos-a-uno entre tareas y usuario
    @ManyToOne
    // Nombre de la columna en la BD que guarda físicamente
    // el ID del usuario con el que está asociado una tarea
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    // Equipo al que pertenece la tarea. Si es null, es una tarea personal
    @ManyToOne
    @JoinColumn(name = "equipo_id")
    private Equipo equipo;


    // Miembro del equipo que se encarga de la tarea. Si es null, está sin asignar
    @ManyToOne
    @JoinColumn(name = "responsable_id")
    private Usuario responsable;


    // Estado de la tarea. Se guarda como texto (PENDIENTE, EN_CURSO, HECHA)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoTarea estado = EstadoTarea.PENDIENTE;

    // 016: prioridad de la tarea. Se guarda como texto (ALTA, MEDIA, BAJA); por defecto MEDIA
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrioridadTarea prioridad = PrioridadTarea.MEDIA;

    // 022: fecha límite de la tarea (opcional). En la BD es una columna de tipo date; null = sin fecha límite
    private LocalDate fechaLimite;

    // 017: true si el usuario ha marcado la tarea con la estrella; por defecto false
    @Column(nullable = false)
    private boolean destacada = false;

    // 023: el responsable del equipo ha descartado el aviso de que esta tarea está vencida
    @Column(nullable = false)
    private boolean avisoDescartado = false;

    // 019: categoría personalizada de la tarea. Si es null, la tarea no tiene categoría
    @ManyToOne
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    // 029: número de pomodoros terminados trabajando en la tarea; por defecto 0
    @Column(nullable = false)
    private int pomodoros = 0;

    // 026: comentarios de la tarea (solo las de equipo tienen), del más antiguo al más reciente.
    @OneToMany(mappedBy = "tarea", cascade = CascadeType.REMOVE, orphanRemoval = true)
    @OrderBy("fecha ASC, id ASC")
    private List<Comentario> comentarios = new ArrayList<>();


    // Constructor vacío necesario para JPA/Hibernate.
    // No debe usarse desde la aplicación.
    public Tarea() {}

    // Al crear una tarea la asociamos automáticamente a un usuario
    public Tarea(Usuario usuario, String titulo) {
        this.titulo = titulo;
        setUsuario(usuario); // Esto añadirá la tarea a la lista de tareas del usuario
    }

    // Getters y setters básicos

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    // Getters y setters de la relación muchos-a-uno con Usuario

    public Usuario getUsuario() {
        return usuario;
    }

    // Método para establecer la relación con el usuario

    public void setUsuario(Usuario usuario) {
        // Comprueba si el usuario ya está establecido
        if(this.usuario != usuario) {
            this.usuario = usuario;
            // Añade la tarea a la lista de tareas del usuario
            usuario.addTarea(this);
        } 
    }

    // Getters y setters de la relación muchos-a-uno con Equipo

    public Equipo getEquipo() {
        return equipo;
    }

    public void setEquipo(Equipo equipo) {
        if (this.equipo != equipo) {
            this.equipo = equipo;
            // Añade la tarea a la lista de tareas del equipo
            if (equipo != null) equipo.addTarea(this);
        }
    }


    public Usuario getResponsable() {
        return responsable;
    }

    public void setResponsable(Usuario responsable) {
        this.responsable = responsable;
    }


    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }

    public PrioridadTarea getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(PrioridadTarea prioridad) {
        this.prioridad = prioridad;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public boolean isDestacada() {
        return destacada;
    }

    public void setDestacada(boolean destacada) {
        this.destacada = destacada;
    }


    public boolean isAvisoDescartado() {
        return avisoDescartado;
    }

    public void setAvisoDescartado(boolean avisoDescartado) {
        this.avisoDescartado = avisoDescartado;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public int getPomodoros() {
        return pomodoros;
    }

    public void setPomodoros(int pomodoros) {
        this.pomodoros = pomodoros;
    }

    // 029: se llama cada vez que el usuario termina un pomodoro en esta tarea
    public void sumarPomodoro() {
        this.pomodoros++;
    }

    public List<Comentario> getComentarios() {
        return comentarios;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tarea tarea = (Tarea) o;
        if (id != null && tarea.id != null)
            // Si tenemos los ID, comparamos por ID
            return Objects.equals(id, tarea.id);
        // si no comparamos por campos obligatorios
        return titulo.equals(tarea.titulo) &&
                usuario.equals(tarea.usuario);
    }

    @Override
    public int hashCode() {
        return Objects.hash(titulo, usuario);
    }
}

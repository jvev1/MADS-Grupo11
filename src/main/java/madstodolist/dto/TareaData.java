package madstodolist.dto;
import madstodolist.model.ColorCategoria;
import madstodolist.model.EstadoTarea;
import madstodolist.model.PlazoTarea;
import madstodolist.model.PrioridadTarea;
import org.springframework.format.annotation.DateTimeFormat;


import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

// Data Transfer Object para la clase Tarea
public class TareaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String titulo;
    private Long usuarioId;  // Esta es la ID del usuario asociado
    private String usuarioNombre;  // Nombre de quien creó la tarea
    private Long equipoId;         // null si es una tarea personal
    private String equipoNombre;

    private Long responsableId;    // null si está sin asignar
    private String responsableNombre;
    private EstadoTarea estado;     // PENDIENTE, EN_CURSO o HECHA
    private PrioridadTarea prioridad; // 016: ALTA, MEDIA o BAJA

    // 022: fecha límite opcional. El formato ISO (yyyy-MM-dd) es el que envía <input type="date">
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaLimite;
    private boolean destacada;        // 017: true si tiene la estrella marcada
    // 019: datos de la categoría (todos null si la tarea no tiene). ModelMapper los rellena
    // desde tarea.categoria.id, tarea.categoria.nombre y tarea.categoria.color
    private Long categoriaId;
    private String categoriaNombre;
    private ColorCategoria categoriaColor;
    private int pomodoros;            // 029: pomodoros terminados en la tarea
    // Getters y setters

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

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }


    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public Long getEquipoId() {
        return equipoId;
    }

    public void setEquipoId(Long equipoId) {
        this.equipoId = equipoId;
    }

    public String getEquipoNombre() {
        return equipoNombre;
    }

    public void setEquipoNombre(String equipoNombre) {
        this.equipoNombre = equipoNombre;
    }

    public Long getResponsableId() {
        return responsableId;
    }

    public void setResponsableId(Long responsableId) {
        this.responsableId = responsableId;
    }

    public String getResponsableNombre() {
        return responsableNombre;
    }

    public void setResponsableNombre(String responsableNombre) {
        this.responsableNombre = responsableNombre;
    }
    // Sobreescribimos equals y hashCode para que dos tareas sean iguales
    // si tienen el mismo ID (ignoramos el resto de atributos)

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

    // 022: situación de la tarea respecto a su fecha límite (se calcula con la fecha de hoy)
    public PlazoTarea getPlazo() {
        return PlazoTarea.de(fechaLimite, estado, LocalDate.now());
    }

    public boolean isDestacada() {
        return destacada;
    }

    public void setDestacada(boolean destacada) {
        this.destacada = destacada;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public String getCategoriaNombre() {
        return categoriaNombre;
    }

    public void setCategoriaNombre(String categoriaNombre) {
        this.categoriaNombre = categoriaNombre;
    }

    public ColorCategoria getCategoriaColor() {
        return categoriaColor;
    }

    public void setCategoriaColor(ColorCategoria categoriaColor) {
        this.categoriaColor = categoriaColor;
    }

    public int getPomodoros() {
        return pomodoros;
    }

    public void setPomodoros(int pomodoros) {
        this.pomodoros = pomodoros;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TareaData)) return false;
        TareaData tareaData = (TareaData) o;
        return Objects.equals(id, tareaData.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

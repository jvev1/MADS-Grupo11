package madstodolist.model;

// Estados por los que pasa una tarea de equipo
public enum EstadoTarea {
    PENDIENTE("Pendiente"),
    EN_CURSO("En curso"),
    HECHA("Hecha");

    // Texto que se muestra en las vistas
    private final String nombre;

    EstadoTarea(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
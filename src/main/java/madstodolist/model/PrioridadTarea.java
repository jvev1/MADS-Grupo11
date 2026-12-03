package madstodolist.model;

// Prioridad de una tarea (historia 016). Se guarda en la BD como texto: ALTA, MEDIA o BAJA
public enum PrioridadTarea {
    ALTA("Alta", "badge-soft-danger"),     // rojo
    MEDIA("Media", "badge-soft-warning"),  // amarillo
    BAJA("Baja", "badge-soft-success");    // verde

    // Texto que se muestra en las vistas
    private final String nombre;
    // Clase CSS (ya definida en app.css) que da el color a la etiqueta
    private final String claseCss;

    PrioridadTarea(String nombre, String claseCss) {
        this.nombre = nombre;
        this.claseCss = claseCss;
    }

    public String getNombre() {
        return nombre;
    }

    public String getClaseCss() {
        return claseCss;
    }
}

package madstodolist.model;

import java.time.LocalDate;

// Situación de una tarea respecto a su fecha límite (historia 022).
// No se guarda en la BD: se calcula cada vez a partir de la fecha límite y el estado
public enum PlazoTarea {
    SIN_FECHA("Sin fecha límite", "badge-soft-muted"),
    COMPLETADA("Completada", "badge-soft-success"),  // verde: hecha, aunque la fecha ya haya pasado
    VENCIDA("Vencida", "badge-soft-danger"),         // rojo: la fecha ya pasó y no está hecha
    HOY("Vence hoy", "badge-soft-warning"),          // amarillo: vence hoy
    EN_PLAZO("En plazo", "badge-soft-accent");       // azul: vence otro día

    // Texto que se muestra en las vistas
    private final String nombre;
    // Clase CSS (ya definida en app.css) que da el color a la etiqueta
    private final String claseCss;

    PlazoTarea(String nombre, String claseCss) {
        this.nombre = nombre;
        this.claseCss = claseCss;
    }

    public String getNombre() {
        return nombre;
    }

    public String getClaseCss() {
        return claseCss;
    }

    // Calcula el plazo de una tarea. "hoy" se pasa como parámetro para poder probarlo con fechas fijas
    public static PlazoTarea de(LocalDate fechaLimite, EstadoTarea estado, LocalDate hoy) {
        if (fechaLimite == null) return SIN_FECHA;
        if (estado == EstadoTarea.HECHA) return COMPLETADA;
        if (fechaLimite.isBefore(hoy)) return VENCIDA;
        if (fechaLimite.isEqual(hoy)) return HOY;
        return EN_PLAZO;
    }
}
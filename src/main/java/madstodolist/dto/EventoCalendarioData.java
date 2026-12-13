package madstodolist.dto;

// Una tarea tal y como la necesita el calendario (historia 022).
// Es el JSON que recibe calendario.js, así que solo lleva datos simples
public class EventoCalendarioData {

    private Long id;
    private String titulo;
    private String fecha;          // yyyy-MM-dd
    private String prioridad;      // Alta, Media o Baja
    private String plazo;          // VENCIDA, HOY, EN_PLAZO o COMPLETADA (se usa para el color)
    private String plazoNombre;    // texto para mostrar: "Vencida", "Vence hoy"...
    private String equipo;         // nombre del equipo; null si la tarea es personal
    private String url;            // enlace a la tarea (editar) o a la página del equipo

    public static EventoCalendarioData de(TareaData tarea) {
        EventoCalendarioData evento = new EventoCalendarioData();
        evento.id = tarea.getId();
        evento.titulo = tarea.getTitulo();
        evento.fecha = tarea.getFechaLimite().toString();
        evento.prioridad = tarea.getPrioridad().getNombre();
        evento.plazo = tarea.getPlazo().name();
        evento.plazoNombre = tarea.getPlazo().getNombre();
        evento.equipo = tarea.getEquipoNombre();
        evento.url = tarea.getEquipoId() == null
                ? "/tareas/" + tarea.getId() + "/editar"
                : "/equipos/" + tarea.getEquipoId();
        return evento;
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getFecha() {
        return fecha;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public String getPlazo() {
        return plazo;
    }

    public String getPlazoNombre() {
        return plazoNombre;
    }

    public String getEquipo() {
        return equipo;
    }

    public String getUrl() {
        return url;
    }
}
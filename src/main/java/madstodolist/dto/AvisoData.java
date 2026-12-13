package madstodolist.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Aviso de incumplimiento (historia 023): un miembro de un equipo tiene tareas vencidas
// y el responsable del equipo tiene que decidir si lo expulsa o descarta el aviso.
// Hay un aviso por cada pareja (equipo, miembro), con todas sus tareas vencidas
public class AvisoData {

    // Una tarea vencida del aviso
    public static class TareaVencida {
        private final Long id;
        private final String titulo;
        private final LocalDate fechaLimite;
        private final long diasRetraso;

        public TareaVencida(Long id, String titulo, LocalDate fechaLimite, long diasRetraso) {
            this.id = id;
            this.titulo = titulo;
            this.fechaLimite = fechaLimite;
            this.diasRetraso = diasRetraso;
        }

        public Long getId() {
            return id;
        }

        public String getTitulo() {
            return titulo;
        }

        public LocalDate getFechaLimite() {
            return fechaLimite;
        }

        public long getDiasRetraso() {
            return diasRetraso;
        }
    }

    private Long equipoId;
    private String equipoNombre;
    private Long miembroId;
    private String miembroNombre;      // si no ha puesto nombre, el correo
    private List<TareaVencida> tareas = new ArrayList<>();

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

    public Long getMiembroId() {
        return miembroId;
    }

    public void setMiembroId(Long miembroId) {
        this.miembroId = miembroId;
    }

    public String getMiembroNombre() {
        return miembroNombre;
    }

    public void setMiembroNombre(String miembroNombre) {
        this.miembroNombre = miembroNombre;
    }

    public List<TareaVencida> getTareas() {
        return tareas;
    }

    public void setTareas(List<TareaVencida> tareas) {
        this.tareas = tareas;
    }

    // Días de retraso de la tarea más atrasada
    public long getMaxDiasRetraso() {
        return tareas.stream().mapToLong(TareaVencida::getDiasRetraso).max().orElse(0);
    }
}
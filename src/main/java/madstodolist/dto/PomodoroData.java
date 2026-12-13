package madstodolist.dto;

import madstodolist.model.ConfiguracionPomodoro;

import java.io.Serializable;
import java.util.Objects;

// 029 Pomodoro en las tareas: datos del formulario "Configurar pomodoro".
// Son Integer (y no int) para poder detectar un campo que se ha dejado vacío.
public class PomodoroData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer trabajo;        // minutos de concentración
    private Integer descanso;       // minutos del descanso corto
    private Integer descansoLargo;  // minutos del descanso largo
    private Integer ciclos;         // pomodoros antes del descanso largo

    public PomodoroData() {}

    public PomodoroData(Integer trabajo, Integer descanso, Integer descansoLargo, Integer ciclos) {
        this.trabajo = trabajo;
        this.descanso = descanso;
        this.descansoLargo = descansoLargo;
        this.ciclos = ciclos;
    }

    // Copia los datos de la configuración guardada en el usuario
    public static PomodoroData desde(ConfiguracionPomodoro config) {
        return new PomodoroData(config.getTrabajo(), config.getDescanso(),
                config.getDescansoLargo(), config.getCiclos());
    }

    public Integer getTrabajo() {
        return trabajo;
    }

    public void setTrabajo(Integer trabajo) {
        this.trabajo = trabajo;
    }

    public Integer getDescanso() {
        return descanso;
    }

    public void setDescanso(Integer descanso) {
        this.descanso = descanso;
    }

    public Integer getDescansoLargo() {
        return descansoLargo;
    }

    public void setDescansoLargo(Integer descansoLargo) {
        this.descansoLargo = descansoLargo;
    }

    public Integer getCiclos() {
        return ciclos;
    }

    public void setCiclos(Integer ciclos) {
        this.ciclos = ciclos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PomodoroData)) return false;
        PomodoroData that = (PomodoroData) o;
        return Objects.equals(trabajo, that.trabajo) && Objects.equals(descanso, that.descanso)
                && Objects.equals(descansoLargo, that.descansoLargo) && Objects.equals(ciclos, that.ciclos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(trabajo, descanso, descansoLargo, ciclos);
    }
}

package madstodolist.model;

import javax.persistence.Column;
import javax.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

// 029 Pomodoro en las tareas: duraciones del pomodoro que elige cada usuario.
// Es @Embeddable: sus campos se guardan como columnas de la tabla usuarios (no es una tabla aparte).
@Embeddable
public class ConfiguracionPomodoro implements Serializable {

    private static final long serialVersionUID = 1L;

    // Valores de la técnica pomodoro clásica
    public static final int TRABAJO_POR_DEFECTO = 25;
    public static final int DESCANSO_POR_DEFECTO = 5;
    public static final int DESCANSO_LARGO_POR_DEFECTO = 15;
    public static final int CICLOS_POR_DEFECTO = 4;

    // Minutos de concentración
    @Column(name = "pomodoro_trabajo", nullable = false)
    private int trabajo = TRABAJO_POR_DEFECTO;

    // Minutos del descanso corto
    @Column(name = "pomodoro_descanso", nullable = false)
    private int descanso = DESCANSO_POR_DEFECTO;

    // Minutos del descanso largo
    @Column(name = "pomodoro_descanso_largo", nullable = false)
    private int descansoLargo = DESCANSO_LARGO_POR_DEFECTO;

    // Pomodoros seguidos antes del descanso largo
    @Column(name = "pomodoro_ciclos", nullable = false)
    private int ciclos = CICLOS_POR_DEFECTO;

    // Constructor con los valores por defecto (también lo usa JPA)
    public ConfiguracionPomodoro() {}

    public ConfiguracionPomodoro(int trabajo, int descanso, int descansoLargo, int ciclos) {
        this.trabajo = trabajo;
        this.descanso = descanso;
        this.descansoLargo = descansoLargo;
        this.ciclos = ciclos;
    }

    public int getTrabajo() {
        return trabajo;
    }

    public void setTrabajo(int trabajo) {
        this.trabajo = trabajo;
    }

    public int getDescanso() {
        return descanso;
    }

    public void setDescanso(int descanso) {
        this.descanso = descanso;
    }

    public int getDescansoLargo() {
        return descansoLargo;
    }

    public void setDescansoLargo(int descansoLargo) {
        this.descansoLargo = descansoLargo;
    }

    public int getCiclos() {
        return ciclos;
    }

    public void setCiclos(int ciclos) {
        this.ciclos = ciclos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ConfiguracionPomodoro that = (ConfiguracionPomodoro) o;
        return trabajo == that.trabajo && descanso == that.descanso
                && descansoLargo == that.descansoLargo && ciclos == that.ciclos;
    }

    @Override
    public int hashCode() {
        return Objects.hash(trabajo, descanso, descansoLargo, ciclos);
    }
}

package madstodolist.dto;

// Progreso de las tareas de un equipo (o, desde la historia 020, de un usuario): cuántas están hechas sobre el total
public class ProgresoData {

    private final int hechas;
    private final int total;

    public ProgresoData(int hechas, int total) {
        this.hechas = hechas;
        this.total = total;
    }

    public int getHechas() {
        return hechas;
    }

    public int getTotal() {
        return total;
    }

    // Porcentaje entero (redondeado hacia abajo). 0 si no hay tareas
    public int getPorcentaje() {
        return total == 0 ? 0 : hechas * 100 / total;
    }
}
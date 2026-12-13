package madstodolist.dto;

import java.util.List;

// Historia 028: datos de la página "Mi resumen": cifras y datos de los gráficos
public class ResumenData {

    private final int total;
    private final int hechas;
    private final int destacadas;
    private final List<ConteoData> porCategoria;  // una entrada por categoría, "Sin categoría" al final
    private final List<ConteoData> porPrioridad;  // siempre Alta, Media y Baja

    public ResumenData(int total, int hechas, int destacadas,
                       List<ConteoData> porCategoria, List<ConteoData> porPrioridad) {
        this.total = total;
        this.hechas = hechas;
        this.destacadas = destacadas;
        this.porCategoria = porCategoria;
        this.porPrioridad = porPrioridad;
    }

    public int getTotal() {
        return total;
    }

    public int getHechas() {
        return hechas;
    }

    public int getPendientes() {
        return total - hechas;
    }

    public int getDestacadas() {
        return destacadas;
    }

    // Porcentaje entero de tareas hechas (0 si no hay tareas), igual que la barra de la 020
    public int getPorcentaje() {
        return total == 0 ? 0 : hechas * 100 / total;
    }

    public List<ConteoData> getPorCategoria() {
        return porCategoria;
    }

    public List<ConteoData> getPorPrioridad() {
        return porPrioridad;
    }
}

package madstodolist.dto;

// Historia 028: una porción o barra de un gráfico del resumen: texto, color y cuántas tareas
public class ConteoData {

    private final String etiqueta;  // por ejemplo "Trabajo" o "Alta"
    private final String color;     // color en hexadecimal, por ejemplo "#2563eb"
    private final int cantidad;     // número de tareas

    public ConteoData(String etiqueta, String color, int cantidad) {
        this.etiqueta = etiqueta;
        this.color = color;
        this.cantidad = cantidad;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getColor() {
        return color;
    }

    public int getCantidad() {
        return cantidad;
    }
}

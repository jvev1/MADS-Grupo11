package madstodolist.model;

// Paleta de colores de las categorías (historia 019).
// Se guarda en la BD como texto (AZUL, VERDE...). Al ser un enum, solo se pueden usar estos colores.
public enum ColorCategoria {
    AZUL("Azul", "#2563eb"),
    VERDE("Verde", "#16a34a"),
    ROJO("Rojo", "#dc2626"),
    NARANJA("Naranja", "#ea580c"),
    MORADO("Morado", "#7c3aed"),
    ROSA("Rosa", "#db2777"),
    GRIS("Gris", "#64748b");

    // Texto que se muestra en las vistas
    private final String nombre;
    // Código hexadecimal del color, para pintar la etiqueta
    private final String hex;

    ColorCategoria(String nombre, String hex) {
        this.nombre = nombre;
        this.hex = hex;
    }

    public String getNombre() {
        return nombre;
    }

    public String getHex() {
        return hex;
    }
}

package madstodolist.dto;

// Foto de perfil de un usuario (historia 024): los bytes de la imagen y su tipo (image/png, image/jpeg...)
public class FotoData {

    private final byte[] datos;
    private final String tipo;

    public FotoData(byte[] datos, String tipo) {
        this.datos = datos;
        this.tipo = tipo;
    }

    public byte[] getDatos() {
        return datos;
    }

    public String getTipo() {
        return tipo;
    }
}
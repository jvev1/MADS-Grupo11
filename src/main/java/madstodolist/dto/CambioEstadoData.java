package madstodolist.dto;

import madstodolist.model.EstadoTarea;

// Cuerpo JSON de la petición del tablero: { "estado": "HECHA" }
public class CambioEstadoData {

    private EstadoTarea estado;

    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }
}
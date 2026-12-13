package madstodolist.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

// Tests unitarios del plazo de una tarea (historia 022). No necesitan Spring ni BD
public class PlazoTareaTest {

    private final LocalDate hoy = LocalDate.of(2026, 12, 10);

    @Test
    public void sinFechaLimite() {
        assertThat(PlazoTarea.de(null, EstadoTarea.PENDIENTE, hoy)).isEqualTo(PlazoTarea.SIN_FECHA);
    }

    @Test
    public void fechaPasadaEstaVencida() {
        assertThat(PlazoTarea.de(hoy.minusDays(1), EstadoTarea.PENDIENTE, hoy)).isEqualTo(PlazoTarea.VENCIDA);
        assertThat(PlazoTarea.de(hoy.minusDays(1), EstadoTarea.EN_CURSO, hoy)).isEqualTo(PlazoTarea.VENCIDA);
    }

    @Test
    public void fechaDeHoyVenceHoy() {
        assertThat(PlazoTarea.de(hoy, EstadoTarea.PENDIENTE, hoy)).isEqualTo(PlazoTarea.HOY);
    }

    @Test
    public void fechaFuturaEstaEnPlazo() {
        assertThat(PlazoTarea.de(hoy.plusDays(1), EstadoTarea.PENDIENTE, hoy)).isEqualTo(PlazoTarea.EN_PLAZO);
    }

    @Test
    public void tareaHechaEstaCompletadaAunqueLaFechaHayaPasado() {
        assertThat(PlazoTarea.de(hoy.minusDays(5), EstadoTarea.HECHA, hoy)).isEqualTo(PlazoTarea.COMPLETADA);
        assertThat(PlazoTarea.de(hoy.plusDays(5), EstadoTarea.HECHA, hoy)).isEqualTo(PlazoTarea.COMPLETADA);
    }
}
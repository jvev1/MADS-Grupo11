package madstodolist.service;

import madstodolist.dto.PomodoroData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de servicio de la historia 029 Pomodoro en las tareas (issue #52)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class PomodoroServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    PomodoroService pomodoroService;

    // Registra un usuario de prueba y devuelve su id
    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("pomodoro@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void unUsuarioNuevoTieneElPomodoroClasico() {
        Long usuarioId = addUsuarioBD();

        // WHEN pedimos su configuración, THEN es 25 / 5 / 15 con descanso largo cada 4
        assertThat(pomodoroService.configuracion(usuarioId)).isEqualTo(new PomodoroData(25, 5, 15, 4));
    }

    @Test
    public void guardarConfiguracionValida() {
        Long usuarioId = addUsuarioBD();

        // WHEN guarda una configuración dentro de los rangos
        pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(50, 10, 30, 3));

        // THEN queda guardada
        assertThat(pomodoroService.configuracion(usuarioId)).isEqualTo(new PomodoroData(50, 10, 30, 3));
    }

    @Test
    public void losLimitesDeLosRangosSonValidos() {
        Long usuarioId = addUsuarioBD();

        // WHEN guarda los valores mínimos y después los máximos, THEN no hay error
        pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(1, 1, 1, 2));
        pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(90, 30, 60, 8));
        assertThat(pomodoroService.configuracion(usuarioId)).isEqualTo(new PomodoroData(90, 30, 60, 8));
    }

    @Test
    public void unaDuracionFueraDeRangoNoSeGuarda() {
        Long usuarioId = addUsuarioBD();

        // WHEN intenta guardar 0 o 91 minutos de concentración, THEN error con un mensaje claro
        assertThatThrownBy(() -> pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(0, 5, 15, 4)))
                .isInstanceOf(PomodoroServiceException.class)
                .hasMessage("La concentración tiene que estar entre 1 y 90 minutos");
        assertThatThrownBy(() -> pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(91, 5, 15, 4)))
                .isInstanceOf(PomodoroServiceException.class);
        assertThatThrownBy(() -> pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(25, 31, 15, 4)))
                .hasMessage("El descanso tiene que estar entre 1 y 30 minutos");
        assertThatThrownBy(() -> pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(25, 5, 61, 4)))
                .hasMessage("El descanso largo tiene que estar entre 1 y 60 minutos");
        assertThatThrownBy(() -> pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(25, 5, 15, 1)))
                .hasMessage("El número de pomodoros antes del descanso largo tiene que estar entre 2 y 8");

        // THEN la configuración no ha cambiado
        assertThat(pomodoroService.configuracion(usuarioId)).isEqualTo(new PomodoroData(25, 5, 15, 4));
    }

    @Test
    public void unCampoVacioNoSeGuarda() {
        Long usuarioId = addUsuarioBD();

        // WHEN deja vacío el descanso, THEN error
        assertThatThrownBy(() -> pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(25, null, 15, 4)))
                .isInstanceOf(PomodoroServiceException.class);
    }

    @Test
    public void configuracionDeUnUsuarioQueNoExisteDaError() {
        assertThatThrownBy(() -> pomodoroService.configuracion(999L))
                .isInstanceOf(PomodoroServiceException.class);
    }

    @Test
    public void registrarPomodoroSumaUnoALaTarea() {
        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Estudiar MADS");

        // WHEN termina dos pomodoros en la tarea
        assertThat(pomodoroService.registrarPomodoro(tarea.getId())).isEqualTo(1);
        assertThat(pomodoroService.registrarPomodoro(tarea.getId())).isEqualTo(2);

        // THEN la tarea (y su DTO) llevan 2 pomodoros
        assertThat(tareaService.findById(tarea.getId()).getPomodoros()).isEqualTo(2);
    }

    @Test
    public void registrarPomodoroDeUnaTareaQueNoExisteDaError() {
        assertThatThrownBy(() -> pomodoroService.registrarPomodoro(999L))
                .isInstanceOf(PomodoroServiceException.class)
                .hasMessage("No existe la tarea 999");
    }
}

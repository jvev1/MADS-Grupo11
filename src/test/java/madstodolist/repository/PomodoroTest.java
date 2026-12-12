package madstodolist.repository;

import madstodolist.model.ConfiguracionPomodoro;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

// Tests de repositorio de la historia 029 Pomodoro en las tareas (issue #52).
// Comprueban que la configuración del pomodoro y el contador de pomodoros se guardan en la BD.
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class PomodoroTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TareaRepository tareaRepository;

    @Test
    public void unUsuarioNuevoTieneLaConfiguracionPorDefecto() {
        // GIVEN, WHEN un usuario recién creado
        Usuario usuario = new Usuario("pomodoro@ua");

        // THEN tiene el pomodoro clásico: 25 / 5 / 15 y descanso largo cada 4
        ConfiguracionPomodoro config = usuario.getConfiguracionPomodoro();
        assertThat(config.getTrabajo()).isEqualTo(25);
        assertThat(config.getDescanso()).isEqualTo(5);
        assertThat(config.getDescansoLargo()).isEqualTo(15);
        assertThat(config.getCiclos()).isEqualTo(4);
    }

    @Test
    @Transactional
    public void laConfiguracionDelPomodoroSeGuardaEnLaBD() {
        // GIVEN un usuario con una configuración propia
        Usuario usuario = new Usuario("pomodoro@ua");
        usuario.setConfiguracionPomodoro(new ConfiguracionPomodoro(50, 10, 30, 3));

        // WHEN lo guardamos y lo volvemos a leer
        usuarioRepository.save(usuario);
        Usuario usuarioBD = usuarioRepository.findById(usuario.getId()).orElse(null);

        // THEN conserva la configuración
        assertThat(usuarioBD.getConfiguracionPomodoro()).isEqualTo(new ConfiguracionPomodoro(50, 10, 30, 3));
    }

    @Test
    public void unaTareaNuevaNoTienePomodoros() {
        // GIVEN, WHEN una tarea recién creada
        Tarea tarea = new Tarea(new Usuario("pomodoro@ua"), "Estudiar");

        // THEN su contador de pomodoros está a 0
        assertThat(tarea.getPomodoros()).isZero();
    }

    @Test
    @Transactional
    public void losPomodorosDeUnaTareaSeGuardanEnLaBD() {
        // GIVEN una tarea guardada en la BD
        Usuario usuario = new Usuario("pomodoro@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Estudiar");
        tareaRepository.save(tarea);

        // WHEN suma dos pomodoros
        tarea.sumarPomodoro();
        tarea.sumarPomodoro();
        tareaRepository.save(tarea);

        // THEN la BD guarda el contador
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getPomodoros()).isEqualTo(2);
    }
}

package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.PomodoroData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.PomodoroService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 029 Pomodoro en las tareas (issue #52): botón, contador y panel en Mis tareas
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class PomodoroTareasWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private PomodoroService pomodoroService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void cadaTareaTieneSuBotonDePomodoro() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Estudiar MADS");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("btn-pomodoro"),
                        containsString("data-tarea-id=\"" + tarea.getId() + "\""),
                        containsString("data-titulo=\"Estudiar MADS\""))));
    }

    @Test
    public void elPanelLlevaLaConfiguracionDelUsuario() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        pomodoroService.guardarConfiguracion(usuarioId, new PomodoroData(50, 10, 30, 3));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // THEN el panel lleva los minutos para el temporizador y los enseña en el texto
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("id=\"pomodoro-panel\""),
                        containsString("data-trabajo=\"50\""),
                        containsString("data-descanso=\"10\""),
                        containsString("data-descanso-largo=\"30\""),
                        containsString("data-ciclos=\"3\""),
                        containsString("50 min de concentración"))));
    }

    @Test
    public void laTareaMuestraSusPomodorosTerminados() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Estudiar MADS");
        pomodoroService.registrarPomodoro(tarea.getId());
        pomodoroService.registrarPomodoro(tarea.getId());
        pomodoroService.registrarPomodoro(tarea.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("class=\"contador-pomodoros-num\">3</span>")));
    }

    @Test
    public void unaTareaHechaNoTieneBotonDePomodoro() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea terminada");
        tareaService.cambiarHecha(tarea.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(not(containsString("data-titulo=\"Tarea terminada\""))));
    }
}

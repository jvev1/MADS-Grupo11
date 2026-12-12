package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 029 Pomodoro en las tareas (issue #52):
// API POST /tareas/{id}/pomodoro, que el temporizador llama al terminar un pomodoro
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class PomodoroApiWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void registrarUnPomodoroDevuelveElTotalEnJSON() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Estudiar MADS");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN termina dos pomodoros, THEN cada respuesta trae el total acumulado
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/pomodoro"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.pomodoros").value(1));
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/pomodoro"))
                .andExpect(jsonPath("$.pomodoros").value(2));

        // AND queda guardado en la tarea
        assertThat(tareaService.findById(tarea.getId()).getPomodoros()).isEqualTo(2);
    }

    @Test
    public void noSePuedeRegistrarEnUnaTareaDeOtroUsuario() throws Exception {
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        TareaData tareaDeAna = tareaService.nuevaTareaUsuario(anaId, "Tarea de Ana");

        // GIVEN Pepe ha iniciado sesión
        when(managerUserSession.usuarioLogeado()).thenReturn(pepeId);

        // WHEN intenta sumar un pomodoro a la tarea de Ana, THEN 401 y no cambia
        this.mockMvc.perform(post("/tareas/" + tareaDeAna.getId() + "/pomodoro"))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.findById(tareaDeAna.getId()).getPomodoros()).isZero();
    }

    @Test
    public void unaTareaQueNoExisteDevuelve404() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/99999/pomodoro"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void sinSesionDevuelve401() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Estudiar MADS");
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/pomodoro"))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.findById(tarea.getId()).getPomodoros()).isZero();
    }
}

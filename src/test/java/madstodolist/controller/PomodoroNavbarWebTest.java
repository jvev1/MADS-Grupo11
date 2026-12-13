package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 029 Pomodoro en las tareas (issue #52): mini temporizador en la barra de navegación
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class PomodoroNavbarWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @MockBean
    private ManagerUserSession managerUserSession;

    @Test
    public void conSesionLaBarraTieneElMiniTemporizadorYElScript() throws Exception {
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", 7L)
                        .sessionAttr("nombreUsuarioLogeado", "Juan"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"pomodoro-mini\""),
                        containsString("data-usuario-id=\"7\""),
                        containsString("id=\"pomodoro-mini-tiempo\""),
                        containsString("/js/pomodoro.js"),
                        containsString("/css/pomodoro.css"))));
    }

    @Test
    public void sinSesionNoHayMiniTemporizadorNiScript() throws Exception {
        this.mockMvc.perform(get("/about"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        not(containsString("id=\"pomodoro-mini\"")),
                        not(containsString("/js/pomodoro.js")))));
    }

    @Test
    public void misTareasCargaElScriptDelPomodoroUnaSolaVez() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("mini@ua");
        usuario.setPassword("123");
        Long usuarioId = usuarioService.registrar(usuario).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas")
                        .sessionAttr("idUsuarioLogeado", usuarioId)
                        .sessionAttr("nombreUsuarioLogeado", "Juan"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Si se cargara dos veces, cada pomodoro terminado se registraría dos veces
        assertEquals(1, html.split("/js/pomodoro.js", -1).length - 1, "pomodoro.js tiene que cargarse una sola vez");
        assertTrue(html.contains("id=\"pomodoro-panel\""));
        assertTrue(html.contains("id=\"pomodoro-mini\""));
    }
}

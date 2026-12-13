package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.PomodoroData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.PomodoroService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 029 Pomodoro en las tareas (issue #52): pantalla "Configurar pomodoro"
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class PomodoroWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private PomodoroService pomodoroService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void laPantallaMuestraLaConfiguracionActual() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN abre la configuración, THEN ve el formulario con el pomodoro clásico
        this.mockMvc.perform(get("/pomodoro"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Configurar pomodoro"),
                        containsString("action=\"/pomodoro\""),
                        containsString("value=\"25\""),
                        containsString("value=\"15\""))));
    }

    @Test
    public void guardarUnaConfiguracionValidaVuelveAMisTareas() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN envía una configuración válida
        this.mockMvc.perform(post("/pomodoro")
                        .param("trabajo", "50").param("descanso", "10")
                        .param("descansoLargo", "30").param("ciclos", "3"))
                // THEN vuelve a Mis tareas con un mensaje
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(flash().attribute("mensaje", "Configuración del pomodoro guardada"));

        // AND queda guardada
        assertThat(pomodoroService.configuracion(usuarioId)).isEqualTo(new PomodoroData(50, 10, 30, 3));
    }

    @Test
    public void unValorFueraDeRangoMuestraElErrorYNoGuarda() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN pone 0 minutos de concentración
        this.mockMvc.perform(post("/pomodoro")
                        .param("trabajo", "0").param("descanso", "5")
                        .param("descansoLargo", "15").param("ciclos", "4"))
                // THEN se queda en el formulario con el error
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La concentración tiene que estar entre 1 y 90 minutos")));

        // AND la configuración no ha cambiado
        assertThat(pomodoroService.configuracion(usuarioId)).isEqualTo(new PomodoroData(25, 5, 15, 4));
    }

    @Test
    public void unCampoVacioMuestraElError() throws Exception {
        Long usuarioId = addUsuario("pomodoro@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/pomodoro")
                        .param("trabajo", "25").param("descanso", "")
                        .param("descansoLargo", "15").param("ciclos", "4"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El descanso tiene que estar entre 1 y 30 minutos")));
    }

    @Test
    public void sinSesionNoSePuedeConfigurar() throws Exception {
        // GIVEN nadie ha iniciado sesión
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        // WHEN, THEN 401
        this.mockMvc.perform(get("/pomodoro")).andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/pomodoro").param("trabajo", "50")).andExpect(status().isUnauthorized());
    }
}

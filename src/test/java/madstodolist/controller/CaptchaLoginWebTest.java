package madstodolist.controller;

import static org.assertj.core.api.Assertions.assertThat;
import madstodolist.dto.UsuarioData;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class CaptchaLoginWebTest {

    @Autowired
    private MockMvc mockMvc;

    // Moqueamos el servicio de usuarios, igual que en UsuarioWebTest
    @MockBean
    private UsuarioService usuarioService;

    private void moquearLoginCorrecto() {
        UsuarioData anaGarcia = new UsuarioData();
        anaGarcia.setNombre("Ana García");
        anaGarcia.setId(1L);

        when(usuarioService.login("ana.garcia@gmail.com", "12345678"))
                .thenReturn(UsuarioService.LoginStatus.LOGIN_OK);
        when(usuarioService.findByEmail("ana.garcia@gmail.com"))
                .thenReturn(anaGarcia);
    }

    @Test
    public void formularioDeLoginMuestraLaPregunta() throws Exception {
        this.mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("¿Cuánto es")))
                .andExpect(content().string(containsString("name=\"captcha\"")));
    }

    @Test
    public void loginSinCaptchaMuestraErrorYNoMiraElUsuario() throws Exception {
        moquearLoginCorrecto();

        this.mockMvc.perform(post("/login")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La respuesta del captcha no es correcta")));

        // Si el captcha falla, ni siquiera se comprueba el usuario
        verify(usuarioService, never()).login(any(), any());
    }

    @Test
    public void loginConCaptchaIncorrectoMuestraError() throws Exception {
        moquearLoginCorrecto();

        this.mockMvc.perform(post("/login")
                        .sessionAttr("captchaRespuesta", 7)
                        .param("captcha", "9")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La respuesta del captcha no es correcta")));
    }

    @Test
    public void loginConCaptchaCorrectoEntra() throws Exception {
        moquearLoginCorrecto();

        this.mockMvc.perform(post("/login")
                        .sessionAttr("captchaRespuesta", 7)
                        .param("captcha", "7")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/1/tareas"));
    }

    @Test
    public void laRespuestaDelCaptchaSoloValeUnaVez() throws Exception {
        moquearLoginCorrecto();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("captchaRespuesta", 7);

        this.mockMvc.perform(post("/login")
                        .session(session)
                        .param("captcha", "7")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().is3xxRedirection());

        // Se repite la misma respuesta en la misma sesión: ya no vale
        this.mockMvc.perform(post("/login")
                        .session(session)
                        .param("captcha", "7")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La respuesta del captcha no es correcta")));
    }
    @Test
    public void captchaDevuelveUnaPreguntaNuevaYGuardaLaRespuesta() throws Exception {
        MockHttpSession session = new MockHttpSession();

        this.mockMvc.perform(get("/captcha").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pregunta", containsString("¿Cuánto es")));

        // La respuesta se guarda en la sesión para comprobarla después
        assertThat(session.getAttribute("captchaRespuesta")).isNotNull();
    }
}
package madstodolist.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;

public class CaptchaServiceTest {

    private final CaptchaService captchaService = new CaptchaService();

    @Test
    public void generarGuardaLaRespuestaEnLaSesion() {
        MockHttpSession session = new MockHttpSession();

        String pregunta = captchaService.generar(session);

        assertThat(pregunta).startsWith("¿Cuánto es ");
        assertThat(session.getAttribute(CaptchaService.ATRIBUTO_RESPUESTA)).isNotNull();
    }

    @Test
    public void respuestaCorrectaEsAceptada() {
        MockHttpSession session = new MockHttpSession();
        captchaService.generar(session);
        String correcta = session.getAttribute(CaptchaService.ATRIBUTO_RESPUESTA).toString();

        assertThat(captchaService.comprobar(session, correcta)).isTrue();
    }

    @Test
    public void respuestaIncorrectaEsRechazada() {
        MockHttpSession session = new MockHttpSession();
        captchaService.generar(session);

        // La suma máxima es 18, así que 999 nunca es correcta
        assertThat(captchaService.comprobar(session, "999")).isFalse();
    }

    @Test
    public void sinPreguntaPrevia_SeRechaza() {
        MockHttpSession session = new MockHttpSession();

        assertThat(captchaService.comprobar(session, "5")).isFalse();
        assertThat(captchaService.comprobar(session, null)).isFalse();
    }

    @Test
    public void cadaPreguntaValeUnaSolaVez() {
        MockHttpSession session = new MockHttpSession();
        captchaService.generar(session);
        String correcta = session.getAttribute(CaptchaService.ATRIBUTO_RESPUESTA).toString();

        assertThat(captchaService.comprobar(session, correcta)).isTrue();
        assertThat(captchaService.comprobar(session, correcta)).isFalse();
    }
}
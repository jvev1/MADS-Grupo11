package madstodolist.service;

import org.springframework.stereotype.Component;

import javax.servlet.http.HttpSession;
import java.util.Random;

@Component
public class CaptchaService {

    public static final String ATRIBUTO_RESPUESTA = "captchaRespuesta";

    private final Random random = new Random();

    // Crea una suma aleatoria, guarda la respuesta en la sesión y devuelve la pregunta
    public String generar(HttpSession session) {
        int a = random.nextInt(9) + 1;
        int b = random.nextInt(9) + 1;
        session.setAttribute(ATRIBUTO_RESPUESTA, a + b);
        return "¿Cuánto es " + a + " + " + b + "?";
    }

    // Comprueba la respuesta. La respuesta guardada se borra siempre,
    // de modo que cada pregunta vale para un solo intento
    public boolean comprobar(HttpSession session, String respuesta) {
        Object esperada = session.getAttribute(ATRIBUTO_RESPUESTA);
        session.removeAttribute(ATRIBUTO_RESPUESTA);
        if (esperada == null || respuesta == null) {
            return false;
        }
        return esperada.toString().equals(respuesta.trim());
    }
}
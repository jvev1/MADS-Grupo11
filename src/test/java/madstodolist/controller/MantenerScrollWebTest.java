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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Mejora de usabilidad: al pulsar una acción en "Mis tareas" la página ya no vuelve arriba.
// La lógica está en /js/mantener-scroll.js (se ejecuta en el navegador), aquí comprobamos
// que la página lo carga y que el fichero se sirve.
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class MantenerScrollWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    @Test
    public void listadoDeTareasCargaElScriptQueMantieneLaPosicion() throws Exception {
        // GIVEN Ana registrada y logeada
        UsuarioData ana = new UsuarioData();
        ana.setEmail("ana@ua");
        ana.setPassword("123");
        Long anaId = usuarioService.registrar(ana).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);

        // WHEN abre su listado, THEN la página incluye el script
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(containsString("/js/mantener-scroll.js")));
    }

    @Test
    public void elScriptSeSirveComoFicheroEstatico() throws Exception {
        // Los ficheros de /static son públicos: no hace falta sesión
        this.mockMvc.perform(get("/js/mantener-scroll.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("sessionStorage")));
    }
}

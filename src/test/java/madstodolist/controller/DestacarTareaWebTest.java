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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 017 Destacar tareas (issue #33).
// El botón de la estrella lleva la clase CSS "estrella-destacada" si la tarea está destacada:
// así los tests lo encuentran sin depender del icono que se ve.
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class DestacarTareaWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    // Registra un usuario con el email indicado y devuelve su id
    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void listadoTieneBotonDeEstrellaEnCadaTarea() throws Exception {
        Long usuarioId = addUsuario("destacar@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Leer un libro");

        // THEN el listado tiene el formulario que destaca esa tarea, y aún no está destacada
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("/tareas/" + tarea.getId() + "/destacar")))
                .andExpect(content().string(not(containsString("estrella-destacada"))));
    }

    @Test
    public void pulsarEstrellaDestacaLaTarea() throws Exception {
        Long usuarioId = addUsuario("destacar@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Entregar la práctica");

        // WHEN pulsamos la estrella, THEN volvemos al listado
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/destacar"))
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        // THEN la estrella sale rellena
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("estrella-destacada")));
    }

    @Test
    public void otroUsuarioNoPuedeDestacarMiTarea() throws Exception {
        // GIVEN una tarea de Ana, y Pepe logeado
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Tarea de Ana");
        when(managerUserSession.usuarioLogeado()).thenReturn(pepeId);

        // WHEN Pepe intenta destacarla, THEN error 401 y la tarea sigue sin destacar
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/destacar"))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.findById(tarea.getId()).isDestacada()).isFalse();
    }
}

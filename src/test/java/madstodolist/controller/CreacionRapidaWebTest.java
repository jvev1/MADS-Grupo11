package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.service.CategoriaService;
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
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 027 Creación rápida de tareas escribiendo (issue #48).
// El campo envía la línea a POST /usuarios/{id}/tareas/rapida con el parámetro "linea"
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class CreacionRapidaWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private CategoriaService categoriaService;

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
    public void listadoTieneCampoDeCreacionRapidaConAyudaYVistaPrevia() throws Exception {
        // Aunque el usuario aún no tenga tareas, el campo aparece
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);

        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("/usuarios/" + anaId + "/tareas/rapida"),
                        containsString("name=\"linea\""),
                        containsString("!alta #Trabajo"),          // ejemplo de uso
                        containsString("id=\"vista-previa\""))));  // zona de la vista previa
    }

    @Test
    public void crearTareaDesdeElCampoDeCreacionRapida() throws Exception {
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);

        // WHEN enviamos una línea, THEN volvemos al listado con un mensaje
        this.mockMvc.perform(post("/usuarios/" + anaId + "/tareas/rapida")
                        .param("linea", "Preparar informe !alta #Trabajo"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/tareas"))
                .andExpect(flash().attributeExists("mensaje"));

        // THEN el listado muestra la tarea con su prioridad y la etiqueta de su categoría
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Preparar informe"),
                        containsString("prioridad-ALTA"),
                        containsString("etiqueta-categoria"))));
        assertThat(categoriaService.categoriasUsuario(anaId)).hasSize(1);
    }

    @Test
    public void lineaSinTituloMuestraErrorYNoCreaNada() throws Exception {
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);

        this.mockMvc.perform(post("/usuarios/" + anaId + "/tareas/rapida")
                        .param("linea", "!alta #Trabajo"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/tareas"))
                .andExpect(flash().attributeExists("error"));

        assertThat(tareaService.allTareasUsuario(anaId)).isEmpty();
    }

    @Test
    public void otroUsuarioNoPuedeCrearTareasEnMiLista() throws Exception {
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(pepeId);

        // WHEN Pepe intenta crear una tarea en la lista de Ana, THEN 401
        this.mockMvc.perform(post("/usuarios/" + anaId + "/tareas/rapida")
                        .param("linea", "Tarea colada !alta"))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.allTareasUsuario(anaId)).isEmpty();
    }
}

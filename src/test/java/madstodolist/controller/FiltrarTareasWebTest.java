package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.model.PrioridadTarea;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

// Tests web de la historia 018 Filtrar y ordenar el listado de tareas (issue #34).
// Los filtros llegan como parámetros de la URL: ?q=texto&prioridad=ALTA&orden=prioridad
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class FiltrarTareasWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    // Registra un usuario, lo deja "logeado" y le crea tres tareas
    private Long addUsuarioConTareas() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("filtrar@ua");
        usuario.setPassword("123");
        Long id = usuarioService.registrar(usuario).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(id);
        tareaService.nuevaTareaUsuario(id, "Comprar pan", PrioridadTarea.BAJA);
        tareaService.nuevaTareaUsuario(id, "Llamar al banco", PrioridadTarea.MEDIA);
        tareaService.nuevaTareaUsuario(id, "Entregar la práctica", PrioridadTarea.ALTA);
        return id;
    }

    @Test
    public void listadoTieneBarraDeFiltros() throws Exception {
        Long usuarioId = addUsuarioConTareas();

        // THEN la página tiene el buscador, el filtro de prioridad y el selector de orden
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("name=\"q\""),
                        containsString("name=\"prioridad\""),
                        containsString("name=\"orden\""))));
    }

    @Test
    public void buscarMuestraSoloLasCoincidencias() throws Exception {
        Long usuarioId = addUsuarioConTareas();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas").param("q", "comprar"))
                .andExpect(content().string(containsString("Comprar pan")))
                .andExpect(content().string(not(containsString("Llamar al banco"))));
    }

    @Test
    public void filtrarPorPrioridadMuestraSoloEsaPrioridad() throws Exception {
        Long usuarioId = addUsuarioConTareas();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas").param("prioridad", "ALTA"))
                .andExpect(content().string(containsString("Entregar la práctica")))
                .andExpect(content().string(not(containsString("Comprar pan"))));
    }

    @Test
    public void ordenarPorPrioridadMuestraPrimeroLasAltas() throws Exception {
        Long usuarioId = addUsuarioConTareas();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas").param("orden", "prioridad"))
                .andExpect(content().string(stringContainsInOrder(
                        Arrays.asList("Entregar la práctica", "Llamar al banco", "Comprar pan"))));
    }

    @Test
    public void sinResultadosMuestraMensaje() throws Exception {
        Long usuarioId = addUsuarioConTareas();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas").param("q", "zzz"))
                .andExpect(content().string(containsString("No hay tareas que coincidan")));
    }

    @Test
    public void filtrosSeMantienenYSePuedenLimpiar() throws Exception {
        Long usuarioId = addUsuarioConTareas();

        // THEN el buscador conserva el texto y aparece el botón "Limpiar filtros"
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas").param("q", "comprar"))
                .andExpect(content().string(containsString("value=\"comprar\"")))
                .andExpect(content().string(containsString("Limpiar filtros")));
    }
}

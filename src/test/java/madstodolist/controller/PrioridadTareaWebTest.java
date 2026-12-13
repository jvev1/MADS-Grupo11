package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.PrioridadTarea;
import madstodolist.service.EquipoService;
import madstodolist.service.TareaService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 016 Prioridad de las tareas (issue #32).
// Cada etiqueta de prioridad lleva la clase CSS "prioridad-ALTA", "prioridad-MEDIA" o "prioridad-BAJA":
// así los tests la encuentran sin depender del texto que se ve.
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class PrioridadTareaWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private EquipoService equipoService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    // Registra un usuario y lo deja "logeado"
    private Long addUsuarioLogeado() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("prioridad@ua");
        usuario.setPassword("123");
        Long id = usuarioService.registrar(usuario).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(id);
        return id;
    }

    @Test
    public void formularioNuevaTareaTieneDesplegableDePrioridad() throws Exception {
        Long usuarioId = addUsuarioLogeado();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(content().string(containsString("name=\"prioridad\"")));
    }

    @Test
    public void crearTareaConPrioridadAltaMuestraEtiquetaAlta() throws Exception {
        Long usuarioId = addUsuarioLogeado();

        // WHEN enviamos el formulario con prioridad ALTA
        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Entregar la práctica")
                        .param("prioridad", "ALTA"))
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        // THEN el listado muestra la etiqueta de prioridad alta
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("prioridad-ALTA")));
    }

    @Test
    public void editarTareaCambiaSuPrioridad() throws Exception {
        Long usuarioId = addUsuarioLogeado();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Leer un libro", PrioridadTarea.ALTA);

        // WHEN editamos la tarea y elegimos prioridad BAJA
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Leer un libro")
                        .param("prioridad", "BAJA"))
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        // THEN el listado muestra la etiqueta de prioridad baja
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("prioridad-BAJA")));
    }

    @Test
    public void tareasDelEquipoMuestranSuPrioridad() throws Exception {
        // GIVEN un usuario miembro de un equipo con una tarea (prioridad MEDIA por defecto)
        Long usuarioId = addUsuarioLogeado();
        EquipoData equipo = equipoService.crearEquipo("Proyecto MADS");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuarioId);
        tareaService.nuevaTareaEquipo(equipo.getId(), usuarioId, "Preparar la demo");

        // WHEN vemos la página del equipo, THEN la tarea muestra su prioridad
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(content().string(containsString("prioridad-MEDIA")));
    }
}

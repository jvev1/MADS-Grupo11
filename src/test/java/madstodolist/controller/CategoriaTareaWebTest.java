package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.CategoriaData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorCategoria;
import madstodolist.service.CategoriaService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de las categorías en las tareas, historia 019 (issue #35):
// desplegable en los formularios, etiqueta de color en los listados y filtro por categoría.
// La etiqueta lleva la clase CSS "etiqueta-categoria" para que los tests la encuentren.
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class CategoriaTareaWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private EquipoService equipoService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    // Registra un usuario con el email indicado y devuelve su id
    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Deja "logeado" al usuario indicado
    private void logear(Long usuarioId) {
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
    }

    @Test
    public void formularioNuevaTareaTieneDesplegableDeMisCategorias() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas/nueva"))
                .andExpect(content().string(allOf(
                        containsString("name=\"categoriaId\""),
                        containsString("Sin categoría"),
                        containsString("Trabajo"))));
    }

    @Test
    public void crearTareaConCategoriaMuestraSuEtiqueta() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        // WHEN creamos una tarea eligiendo la categoría
        this.mockMvc.perform(post("/usuarios/" + anaId + "/tareas/nueva")
                        .param("titulo", "Preparar el informe")
                        .param("prioridad", "MEDIA")
                        .param("categoriaId", trabajo.getId().toString()))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/tareas"));

        // THEN la tarea tiene la categoría y el listado muestra la etiqueta azul
        TareaData tarea = tareaService.allTareasUsuario(anaId).get(0);
        assertThat(tarea.getCategoriaId()).isEqualTo(trabajo.getId());
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("etiqueta-categoria"),
                        containsString(ColorCategoria.AZUL.getHex()))));
    }

    @Test
    public void editarTareaCambiaOQuitaLaCategoria() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);
        CategoriaData estudios = categoriaService.crearCategoria(anaId, "Estudios", ColorCategoria.VERDE);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Leer el tema 3");
        tareaService.asignarCategoria(tarea.getId(), trabajo.getId());

        // El formulario de edición tiene el desplegable de categorías
        this.mockMvc.perform(get("/tareas/" + tarea.getId() + "/editar"))
                .andExpect(content().string(containsString("name=\"categoriaId\"")));

        // WHEN cambiamos a Estudios, THEN se guarda
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Leer el tema 3")
                        .param("prioridad", "MEDIA")
                        .param("categoriaId", estudios.getId().toString()))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/tareas"));
        assertThat(tareaService.findById(tarea.getId()).getCategoriaId()).isEqualTo(estudios.getId());

        // WHEN elegimos "Sin categoría" (valor vacío), THEN la tarea se queda sin categoría
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Leer el tema 3")
                        .param("prioridad", "MEDIA")
                        .param("categoriaId", ""))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/tareas"));
        assertThat(tareaService.findById(tarea.getId()).getCategoriaId()).isNull();
    }

    @Test
    public void cambiarColorDeLaCategoriaCambiaLaEtiquetaDeSusTareas() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Preparar el informe");
        tareaService.asignarCategoria(tarea.getId(), trabajo.getId());

        // WHEN la categoría pasa a verde
        categoriaService.modificarCategoria(trabajo.getId(), "Trabajo", ColorCategoria.VERDE);

        // THEN el listado pinta la etiqueta de verde
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(containsString(ColorCategoria.VERDE.getHex())));
    }

    @Test
    public void noSePuedeUsarLaCategoriaDeOtroUsuario() throws Exception {
        // GIVEN una categoría de Pepe, y Ana logeada
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        CategoriaData categoriaDePepe = categoriaService.crearCategoria(pepeId, "Trabajo", ColorCategoria.AZUL);
        logear(anaId);

        // WHEN Ana intenta crear una tarea con la categoría de Pepe, THEN 401 y no se crea la tarea
        this.mockMvc.perform(post("/usuarios/" + anaId + "/tareas/nueva")
                        .param("titulo", "Tarea con categoría ajena")
                        .param("prioridad", "MEDIA")
                        .param("categoriaId", categoriaDePepe.getId().toString()))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.allTareasUsuario(anaId)).isEmpty();
    }

    @Test
    public void filtrarPorCategoriaMuestraSoloSusTareas() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);
        TareaData informe = tareaService.nuevaTareaUsuario(anaId, "Preparar el informe");
        tareaService.asignarCategoria(informe.getId(), trabajo.getId());
        tareaService.nuevaTareaUsuario(anaId, "Ir al gimnasio");

        // La barra de filtros tiene el desplegable de categorías
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(containsString("name=\"categoria\"")));

        // WHEN filtramos por Trabajo, THEN solo sale su tarea
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas").param("categoria", trabajo.getId().toString()))
                .andExpect(content().string(containsString("Preparar el informe")))
                .andExpect(content().string(not(containsString("Ir al gimnasio"))));
    }

    @Test
    public void tareasDelEquipoMuestranLaEtiquetaDeSuCategoria() throws Exception {
        // GIVEN una tarea de equipo con categoría
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        EquipoData equipo = equipoService.crearEquipo("Proyecto MADS");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), anaId);
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), anaId, "Preparar la demo");
        tareaService.asignarCategoria(tarea.getId(), trabajo.getId());

        // THEN la página del equipo y su tablero muestran la etiqueta
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(content().string(containsString("etiqueta-categoria")));
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/tablero"))
                .andExpect(content().string(containsString("etiqueta-categoria")));
    }
}

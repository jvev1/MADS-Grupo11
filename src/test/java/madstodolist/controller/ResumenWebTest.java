package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.CategoriaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorCategoria;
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

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 028 Panel "Mi resumen" con gráficos (issue #49).
// Página: GET /usuarios/{id}/resumen, con tres gráficos (lienzos con id grafico-categorias,
// grafico-prioridades y grafico-estado). Confeti: al completar la última tarea pendiente,
// la redirección a "Mis tareas" lleva el aviso "celebrar"
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ResumenWebTest {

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
    public void menuTieneEnlaceAMiResumen() throws Exception {
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", 1L)
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(containsString("href=\"/usuarios/1/resumen\"")));
    }

    @Test
    public void paginaMuestraLosGraficosConLosDatosDelUsuario() throws Exception {
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Preparar informe");
        tareaService.asignarCategoria(tarea.getId(), trabajo.getId());

        // THEN la página tiene los tres gráficos y los datos de la categoría con su color
        this.mockMvc.perform(get("/usuarios/" + anaId + "/resumen"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Mi resumen"),
                        containsString("id=\"grafico-categorias\""),
                        containsString("id=\"grafico-prioridades\""),
                        containsString("id=\"grafico-estado\""),
                        containsString("Trabajo"),
                        containsString(ColorCategoria.AZUL.getHex()))));
    }

    @Test
    public void sinTareasMuestraUnMensajeEnLugarDeGraficos() throws Exception {
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);

        this.mockMvc.perform(get("/usuarios/" + anaId + "/resumen"))
                .andExpect(content().string(containsString("Aún no tienes tareas")))
                .andExpect(content().string(not(containsString("id=\"grafico-categorias\""))));
    }

    @Test
    public void otroUsuarioNoPuedeVerMiResumen() throws Exception {
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(pepeId);

        this.mockMvc.perform(get("/usuarios/" + anaId + "/resumen"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void completarLaUltimaTareaPendienteActivaElConfeti() throws Exception {
        // GIVEN dos tareas, una ya hecha
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);
        TareaData primera = tareaService.nuevaTareaUsuario(anaId, "Tarea 1");
        TareaData ultima = tareaService.nuevaTareaUsuario(anaId, "Tarea 2");
        tareaService.cambiarHecha(primera.getId());

        // WHEN marcamos la última, THEN el listado recibe el aviso de celebrar
        this.mockMvc.perform(post("/tareas/" + ultima.getId() + "/hecha"))
                .andExpect(flash().attribute("celebrar", true));
    }

    @Test
    public void marcarUnaTareaSinLlegarAlCienPorCienNoActivaElConfeti() throws Exception {
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Tarea 1");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 2");

        // Queda una pendiente: no hay celebración
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/hecha"))
                .andExpect(flash().attributeCount(0));
    }

    @Test
    public void elListadoLanzaElConfetiCuandoRecibeElAviso() throws Exception {
        Long anaId = addUsuario("ana@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(anaId);

        // Con el aviso "celebrar", la página carga la animación de confeti
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas").flashAttr("celebrar", true))
                .andExpect(content().string(containsString("confetti")));

        // Sin el aviso, no
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(not(containsString("confetti"))));
    }
}

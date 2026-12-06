package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.EstadoTarea;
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

// Tests web de la historia 020 Marcar tareas como hechas y barra de progreso (issue #36).
// Casilla: POST /tareas/{id}/hecha. Las tareas hechas llevan la clase CSS "tarea-hecha" (tachadas)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareasHechasWebTest {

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
    public void listadoTieneCasillaParaMarcarCadaTarea() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Hacer la compra");

        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(containsString("/tareas/" + tarea.getId() + "/hecha")));
    }

    @Test
    public void marcarComoHechaLaTachaYActualizaLaBarra() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Hacer la compra");
        tareaService.nuevaTareaUsuario(anaId, "Llamar al banco");

        // WHEN marcamos la primera, THEN volvemos al listado
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/hecha"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/tareas"));

        // THEN sale tachada y la barra dice 1 de 2
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("tarea-hecha"),
                        containsString("1 de 2 tareas hechas (50 %)"))));
    }

    @Test
    public void desmarcarLaVuelveAPendienteYLaBarraBaja() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Hacer la compra");

        // WHEN la marcamos y la desmarcamos
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/hecha"));
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/hecha"));

        // THEN ya no está tachada y la barra vuelve a 0
        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(not(containsString("tarea-hecha"))))
                .andExpect(content().string(containsString("0 de 1 tareas hechas (0 %)")));
    }

    @Test
    public void conCuatroTareasYUnaHechaLaBarraMarca25() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        TareaData hecha = tareaService.nuevaTareaUsuario(anaId, "Tarea 1");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 2");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 3");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 4");
        tareaService.cambiarHecha(hecha.getId());

        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(containsString("1 de 4 tareas hechas (25 %)")));
    }

    @Test
    public void sinTareasNoSeMuestraLaBarra() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);

        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(not(containsString("tareas hechas"))));
    }

    @Test
    public void tareaDeEquipoHechaEnElTableroCuentaEnLaBarra() throws Exception {
        // GIVEN una tarea de equipo asignada a Ana y marcada como Hecha en el tablero
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        EquipoData equipo = equipoService.crearEquipo("Proyecto MADS");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), anaId);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), anaId, "Preparar la demo");
        tareaService.asignarResponsable(tarea.getId(), anaId);
        tareaService.cambiarEstado(tarea.getId(), EstadoTarea.HECHA);

        this.mockMvc.perform(get("/usuarios/" + anaId + "/tareas"))
                .andExpect(content().string(containsString("1 de 1 tareas hechas (100 %)")));
    }

    @Test
    public void otroUsuarioNoPuedeMarcarMiTarea() throws Exception {
        // GIVEN una tarea de Ana, y Pepe logeado
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Tarea de Ana");
        logear(pepeId);

        // WHEN Pepe intenta marcarla, THEN 401 y la tarea sigue pendiente
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/hecha"))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.PENDIENTE);
    }
}

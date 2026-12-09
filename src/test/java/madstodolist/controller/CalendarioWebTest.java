package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests web del calendario de tareas (historia 022)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class CalendarioWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private UsuarioData addUsuarioBD(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    @Test
    public void paginaDelCalendarioApuntaAlEndpointJson() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // la página tiene el contenedor del calendario con la URL de donde cargar las tareas
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/calendario"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"calendario\""),
                        containsString("data-url=\"/api/usuarios/" + ana.getId() + "/calendario\""),
                        containsString("/js/calendario.js"))));
    }

    @Test
    public void usuarioNoPuedeVerElCalendarioDeOtro() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        // ni la página ni el JSON de Ana son accesibles para Luis
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/calendario"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/usuarios/" + ana.getId() + "/calendario"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void jsonDevuelveLasTareasConFecha() throws Exception {
        // GIVEN
        // una tarea vencida con fecha, otra sin fecha
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        TareaData conFecha = tareaService.nuevaTareaUsuario(ana.getId(), "Entregar práctica");
        tareaService.establecerFechaLimite(conFecha.getId(), LocalDate.of(2020, 3, 5));
        tareaService.nuevaTareaUsuario(ana.getId(), "Sin fecha");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // solo sale la que tiene fecha, con su plazo y el enlace para editarla
        this.mockMvc.perform(get("/api/usuarios/" + ana.getId() + "/calendario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(conFecha.getId()))
                .andExpect(jsonPath("$[0].titulo").value("Entregar práctica"))
                .andExpect(jsonPath("$[0].fecha").value("2020-03-05"))
                .andExpect(jsonPath("$[0].plazo").value("VENCIDA"))
                .andExpect(jsonPath("$[0].prioridad").value("Media"))
                .andExpect(jsonPath("$[0].equipo").doesNotExist())
                .andExpect(jsonPath("$[0].url").value("/tareas/" + conFecha.getId() + "/editar"));
    }

    @Test
    public void jsonIncluyeLasTareasDeEquipoAsignadas() throws Exception {
        // GIVEN
        // una tarea de equipo con fecha asignada a Ana y otra con fecha asignada a Luis
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        TareaData deAna = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        TareaData deLuis = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Escribir memoria");
        tareaService.establecerFechaLimite(deAna.getId(), LocalDate.of(2099, 1, 15));
        tareaService.establecerFechaLimite(deLuis.getId(), LocalDate.of(2099, 1, 20));
        tareaService.asignarResponsable(deAna.getId(), ana.getId());
        tareaService.asignarResponsable(deLuis.getId(), luis.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // Ana solo ve la suya, con el nombre del equipo y el enlace a su página
        this.mockMvc.perform(get("/api/usuarios/" + ana.getId() + "/calendario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("Preparar demo"))
                .andExpect(jsonPath("$[0].plazo").value("EN_PLAZO"))
                .andExpect(jsonPath("$[0].equipo").value("Proyecto A"))
                .andExpect(jsonPath("$[0].url").value("/equipos/" + equipo.getId()));
    }

    @Test
    public void jsonSinTareasConFechaDevuelveListaVacia() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/api/usuarios/" + ana.getId() + "/calendario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    public void navbarTieneEnlaceAlCalendario() throws Exception {
        // GIVEN
        // Sesión con idUsuarioLogeado (así es como el menú sabe que hay un usuario dentro)
        // WHEN, THEN
        // el menú lleva al calendario del usuario
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", 7L)
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(containsString("/usuarios/7/calendario")));
    }

    @Test
    public void sinSesionNavbarNoTieneEnlaceAlCalendario() throws Exception {
        // WHEN, THEN
        this.mockMvc.perform(get("/about"))
                .andExpect(content().string(not(containsString("/calendario"))));
    }
}
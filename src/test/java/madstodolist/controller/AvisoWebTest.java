package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.AvisoService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests web de los avisos de incumplimiento (historia 023)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class AvisoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private AvisoService avisoService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private UsuarioData addUsuarioBD(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    // Equipo con Ana de responsable y Luis de miembro, con una tarea de Luis vencida hace 3 días
    private EquipoData equipoConTareaVencidaDeLuis(UsuarioData ana, UsuarioData luis) {
        EquipoData equipo = equipoService.crearEquipo("Proyecto A", null, ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        tareaService.asignarResponsable(tarea.getId(), luis.getId());
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.now().minusDays(3));
        return equipo;
    }

    @Test
    public void paginaDeAvisosMuestraAlMiembroYSusTareasVencidas() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        equipoConTareaVencidaDeLuis(ana, luis);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/avisos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Luis"),
                        containsString("Preparar demo"),
                        containsString("hace 3 días"),
                        containsString("Expulsar del equipo"),
                        containsString("Descartar aviso"))));
    }

    @Test
    public void sinAvisosLaPaginaLoDice() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/avisos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay avisos pendientes")));
    }

    @Test
    public void sinSesionLosAvisosNoSonAccesibles() throws Exception {
        // GIVEN
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        // WHEN, THEN
        this.mockMvc.perform(get("/avisos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void elResponsableDescartaElAviso() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConTareaVencidaDeLuis(ana, luis);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/avisos/" + luis.getId() + "/descartar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/avisos"));

        // THEN
        // el aviso ya no está y Luis sigue en el equipo
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isTrue();
    }

    @Test
    public void elResponsableExpulsaAlMiembroDesdeElAviso() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConTareaVencidaDeLuis(ana, luis);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/avisos/" + luis.getId() + "/expulsar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/avisos"));

        // THEN
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isFalse();
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
    }

    @Test
    public void quienNoEsResponsableNoPuedeDecidirSobreLosAvisos() throws Exception {
        // GIVEN
        // Luis es miembro del equipo pero no su responsable
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConTareaVencidaDeLuis(ana, luis);
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/avisos/" + luis.getId() + "/descartar"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/avisos/" + luis.getId() + "/expulsar"))
                .andExpect(status().isUnauthorized());
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isTrue();
        assertThat(avisoService.avisosPendientes(ana.getId())).hasSize(1);
    }

    @Test
    public void expulsarUnAvisoYaResueltoMuestraUnError() throws Exception {
        // GIVEN
        // Luis no tiene ninguna tarea vencida
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A", null, ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/avisos/" + luis.getId() + "/expulsar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/avisos"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .flash().attribute("error", "Este aviso ya no está pendiente"));
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isTrue();
    }
    @Test
    public void elResponsableSinAvisosVeElEnlaceSinElNumero() throws Exception {
        // GIVEN
        // Ana es responsable de un equipo (lo ha creado) pero no tiene ningún aviso
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        equipoService.crearEquipo("Proyecto A", null, ana.getId());

        // WHEN, THEN
        // el enlace sale, pero sin el número
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", ana.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(allOf(
                        containsString("Avisos de incumplimiento"),
                        not(containsString("id=\"num-avisos\"")))));
    }

    @Test
    public void quienNoEsResponsableDeNingunEquipoNoVeElEnlaceAAvisos() throws Exception {
        // GIVEN
        // Luis es solo miembro del equipo de Ana y Eva no está en ningún equipo
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        UsuarioData eva = addUsuarioBD("eva@ua", "Eva");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A", null, ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", luis.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Luis"))
                .andExpect(content().string(not(containsString("Avisos de incumplimiento"))));
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", eva.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Eva"))
                .andExpect(content().string(not(containsString("Avisos de incumplimiento"))));
    }

    @Test
    public void sinSesionElMenuNoTieneElEnlaceAAvisos() throws Exception {
        // WHEN, THEN
        this.mockMvc.perform(get("/about"))
                .andExpect(content().string(not(containsString("Avisos de incumplimiento"))));
    }

    @Test
    public void elMenuMuestraLaCampanaConElNumeroDeAvisos() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        equipoConTareaVencidaDeLuis(ana, luis);

        // WHEN, THEN
        // Ana (responsable con un aviso) ve el enlace; Luis, que no es responsable, no
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", ana.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(allOf(
                        containsString("id=\"num-avisos\""),
                        containsString("/avisos"))));
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", luis.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Luis"))
                .andExpect(content().string(not(containsString("id=\"num-avisos\""))));
    }
}
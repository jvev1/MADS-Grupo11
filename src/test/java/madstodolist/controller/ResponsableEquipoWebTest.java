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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ResponsableEquipoWebTest {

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

    private UsuarioData addUsuarioBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    private UsuarioData addAdminBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        usuario.setAdmin(true);
        return usuarioService.registrar(usuario);
    }

    @Test
    public void postNuevoEquipoDejaAlCreadorComoResponsableYMiembro() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD("user@umh.es");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/nuevo")
                        .param("nombre", "Proyecto AAA"))
                .andExpect(redirectedUrl("/equipos"));

        // THEN
        List<EquipoData> equipos = equipoService.findAllOrdenadoPorNombre();
        assertThat(equipos).hasSize(1);
        Long idEquipo = equipos.get(0).getId();
        assertThat(equipoService.esResponsable(idEquipo, usuario.getId())).isTrue();
        assertThat(equipoService.esMiembro(idEquipo, usuario.getId())).isTrue();
    }

    @Test
    public void responsablePuedeEditarSuEquipo() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", "Antigua", responsable.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Proyecto 1")));

        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/editar")
                        .param("nombre", "Proyecto 2")
                        .param("descripcion", "Nueva"))
                .andExpect(redirectedUrl("/equipos"));

        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd.getNombre()).isEqualTo("Proyecto 2");
        assertThat(equipoBd.getDescripcion()).isEqualTo("Nueva");
    }

    @Test
    public void responsableNoPuedeEditarEquipoDeOtro() throws Exception {
        // GIVEN
        UsuarioData responsable1 = addUsuarioBD("resp1@umh.es");
        UsuarioData responsable2 = addUsuarioBD("resp2@umh.es");
        equipoService.crearEquipo("Proyecto 1", null, responsable1.getId());
        EquipoData equipo2 = equipoService.crearEquipo("Proyecto 2", null, responsable2.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable1.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo2.getId() + "/editar"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/equipos/" + equipo2.getId() + "/editar")
                        .param("nombre", "Cambiado"))
                .andExpect(status().isUnauthorized());

        assertThat(equipoService.recuperarEquipo(equipo2.getId()).getNombre()).isEqualTo("Proyecto 2");
    }

    @Test
    public void miembroNormalNoPuedeEditarNiExpulsar() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), otro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/editar"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/editar")
                        .param("nombre", "Cambiado"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/miembros/" + otro.getId() + "/expulsar"))
                .andExpect(status().isUnauthorized());

        assertThat(equipoService.esMiembro(equipo.getId(), otro.getId())).isTrue();
        assertThat(equipoService.recuperarEquipo(equipo.getId()).getNombre()).isEqualTo("Proyecto 1");
    }

    @Test
    public void responsableExpulsaMiembroQueDejaDeVerLasTareas() throws Exception {
        // GIVEN
        // Un miembro que se encarga de una tarea del equipo
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), miembro.getId(), "Tarea del miembro");
        tareaService.asignarResponsable(tarea.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/miembros/" + miembro.getId() + "/expulsar"))
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()))
                .andExpect(flash().attribute("mensaje", "Miembro expulsado del equipo"));

        // THEN
        // Ya no es miembro, su tarea queda sin asignar y no ve las tareas del equipo
        assertThat(equipoService.esMiembro(equipo.getId(), miembro.getId())).isFalse();
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();

        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Únete al equipo para ver y crear sus tareas")));
    }

    @Test
    public void responsableNoPuedeExpulsarseNiSalir() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        // Expulsarse a sí mismo
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/miembros/" + responsable.getId() + "/expulsar"))
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()))
                .andExpect(flash().attribute("error", "El responsable no puede abandonar ni ser expulsado del equipo"));
        // Salir del equipo
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/salir"))
                .andExpect(redirectedUrl("/equipos"))
                .andExpect(flash().attribute("error", "El responsable no puede abandonar ni ser expulsado del equipo"));

        assertThat(equipoService.esMiembro(equipo.getId(), responsable.getId())).isTrue();
    }

    @Test
    public void adminPuedeEditarYExpulsarEnCualquierEquipo() throws Exception {
        // GIVEN
        // Un equipo con responsable y un equipo antiguo sin responsable, cada uno con un miembro
        UsuarioData admin = addAdminBD("admin@umh.es");
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        EquipoData antiguo = equipoService.crearEquipo("Proyecto antiguo");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.añadirUsuarioAEquipo(antiguo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/editar"))
                .andExpect(status().isOk());
        this.mockMvc.perform(post("/equipos/" + antiguo.getId() + "/editar")
                        .param("nombre", "Proyecto antiguo editado"))
                .andExpect(redirectedUrl("/equipos"));
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/miembros/" + miembro.getId() + "/expulsar"))
                .andExpect(flash().attribute("mensaje", "Miembro expulsado del equipo"));
        this.mockMvc.perform(post("/equipos/" + antiguo.getId() + "/miembros/" + miembro.getId() + "/expulsar"))
                .andExpect(flash().attribute("mensaje", "Miembro expulsado del equipo"));

        assertThat(equipoService.recuperarEquipo(antiguo.getId()).getNombre()).isEqualTo("Proyecto antiguo editado");
        assertThat(equipoService.esMiembro(equipo.getId(), miembro.getId())).isFalse();
        assertThat(equipoService.esMiembro(antiguo.getId(), miembro.getId())).isFalse();
    }

    @Test
    public void expulsarEnEquipoInexistenteDevuelve404() throws Exception {
        // GIVEN
        UsuarioData admin = addAdminBD("admin@umh.es");
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/9999/miembros/" + admin.getId() + "/expulsar"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void paginaEquipoSinResponsableFunciona() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD("user@umh.es");
        EquipoData antiguo = equipoService.crearEquipo("Proyecto antiguo");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + antiguo.getId()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("responsable", nullValue()))
                .andExpect(model().attribute("esResponsable", false))
                .andExpect(model().attribute("puedeGestionar", false));
    }

    @Test
    public void paginaEquipoIndicaPermisosDelResponsable() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("esResponsable", true))
                .andExpect(model().attribute("puedeGestionar", true));
    }

    @Test
    public void listadoEquiposIndicaLosGestionables() throws Exception {
        // GIVEN
        // Un equipo del usuario, uno de otro y uno antiguo
        UsuarioData usuario = addUsuarioBD("user@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        UsuarioData admin = addAdminBD("admin@umh.es");
        EquipoData propio = equipoService.crearEquipo("Proyecto 1", null, usuario.getId());
        EquipoData ajeno = equipoService.crearEquipo("Proyecto 2", null, otro.getId());
        EquipoData antiguo = equipoService.crearEquipo("Proyecto 3");

        // WHEN, THEN
        // El usuario solo gestiona el suyo
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("equiposGestionables", containsInAnyOrder(propio.getId())));

        // El admin gestiona todos
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());
        this.mockMvc.perform(get("/equipos"))
                .andExpect(model().attribute("equiposGestionables",
                        containsInAnyOrder(propio.getId(), ajeno.getId(), antiguo.getId())));
    }

    @Test
    public void paginaEquipoMuestraResponsableYBotonesAlResponsable() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        // Se indica el responsable, puede editar y expulsar al miembro, pero no a sí mismo
        String urlEquipo = "/equipos/" + equipo.getId();
        this.mockMvc.perform(get(urlEquipo))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Responsable del equipo:"),
                        containsString("resp@umh.es"),
                        containsString(">Responsable</span>"),
                        containsString("Editar equipo"),
                        containsString("action=\"" + urlEquipo + "/miembros/" + miembro.getId() + "/expulsar\""),
                        not(containsString("action=\"" + urlEquipo + "/miembros/" + responsable.getId() + "/expulsar\"")))));
    }

    @Test
    public void paginaEquipoNoMuestraBotonesDeGestionAUnMiembro() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());

        // WHEN, THEN
        // Ve quién es el responsable, pero no puede editar ni expulsar
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Responsable del equipo:"),
                        not(containsString("Editar equipo")),
                        not(containsString("/expulsar")))));
    }

    @Test
    public void paginaEquipoSinResponsableLoIndica() throws Exception {
        // GIVEN
        // Un equipo antiguo con un miembro, visto por el admin
        UsuarioData admin = addAdminBD("admin@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData antiguo = equipoService.crearEquipo("Proyecto antiguo");
        equipoService.añadirUsuarioAEquipo(antiguo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN, THEN
        // El admin puede editar y expulsar
        this.mockMvc.perform(get("/equipos/" + antiguo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Sin responsable (lo gestiona el administrador)"),
                        not(containsString(">Responsable</span>")),
                        containsString("Editar equipo"),
                        containsString("/miembros/" + miembro.getId() + "/expulsar"))));
    }

    @Test
    public void listadoEquiposMuestraEditarSoloEnLosGestionablesYOcultaSalirAlResponsable() throws Exception {
        // GIVEN
        // El usuario es responsable de un equipo y miembro normal de otro
        UsuarioData usuario = addUsuarioBD("user@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        EquipoData propio = equipoService.crearEquipo("Proyecto 1", null, usuario.getId());
        EquipoData ajeno = equipoService.crearEquipo("Proyecto 2", null, otro.getId());
        equipoService.añadirUsuarioAEquipo(ajeno.getId(), usuario.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString(">Responsable</span>"),
                        containsString("/equipos/" + propio.getId() + "/editar"),
                        not(containsString("/equipos/" + ajeno.getId() + "/editar")),
                        not(containsString("/equipos/" + propio.getId() + "/salir")),
                        containsString("/equipos/" + ajeno.getId() + "/salir"))));
    }
}

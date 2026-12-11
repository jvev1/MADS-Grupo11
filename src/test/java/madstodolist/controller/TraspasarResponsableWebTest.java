package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
public class TraspasarResponsableWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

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
    public void responsableTraspasaAMiembro() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                        .param("idUsuario", miembro.getId().toString()))
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()))
                .andExpect(flash().attribute("mensaje", "Ahora el responsable del equipo es miembro@umh.es"));

        // THEN
        assertThat(equipoService.esResponsable(equipo.getId(), miembro.getId())).isTrue();
        assertThat(equipoService.esResponsable(equipo.getId(), responsable.getId())).isFalse();
        assertThat(equipoService.esMiembro(equipo.getId(), responsable.getId())).isTrue();
        assertThat(equipoService.esMiembro(equipo.getId(), miembro.getId())).isTrue();
    }

    @Test
    public void antiguoResponsableYaNoGestionaPeroPuedeSalir() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), otro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                .param("idUsuario", miembro.getId().toString()));

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/editar"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/miembros/" + otro.getId() + "/expulsar"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/salir"))
                .andExpect(redirectedUrl("/equipos"))
                .andExpect(flash().attribute("mensaje", "Has salido del equipo"));

        assertThat(equipoService.esMiembro(equipo.getId(), otro.getId())).isTrue();
        assertThat(equipoService.esMiembro(equipo.getId(), responsable.getId())).isFalse();
    }

    @Test
    public void nuevoResponsablePuedeEditarYExpulsar() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), otro.getId());
        equipoService.traspasarResponsabilidad(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/editar"))
                .andExpect(status().isOk());
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/miembros/" + otro.getId() + "/expulsar"))
                .andExpect(flash().attribute("mensaje", "Miembro expulsado del equipo"));

        assertThat(equipoService.esMiembro(equipo.getId(), otro.getId())).isFalse();
    }

    @Test
    public void miembroNormalNoPuedeTraspasar() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                        .param("idUsuario", miembro.getId().toString()))
                .andExpect(status().isUnauthorized());

        assertThat(equipoService.esResponsable(equipo.getId(), responsable.getId())).isTrue();
    }

    @Test
    public void antiguoResponsableNoPuedeVolverATraspasar() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.traspasarResponsabilidad(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                        .param("idUsuario", responsable.getId().toString()))
                .andExpect(status().isUnauthorized());

        assertThat(equipoService.esResponsable(equipo.getId(), miembro.getId())).isTrue();
    }

    @Test
    public void traspasarANoMiembroDaError() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                        .param("idUsuario", otro.getId().toString()))
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()))
                .andExpect(flash().attribute("error", "El nuevo responsable tiene que ser miembro del equipo"));

        assertThat(equipoService.esResponsable(equipo.getId(), responsable.getId())).isTrue();
    }

    @Test
    public void adminAsignaResponsableAEquipoSinResponsable() throws Exception {
        // GIVEN
        UsuarioData admin = addAdminBD("admin@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData antiguo = equipoService.crearEquipo("Proyecto antiguo");
        equipoService.añadirUsuarioAEquipo(antiguo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + antiguo.getId() + "/traspasar")
                        .param("idUsuario", miembro.getId().toString()))
                .andExpect(redirectedUrl("/equipos/" + antiguo.getId()))
                .andExpect(flash().attribute("mensaje", "Ahora el responsable del equipo es miembro@umh.es"));

        // THEN
        assertThat(equipoService.esResponsable(antiguo.getId(), miembro.getId())).isTrue();
    }

    @Test
    public void adminCambiaResponsableDeEquipoAjeno() throws Exception {
        // GIVEN
        UsuarioData admin = addAdminBD("admin@umh.es");
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                        .param("idUsuario", miembro.getId().toString()))
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()));

        // THEN
        assertThat(equipoService.esResponsable(equipo.getId(), miembro.getId())).isTrue();
        assertThat(equipoService.esMiembro(equipo.getId(), admin.getId())).isFalse();
    }

    @Test
    public void traspasarEnEquipoInexistenteDevuelve404() throws Exception {
        // GIVEN
        UsuarioData admin = addAdminBD("admin@umh.es");
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/9999/traspasar")
                        .param("idUsuario", admin.getId().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    public void traspasarSinLoginDevuelve401() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                        .param("idUsuario", miembro.getId().toString()))
                .andExpect(status().isUnauthorized());

        assertThat(equipoService.esResponsable(equipo.getId(), responsable.getId())).isTrue();
    }

    @Test
    public void traspasarSinParametroDevuelve400() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void responsableVeBotonHacerResponsableEnLosDemas() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("action=\"/equipos/" + equipo.getId() + "/traspasar\""),
                        containsString("Hacer responsable a miembro@umh.es"),
                        not(containsString("Hacer responsable a resp@umh.es")))));
    }

    @Test
    public void miembroNormalNoVeBotonHacerResponsable() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        UsuarioData otro = addUsuarioBD("otro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), otro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        not(containsString("/traspasar")),
                        not(containsString("Hacer responsable")))));
    }

    @Test
    public void adminVeBotonEnTodosLosMiembrosSiNoHayResponsable() throws Exception {
        // GIVEN
        UsuarioData admin = addAdminBD("admin@umh.es");
        UsuarioData miembro1 = addUsuarioBD("miembro1@umh.es");
        UsuarioData miembro2 = addUsuarioBD("miembro2@umh.es");
        EquipoData antiguo = equipoService.crearEquipo("Proyecto antiguo");
        equipoService.añadirUsuarioAEquipo(antiguo.getId(), miembro1.getId());
        equipoService.añadirUsuarioAEquipo(antiguo.getId(), miembro2.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + antiguo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Hacer responsable a miembro1@umh.es"),
                        containsString("Hacer responsable a miembro2@umh.es"))));
    }

    @Test
    public void paginaEquipoMuestraElNuevoResponsable() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/traspasar")
                .param("idUsuario", miembro.getId().toString()));

        // THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("esResponsable", false))
                .andExpect(content().string(allOf(
                        containsString("Responsable del equipo:"),
                        containsString("<span class=\"font-weight-bold\">miembro@umh.es</span>"),
                        not(containsString("Editar equipo")),
                        not(containsString("/traspasar")))));
    }

    @Test
    public void listadoEquiposMuestraSalirAlAntiguoResponsable() throws Exception {
        // GIVEN
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.traspasarResponsabilidad(equipo.getId(), miembro.getId());

        // WHEN, THEN
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());
        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("/equipos/" + equipo.getId() + "/salir"),
                        not(containsString("/equipos/" + equipo.getId() + "/editar")))));

        when(managerUserSession.usuarioLogeado()).thenReturn(miembro.getId());
        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        not(containsString("/equipos/" + equipo.getId() + "/salir")),
                        containsString("/equipos/" + equipo.getId() + "/editar"))));
    }

    @Test
    public void avisoDeConfirmacionSegunQuienLoVe() throws Exception {
        // GIVEN
        UsuarioData admin = addAdminBD("admin@umh.es");
        UsuarioData responsable = addUsuarioBD("resp@umh.es");
        UsuarioData miembro = addUsuarioBD("miembro@umh.es");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, responsable.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        // WHEN, THEN
        when(managerUserSession.usuarioLogeado()).thenReturn(responsable.getId());
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(content().string(allOf(
                        containsString("data-aviso=\"¿Seguro que quieres que miembro@umh.es sea el responsable del equipo?"),
                        containsString("Dejarás de poder gestionarlo."),
                        containsString("onsubmit=\"return confirm(this.dataset.aviso);\""))));

        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(content().string(allOf(
                        containsString("data-aviso=\"¿Seguro que quieres que miembro@umh.es sea el responsable del equipo?\""),
                        not(containsString("Dejarás de poder gestionarlo.")))));
    }
}

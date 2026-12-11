package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests web de editar el perfil y la foto de perfil (historia 024)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class PerfilWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @MockBean
    private ManagerUserSession managerUserSession;

    // Primeros bytes de un PNG, seguidos de unos bytes cualquiera
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    private UsuarioData addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ana@ua");
        usuario.setNombre("Ana");
        usuario.setPassword("123");
        usuario.setFechaNacimiento(java.sql.Date.valueOf("2004-09-02"));
        return usuarioService.registrar(usuario);
    }

    // La parte "foto" del formulario, con una imagen o vacía como la manda el navegador
    private MockMultipartFile foto(byte[] datos) {
        return new MockMultipartFile("foto", "foto.png", "image/png", datos);
    }

    private MockMultipartFile sinFoto() {
        return new MockMultipartFile("foto", "", "application/octet-stream", new byte[0]);
    }

    @Test
    public void cuentaTieneElBotonDeEditarPerfil() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/cuenta/editar")));
    }

    @Test
    public void formularioMuestraLosDatosActuales() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // nombre y fecha rellenos (la fecha en aaaa-mm-dd, como pide el campo date) y el correo solo de lectura
        this.mockMvc.perform(get("/cuenta/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Editar perfil"),
                        containsString("value=\"Ana\""),
                        containsString("value=\"2004-09-02\""),
                        containsString("value=\"ana@ua\""),
                        containsString("readonly"),
                        containsString("multipart/form-data"))));
    }

    @Test
    public void sinSesionElPerfilNoSePuedeEditar() throws Exception {
        // GIVEN
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        // WHEN, THEN
        this.mockMvc.perform(get("/cuenta/editar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto()).param("nombre", "Otro"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void guardarNombreYFechaDeNacimiento() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto())
                        .param("nombre", "Ana María")
                        .param("fechaNacimiento", "2000-05-17"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"));

        // THEN
        // cambian el nombre y la fecha, y el menú (que lee la sesión) pasa a mostrar el nombre nuevo
        UsuarioData deBD = usuarioService.findById(ana.getId());
        assertThat(deBD.getNombre()).isEqualTo("Ana María");
        assertThat(deBD.getFechaNacimiento()).isEqualTo(java.sql.Date.valueOf("2000-05-17"));
        verify(managerUserSession).logearUsuario(ana.getId(), "Ana María");
    }

    @Test
    public void dejarLaFechaVaciaLaQuita() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto())
                        .param("nombre", "Ana")
                        .param("fechaNacimiento", ""))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(usuarioService.findById(ana.getId()).getFechaNacimiento()).isNull();
    }

    @Test
    public void nombreVacioMuestraElErrorYConservaLoEscrito() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // se vuelve a mostrar el formulario con el error y la fecha que se había escrito
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto())
                        .param("nombre", "   ")
                        .param("fechaNacimiento", "2001-01-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("El nombre no puede estar vacío"),
                        containsString("value=\"2001-01-01\""))));
        assertThat(usuarioService.findById(ana.getId()).getNombre()).isEqualTo("Ana");
    }

    @Test
    public void fechaDeNacimientoFuturaMuestraElError() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto())
                        .param("nombre", "Ana")
                        .param("fechaNacimiento", "2999-01-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La fecha de nacimiento no puede ser futura")));
        assertThat(usuarioService.findById(ana.getId()).getFechaNacimiento())
                .isEqualTo(java.sql.Date.valueOf("2004-09-02"));
    }

    @Test
    public void subirUnaFotoYVerla() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(foto(PNG)).param("nombre", "Ana"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"));

        // THEN
        // la foto se sirve con su tipo de imagen
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/foto"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PNG));
        // y el formulario ya la muestra
        this.mockMvc.perform(get("/cuenta/editar"))
                .andExpect(content().string(allOf(
                        containsString("id=\"foto-actual\""),
                        containsString("/usuarios/" + ana.getId() + "/foto"),
                        containsString("Quitar mi foto"))));
    }

    @Test
    public void elNavegadorNoRedescargaLaFotoSiNoHaCambiado() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        usuarioService.guardarFoto(ana.getId(), PNG);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        MvcResult primera = this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/foto"))
                .andExpect(status().isOk())
                .andReturn();
        String etag = primera.getResponse().getHeader("ETag");

        // THEN
        // con el mismo ETag, el servidor contesta 304 sin enviar la imagen
        assertThat(etag).isNotNull();
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/foto").header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    public void unaFotoQueNoEsUnaImagenSeRechazaYNoCambiaNada() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(multipart("/cuenta/editar")
                        .file(new MockMultipartFile("foto", "virus.png", "image/png", "no soy una imagen".getBytes()))
                        .param("nombre", "Otro nombre"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La foto tiene que ser una imagen PNG, JPG, GIF o WebP")));
        // ni la foto ni el nombre se han guardado
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
        assertThat(usuarioService.findById(ana.getId()).getNombre()).isEqualTo("Ana");
    }

    @Test
    public void unaFotoDemasiadoGrandeSeRechaza() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());
        byte[] grande = new byte[UsuarioService.MAX_BYTES_FOTO + 1];
        System.arraycopy(PNG, 0, grande, 0, PNG.length);

        // WHEN, THEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(foto(grande)).param("nombre", "Ana"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La foto no puede pesar más de 1 MB")));
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
    }

    @Test
    public void guardarSinElegirFotoConservaLaQueHabia() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        usuarioService.guardarFoto(ana.getId(), PNG);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto()).param("nombre", "Ana María"))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(usuarioService.tieneFoto(ana.getId())).isTrue();
    }

    @Test
    public void quitarLaFoto() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        usuarioService.guardarFoto(ana.getId(), PNG);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto())
                        .param("nombre", "Ana")
                        .param("quitarFoto", "true"))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/foto"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void usuarioSinFotoDaNotFoundYSinSesionNoSeVeNinguna() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN, THEN
        // sin sesión no se ve ni la foto que existe
        when(managerUserSession.usuarioLogeado()).thenReturn(null);
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/foto"))
                .andExpect(status().isUnauthorized());
        // con sesión, una foto que no existe da 404
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());
        this.mockMvc.perform(get("/usuarios/99999/foto"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void cuentaMuestraLaFotoSiLaHay() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        usuarioService.guardarFoto(ana.getId(), PNG);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // en vez de la inicial, la cabecera de la cuenta lleva la imagen
        this.mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<img"),
                        containsString("/usuarios/" + ana.getId() + "/foto"))));
    }

    @Test
    public void cuentaSinFotoMuestraLaInicial() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/usuarios/" + ana.getId() + "/foto"))));
    }

    @Test
    public void elMenuMuestraLaFotoDelUsuarioLogeado() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN, THEN
        // el avatar del menú, en cualquier página, es la foto
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", ana.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(containsString("/usuarios/" + ana.getId() + "/foto")));
    }

    @Test
    public void elMenuSinFotoMuestraLaInicialDelNombre() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();

        // WHEN, THEN
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", ana.getId())
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(allOf(
                        containsString("class=\"avatar mr-2\""),
                        not(containsString("/usuarios/" + ana.getId() + "/foto")))));
    }


    @Test
    public void elCorreoNoSePuedeCambiarDesdeElFormulario() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(multipart("/cuenta/editar").file(sinFoto())
                        .param("nombre", "Ana")
                        .param("email", "otro@ua")
                        .param("admin", "true"))
                .andExpect(status().is3xxRedirection());

        // THEN
        UsuarioData deBD = usuarioService.findById(ana.getId());
        assertThat(deBD.getEmail()).isEqualTo("ana@ua");
        assertThat(deBD.isAdmin()).isFalse();
        this.mockMvc.perform(get("/cuenta")).andExpect(content().string(not(containsString("otro@ua"))));
    }
}
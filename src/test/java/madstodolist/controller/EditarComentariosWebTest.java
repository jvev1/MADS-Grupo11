package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.ComentarioData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.ComentarioService;
import madstodolist.service.EquipoService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class EditarComentariosWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private ComentarioService comentarioService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private UsuarioData ana;
    private UsuarioData luis;
    private UsuarioData pepe;
    private EquipoData equipo;
    private TareaData tarea;
    private String urlTarea;

    private UsuarioData addUsuarioBD(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    private String textoDeLongitud(int longitud) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < longitud; i++) sb.append('a');
        return sb.toString();
    }

    @BeforeEach
    public void crearDatos() {
        ana = addUsuarioBD("ana@umh.es", "Ana");
        luis = addUsuarioBD("luis@umh.es", "Luis");
        pepe = addUsuarioBD("pepe@umh.es", "Pepe");
        equipo = equipoService.crearEquipo("Proyecto 1", null, ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar la demo");
        urlTarea = "/equipos/" + equipo.getId() + "/tareas/" + tarea.getId();
    }

    @Test
    public void autorEditaSuComentario() throws Exception {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Me encargo yo mañana"))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("mensaje", "Comentario modificado"));

        // THEN
        ComentarioData comentarioBD = comentarioService.findById(comentario.getId());
        assertThat(comentarioBD.getTexto()).isEqualTo("Me encargo yo mañana");
        assertThat(comentarioBD.getFechaEdicion()).isNotNull();
    }

    @Test
    public void otroMiembroVeElTextoNuevo() throws Exception {
        // GIVEN luis edita su comentario
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Texto original");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                .param("texto", "Texto corregido"));

        // WHEN, THEN ana ve el texto nuevo y no el viejo
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Texto corregido"),
                        not(containsString("Texto original")))));
    }

    @Test
    public void otroMiembroNoPuedeEditarComentarioAjeno() throws Exception {
        // GIVEN un comentario de luis; ana (la responsable del equipo) intenta editarlo
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Cambiado por Ana"))
                .andExpect(status().isUnauthorized());

        ComentarioData comentarioBD = comentarioService.findById(comentario.getId());
        assertThat(comentarioBD.getTexto()).isEqualTo("De Luis");
        assertThat(comentarioBD.getFechaEdicion()).isNull();
    }

    @Test
    public void quienNoEsMiembroNoPuedeEditar() throws Exception {
        // GIVEN un comentario de luis y pepe, que no es miembro
        ComentarioData deLuis = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");
        when(managerUserSession.usuarioLogeado()).thenReturn(pepe.getId());

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + deLuis.getId() + "/editar")
                        .param("texto", "Cambiado por Pepe"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.findById(deLuis.getId()).getTexto()).isEqualTo("De Luis");
    }

    @Test
    public void autorQueYaNoEsMiembroNoPuedeEditar() throws Exception {
        // GIVEN pepe escribió un comentario cuando era miembro y después salió del equipo
        equipoService.añadirUsuarioAEquipo(equipo.getId(), pepe.getId());
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), pepe.getId(), "De Pepe");
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), pepe.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(pepe.getId());

        // WHEN, THEN ya no es miembro: 401 aunque sea el autor
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Cambiado"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("De Pepe");
    }

    @Test
    public void sinLoginNoSePuedeEditar() throws Exception {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Cambiado"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("De Luis");
    }

    @Test
    public void editarConTextoVacioODemasiadoLargoMuestraError() throws Exception {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());
        String urlEditar = urlTarea + "/comentarios/" + comentario.getId() + "/editar";

        // WHEN, THEN
        this.mockMvc.perform(post(urlEditar).param("texto", "   "))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("error", "El comentario no puede estar vacío"));
        this.mockMvc.perform(post(urlEditar))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("error", "El comentario no puede estar vacío"));
        this.mockMvc.perform(post(urlEditar).param("texto", textoDeLongitud(501)))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("error", "El comentario no puede tener más de 500 caracteres"));

        ComentarioData comentarioBD = comentarioService.findById(comentario.getId());
        assertThat(comentarioBD.getTexto()).isEqualTo("Yo me encargo");
        assertThat(comentarioBD.getFechaEdicion()).isNull();
    }

    @Test
    public void editarComentarioDeOtraTareaOInexistenteDevuelve404() throws Exception {
        // GIVEN un comentario de luis en otra tarea del mismo equipo
        TareaData otraTarea = tareaService.nuevaTareaEquipo(equipo.getId(), luis.getId(), "Otra tarea");
        ComentarioData comentario = comentarioService.nuevoComentario(otraTarea.getId(), luis.getId(), "Hola");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN usar la URL de la primera tarea con ese comentario da 404
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Cambiado"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(urlTarea + "/comentarios/9999/editar")
                        .param("texto", "Cambiado"))
                .andExpect(status().isNotFound());

        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Hola");
    }

    @Test
    public void editarEnTareaDeOtroEquipoDevuelve404() throws Exception {
        // GIVEN luis comenta una tarea de otro equipo del que también es miembro
        EquipoData otroEquipo = equipoService.crearEquipo("Proyecto 2", null, pepe.getId());
        equipoService.añadirUsuarioAEquipo(otroEquipo.getId(), luis.getId());
        TareaData tareaOtroEquipo = tareaService.nuevaTareaEquipo(otroEquipo.getId(), pepe.getId(), "Ajena");
        ComentarioData comentario = comentarioService.nuevoComentario(tareaOtroEquipo.getId(), luis.getId(), "Hola");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN la tarea no es del equipo de la URL
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tareaOtroEquipo.getId()
                        + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Cambiado"))
                .andExpect(status().isNotFound());

        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Hola");
    }

    @Test
    public void formularioDeEditarSoloEnLosComentariosPropios() throws Exception {
        // GIVEN un comentario de luis y otro de ana
        ComentarioData deLuis = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");
        ComentarioData deAna = comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "De Ana");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN luis solo puede editar el suyo
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("action=\"" + urlTarea + "/comentarios/" + deLuis.getId() + "/editar\""),
                        not(containsString("action=\"" + urlTarea + "/comentarios/" + deAna.getId() + "/editar\"")))));
    }

    @Test
    public void formularioDeEditarVieneRellenoConElTextoActual() throws Exception {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Texto a corregir");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"editar-" + comentario.getId() + "\""),
                        containsString("maxlength=\"500\""),
                        containsString(">Texto a corregir</textarea>"))));
    }

    @Test
    public void comentarioEditadoMuestraLaMarcaYElNoEditadoNo() throws Exception {
        // GIVEN dos comentarios; luis edita el suyo
        ComentarioData deLuis = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "De Ana");
        String fechaOriginal = comentarioService.findById(deLuis.getId()).getFecha()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        comentarioService.modificarComentario(deLuis.getId(), luis.getId(), "De Luis, corregido");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        String html = this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // THEN solo hay una marca, en el comentario de luis, que conserva su fecha y su sitio
        assertThat(html.split("\\(editado\\)", -1)).hasSize(2);
        int posLuis = html.indexOf("id=\"comentario-" + deLuis.getId() + "\"");
        int posMarca = html.indexOf("(editado)");
        int posAna = html.indexOf("De Ana");
        assertThat(posLuis).isLessThan(posMarca);
        assertThat(posMarca).isLessThan(posAna);
        assertThat(html).contains(fechaOriginal);
        assertThat(html).contains("title=\"Editado el ");
    }

    @Test
    public void guardarSinCambiosNoMuestraLaMarca() throws Exception {
        // GIVEN luis guarda su comentario sin cambiar el texto
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Yo me encargo"))
                .andExpect(redirectedUrl(urlTarea));

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("(editado)"))));
    }

    @Test
    public void textoEditadoConHtmlSeMuestraEscapado() throws Exception {
        // GIVEN luis edita su comentario con etiquetas HTML
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Hola");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/editar")
                .param("texto", "<script>alert('hola')</script>"));

        // WHEN, THEN se muestra escapado, también dentro del formulario de editar
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("&lt;script&gt;"),
                        not(containsString("<script>alert")))));
    }
}

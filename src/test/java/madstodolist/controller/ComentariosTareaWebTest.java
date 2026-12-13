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
import static org.hamcrest.Matchers.hasSize;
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
public class ComentariosTareaWebTest {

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
    public void miembroAñadeComentario() throws Exception {
        // GIVEN
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios")
                        .param("texto", "Yo me encargo"))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("mensaje", "Comentario añadido"));

        assertThat(comentarioService.comentariosTarea(tarea.getId()))
                .extracting(ComentarioData::getTexto).containsExactly("Yo me encargo");
    }

    @Test
    public void otroMiembroVeElComentarioConAutorYFecha() throws Exception {
        // GIVEN luis ha comentado; entra ana
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(model().attribute("comentarios", hasSize(1)))
                .andExpect(content().string(allOf(
                        containsString("Preparar la demo"),
                        containsString("Yo me encargo"),
                        containsString("Luis"))));
    }

    @Test
    public void quienNoEsMiembroNoPuedeVerNiComentar() throws Exception {
        // GIVEN
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Comentario interno");
        when(managerUserSession.usuarioLogeado()).thenReturn(pepe.getId());

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post(urlTarea + "/comentarios")
                        .param("texto", "Hola"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.comentariosTarea(tarea.getId())).hasSize(1);
    }

    @Test
    public void sinLoginNoSePuedeVerNiComentar() throws Exception {
        // GIVEN
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post(urlTarea + "/comentarios")
                        .param("texto", "Hola"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.comentariosTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void comentarioVacioODemasiadoLargoMuestraError() throws Exception {
        // GIVEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios")
                        .param("texto", "   "))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attributeExists("error"));
        this.mockMvc.perform(post(urlTarea + "/comentarios"))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attributeExists("error"));
        this.mockMvc.perform(post(urlTarea + "/comentarios")
                        .param("texto", textoDeLongitud(501)))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("error", "El comentario no puede tener más de 500 caracteres"));

        assertThat(comentarioService.comentariosTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void autorBorraSuComentario() throws Exception {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Me equivoqué");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/borrar"))
                .andExpect(redirectedUrl(urlTarea))
                .andExpect(flash().attribute("mensaje", "Comentario borrado"));

        assertThat(comentarioService.findById(comentario.getId())).isNull();
    }

    @Test
    public void otroMiembroNoPuedeBorrarComentarioAjeno() throws Exception {
        // GIVEN un comentario de luis; ana (la responsable del equipo) intenta borrarlo
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/borrar"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.findById(comentario.getId())).isNotNull();
    }

    @Test
    public void quienNoEsMiembroNoPuedeBorrar() throws Exception {
        // GIVEN pepe escribió un comentario cuando era miembro y después salió del equipo
        equipoService.añadirUsuarioAEquipo(equipo.getId(), pepe.getId());
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), pepe.getId(), "De Pepe");
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), pepe.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(pepe.getId());

        // WHEN, THEN ya no es miembro: 401 aunque sea el autor
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/borrar"))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioService.findById(comentario.getId())).isNotNull();
    }

    @Test
    public void tareaDeOtroEquipoOPersonalDevuelve404() throws Exception {
        // GIVEN una tarea de otro equipo y una tarea personal de ana
        EquipoData otroEquipo = equipoService.crearEquipo("Proyecto 2", null, pepe.getId());
        TareaData tareaOtroEquipo = tareaService.nuevaTareaEquipo(otroEquipo.getId(), pepe.getId(), "Ajena");
        TareaData personal = tareaService.nuevaTareaUsuario(ana.getId(), "Personal");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        String base = "/equipos/" + equipo.getId() + "/tareas/";
        this.mockMvc.perform(get(base + tareaOtroEquipo.getId()))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(base + personal.getId()))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(base + personal.getId() + "/comentarios")
                        .param("texto", "Hola"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(base + "9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void borrarComentarioDeOtraTareaOInexistenteDevuelve404() throws Exception {
        // GIVEN un comentario de luis en otra tarea del mismo equipo
        TareaData otraTarea = tareaService.nuevaTareaEquipo(equipo.getId(), luis.getId(), "Otra tarea");
        ComentarioData comentario = comentarioService.nuevoComentario(otraTarea.getId(), luis.getId(), "Hola");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN usar la URL de la primera tarea con ese comentario da 404
        this.mockMvc.perform(post(urlTarea + "/comentarios/" + comentario.getId() + "/borrar"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(urlTarea + "/comentarios/9999/borrar"))
                .andExpect(status().isNotFound());

        assertThat(comentarioService.findById(comentario.getId())).isNotNull();
    }

    @Test
    public void elTextoDelComentarioNoSeInterpretaComoHtml() throws Exception {
        // GIVEN un comentario con etiquetas HTML
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "<script>alert('hola')</script>");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN se muestra escapado
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("&lt;script&gt;"),
                        not(containsString("<script>alert")))));
    }

    // Tests de las vistas

    @Test
    public void detalleMuestraAutorFechaYBorrarSoloEnLosPropios() throws Exception {
        // GIVEN un comentario de ana y otro de luis; entra luis
        ComentarioData deAna = comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Comentario de Ana");
        ComentarioData deLuis = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Comentario de Luis");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());
        String fecha = deAna.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Comentario de Ana"),
                        containsString("Comentario de Luis"),
                        containsString(">Ana</span>"),
                        containsString(fecha),
                        containsString("action=\"" + urlTarea + "/comentarios/" + deLuis.getId() + "/borrar\""),
                        not(containsString("action=\"" + urlTarea + "/comentarios/" + deAna.getId() + "/borrar\"")),
                        containsString("action=\"" + urlTarea + "/comentarios\""),
                        containsString("maxlength=\"500\""))));
    }

    @Test
    public void detalleSinComentariosLoIndica() throws Exception {
        // GIVEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Todavía no hay comentarios"),
                        not(containsString("/borrar")))));
    }

    @Test
    public void detalleMuestraEmailSiElAutorNoTieneNombre() throws Exception {
        // GIVEN un miembro sin nombre que comenta
        UsuarioData sinNombre = addUsuarioBD("sinnombre@umh.es", null);
        equipoService.añadirUsuarioAEquipo(equipo.getId(), sinNombre.getId());
        comentarioService.nuevoComentario(tarea.getId(), sinNombre.getId(), "Hola");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get(urlTarea))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">sinnombre@umh.es</span>")));
    }

    @Test
    public void paginaDelEquipoYTableroEnlazanAlDetalleConElNumeroDeComentarios() throws Exception {
        // GIVEN una tarea con dos comentarios y otra sin ninguno
        TareaData sinComentarios = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Sin comentarios");
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Uno");
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Dos");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());
        String urlSinComentarios = "/equipos/" + equipo.getId() + "/tareas/" + sinComentarios.getId();

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("numComentarios", org.hamcrest.Matchers.hasEntry(tarea.getId(), 2L)))
                .andExpect(content().string(allOf(
                        containsString("href=\"" + urlTarea + "\""),
                        containsString("href=\"" + urlSinComentarios + "\""),
                        containsString("title=\"2 comentarios\""))));
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/tablero"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("href=\"" + urlTarea + "\""),
                        containsString("title=\"2 comentarios\""))));
    }
}

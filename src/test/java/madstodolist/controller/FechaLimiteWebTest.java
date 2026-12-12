package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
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

// Tests web de la fecha límite de las tareas personales (historia 022)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class FechaLimiteWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private UsuarioData addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    @Test
    public void formularioNuevaTareaTieneCampoFecha() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        // el formulario incluye un campo de tipo fecha
        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("name=\"fechaLimite\""),
                        containsString("type=\"date\""))));
    }

    @Test
    public void crearTareaConFechaLimite() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN
        // enviamos el formulario con una fecha en formato ISO, que es lo que manda <input type="date">
        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/tareas/nueva")
                        .param("titulo", "Entregar práctica")
                        .param("fechaLimite", "2099-01-15"))
                .andExpect(status().is3xxRedirection());

        // THEN
        // la tarea queda guardada con su fecha y el listado la muestra
        TareaData tarea = tareaService.allTareasUsuario(usuario.getId()).get(0);
        assertThat(tarea.getFechaLimite()).isEqualTo(LocalDate.of(2099, 1, 15));

        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Entregar práctica"),
                        containsString("15/01/2099"))));
    }

    @Test
    public void crearTareaSinFechaLimite() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN
        // el campo de fecha llega vacío, como cuando el usuario no rellena nada
        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/tareas/nueva")
                        .param("titulo", "Sin prisa")
                        .param("fechaLimite", ""))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(tareaService.allTareasUsuario(usuario.getId()).get(0).getFechaLimite()).isNull();
    }

    @Test
    public void formularioEditarMuestraLaFechaActual() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Entregar práctica");
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.of(2099, 1, 15));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        // el campo de fecha sale relleno con la fecha en formato ISO
        this.mockMvc.perform(get("/tareas/" + tarea.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2099-01-15\"")));
    }

    @Test
    public void editarTareaCambiaLaFechaLimite() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Entregar práctica");
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.of(2099, 1, 15));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Entregar práctica")
                        .param("fechaLimite", "2099-02-20"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuario.getId() + "/tareas"));

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isEqualTo(LocalDate.of(2099, 2, 20));
    }

    @Test
    public void editarTareaConFechaVaciaLaQuita() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Entregar práctica");
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.of(2099, 1, 15));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Entregar práctica")
                        .param("fechaLimite", ""))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isNull();
    }

    @Test
    public void fechaIncorrectaDevuelveError400() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        // un valor que no es una fecha no llega a guardarse
        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/tareas/nueva")
                        .param("titulo", "Entregar práctica")
                        .param("fechaLimite", "no-es-una-fecha"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void listadoMarcaLasTareasVencidas() throws Exception {
        // GIVEN
        // una tarea con la fecha ya pasada y otra con fecha lejana
        UsuarioData usuario = addUsuarioBD();
        TareaData vencida = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea atrasada");
        tareaService.establecerFechaLimite(vencida.getId(), LocalDate.of(2020, 3, 5));
        TareaData enPlazo = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea con tiempo");
        tareaService.establecerFechaLimite(enPlazo.getId(), LocalDate.of(2099, 1, 15));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        // el listado enseña las dos fechas y la vencida lleva su etiqueta
        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("05/03/2020"),
                        containsString("15/01/2099"),
                        containsString("title=\"Vencida\""),
                        containsString("title=\"En plazo\""))));
    }

    @Test
    public void tareaSinFechaNoMuestraEtiquetaDeFecha() throws Exception {
        // GIVEN
        UsuarioData usuario = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuario.getId(), "Sin fecha");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Sin fecha"),
                        not(containsString("badge-fecha")))));
    }
}
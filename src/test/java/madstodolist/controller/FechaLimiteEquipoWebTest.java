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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests web de la fecha límite de las tareas de equipo (historia 022)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class FechaLimiteEquipoWebTest {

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
    public void miembroCreaTareaDeEquipoConFechaLimite() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/nueva")
                        .param("titulo", "Preparar demo")
                        .param("fechaLimite", "2099-01-15"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()));

        // THEN
        // la tarea tiene su fecha y la página del equipo la muestra
        TareaData tarea = tareaService.tareasEquipo(equipo.getId()).get(0);
        assertThat(tarea.getFechaLimite()).isEqualTo(LocalDate.of(2099, 1, 15));
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(content().string(containsString("value=\"2099-01-15\"")));
    }

    @Test
    public void miembroCambiaYQuitaLaFechaLimite() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());
        String url = "/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/fecha";

        // WHEN
        // ponemos una fecha
        this.mockMvc.perform(post(url).param("fechaLimite", "2099-03-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()));

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isEqualTo(LocalDate.of(2099, 3, 1));

        // WHEN
        // y ahora la quitamos enviando el campo vacío
        this.mockMvc.perform(post(url).param("fechaLimite", ""))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isNull();
    }

    @Test
    public void noMiembroNoPuedeCambiarLaFechaLimite() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        // Luis no es miembro: 401 y la tarea no cambia
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/fecha")
                        .param("fechaLimite", "2099-03-01"))
                .andExpect(status().isUnauthorized());
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isNull();
    }

    @Test
    public void tableroMuestraLaFechaLimiteDeLasTarjetas() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.of(2020, 3, 5));
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // la tarjeta del tablero enseña la fecha y la marca como vencida
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/tablero"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("05/03/2020"),
                        containsString("title=\"Vencida\""))));
    }
}
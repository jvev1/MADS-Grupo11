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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de las tareas de equipo (historia 011)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareasEquipoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TareaService tareaService;

    // Moqueamos la sesión para decidir qué usuario está logeado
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
    public void miembroVeLasTareasDelEquipo() throws Exception {
        // GIVEN
        // Un equipo con una tarea y un miembro logeado
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // la página del equipo muestra sus tareas
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tareas del equipo"),
                        containsString("Preparar demo"))));
    }

    @Test
    public void noMiembroNoVeLasTareasDelEquipo() throws Exception {
        // GIVEN
        // Un equipo con una tarea y un usuario logeado que no es miembro
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        // ve el aviso para unirse, pero no las tareas
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Únete al equipo para ver y crear sus tareas"),
                        not(containsString("Preparar demo")))));
    }

    @Test
    public void miembroCreaTareaEnEquipo() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // el POST redirige a la página del equipo y la tarea queda guardada
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/nueva")
                        .param("titulo", "Preparar demo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()));

        assertThat(tareaService.tareasEquipo(equipo.getId()))
                .extracting(TareaData::getTitulo)
                .containsExactly("Preparar demo");
    }

    @Test
    public void noMiembroNoPuedeCrearTarea() throws Exception {
        // GIVEN
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        // aunque se envíe el formulario a mano, recibe un 401
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/nueva")
                        .param("titulo", "Preparar demo"))
                .andExpect(status().isUnauthorized());

        assertThat(tareaService.tareasEquipo(equipo.getId())).isEmpty();
    }
}
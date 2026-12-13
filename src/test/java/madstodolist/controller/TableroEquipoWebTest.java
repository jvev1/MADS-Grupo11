package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.EstadoTarea;
import madstodolist.service.EquipoService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web del tablero Kanban del equipo (historia 014)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TableroEquipoWebTest {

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

    private String urlEstado(Long idEquipo, Long idTarea) {
        return "/api/equipos/" + idEquipo + "/tareas/" + idTarea + "/estado";
    }

    @Test
    public void miembroVeElTablero() throws Exception {
        // GIVEN
        // Un equipo con una tarea y un miembro logeado
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // el tablero muestra las 3 columnas y la tarea
        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/tablero"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tablero del equipo Proyecto A"),
                        containsString("Pendiente"),
                        containsString("En curso"),
                        containsString("Hecha"),
                        containsString("Preparar demo"))));
    }

    @Test
    public void noMiembroNoVeElTablero() throws Exception {
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        this.mockMvc.perform(get("/equipos/" + equipo.getId() + "/tablero"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void patchCambiaElEstadoYDevuelveElProgreso() throws Exception {
        // GIVEN
        // Un equipo con 2 tareas pendientes
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData t1 = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Tarea 1");
        tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Tarea 2");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // el PATCH guarda el estado y la respuesta JSON trae el progreso ya actualizado
        this.mockMvc.perform(patch(urlEstado(equipo.getId(), t1.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"HECHA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hechas").value(1))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.porcentaje").value(50));

        assertThat(tareaService.findById(t1.getId()).getEstado()).isEqualTo(EstadoTarea.HECHA);
    }

    @Test
    public void patchDeNoMiembroDevuelve401() throws Exception {
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        this.mockMvc.perform(patch(urlEstado(equipo.getId(), tarea.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"HECHA\"}"))
                .andExpect(status().isUnauthorized());

        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.PENDIENTE);
    }

    @Test
    public void patchDeTareaDeOtroEquipoDevuelve404() throws Exception {
        // GIVEN
        // Ana es miembro del equipo A; la tarea es del equipo B
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipoA = equipoService.crearEquipo("Proyecto A");
        EquipoData equipoB = equipoService.crearEquipo("Proyecto B");
        equipoService.añadirUsuarioAEquipo(equipoA.getId(), ana.getId());
        equipoService.añadirUsuarioAEquipo(equipoB.getId(), luis.getId());
        TareaData tareaB = tareaService.nuevaTareaEquipo(equipoB.getId(), luis.getId(), "Tarea de B");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // usar la URL de su equipo con el id de una tarea de otro equipo → 404
        this.mockMvc.perform(patch(urlEstado(equipoA.getId(), tareaB.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"HECHA\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void patchConEstadoNoValidoDevuelve400() throws Exception {
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // Un estado que no existe en el enum → 400 Bad Request
        this.mockMvc.perform(patch(urlEstado(equipo.getId(), tarea.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"INVENTADO\"}"))
                .andExpect(status().isBadRequest());
    }
}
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


    // ---- Historia 012: asignar tareas del equipo ----

    @Test
    public void miembroAsignaResponsable() throws Exception {
        // GIVEN
        // Un equipo con Ana y Luis y una tarea, con Ana logeada
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // Ana asigna la tarea a Luis y se vuelve a la página del equipo
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/responsable")
                        .param("responsableId", luis.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()));

        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isEqualTo(luis.getId());
    }

    @Test
    public void responsableVeLaTareaEnMisTareas() throws Exception {
        // GIVEN
        // Una tarea del equipo asignada a Ana, con Ana logeada
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        tareaService.asignarResponsable(tarea.getId(), ana.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // en "Mis tareas" aparece el apartado con la tarea y el nombre del equipo
        this.mockMvc.perform(get("/usuarios/" + ana.getId() + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Asignadas a mí"),
                        containsString("Preparar demo"),
                        containsString("Proyecto A"))));
    }

    @Test
    public void quitarResponsableDesdeLaWeb() throws Exception {
        // GIVEN
        // Una tarea asignada a Ana
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        tareaService.asignarResponsable(tarea.getId(), ana.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN
        // se envía "Sin asignar" (valor vacío)
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/responsable")
                        .param("responsableId", ""))
                .andExpect(status().is3xxRedirection());

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();
    }

    @Test
    public void noMiembroNoPuedeAsignar() throws Exception {
        // GIVEN
        // Luis no es miembro del equipo y está logeado
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        // recibe un 401 y la tarea sigue sin responsable
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/responsable")
                        .param("responsableId", luis.getId().toString()))
                .andExpect(status().isUnauthorized());

        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();
    }

    @Test
    public void noSePuedeAsignarTareaDeOtroEquipo() throws Exception {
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
        // usando la URL de su equipo con el id de una tarea de otro equipo → 404
        this.mockMvc.perform(post("/equipos/" + equipoA.getId() + "/tareas/" + tareaB.getId() + "/responsable")
                        .param("responsableId", ana.getId().toString()))
                .andExpect(status().isNotFound());
    }



    // ---- Historia 013: estado y progreso de las tareas del equipo ----

    @Test
    public void miembroCambiaEstado() throws Exception {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        // el POST guarda el estado y vuelve a la página del equipo
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/estado")
                        .param("estado", "HECHA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + equipo.getId()));

        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.HECHA);
    }

    @Test
    public void noMiembroNoPuedeCambiarEstado() throws Exception {
        // GIVEN
        // Luis no es miembro del equipo
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(luis.getId());

        // WHEN, THEN
        // recibe un 401 y el estado no cambia
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/estado")
                        .param("estado", "HECHA"))
                .andExpect(status().isUnauthorized());

        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.PENDIENTE);
    }

    @Test
    public void estadoNoValidoDevuelve400() throws Exception {
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar demo");
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // Un estado que no existe en el enum → 400 Bad Request
        this.mockMvc.perform(post("/equipos/" + equipo.getId() + "/tareas/" + tarea.getId() + "/estado")
                        .param("estado", "INVENTADO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void paginaEquipoMuestraElProgreso() throws Exception {
        // GIVEN
        // 2 tareas, 1 hecha
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData t1 = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Tarea 1");
        tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Tarea 2");
        tareaService.cambiarEstado(t1.getId(), EstadoTarea.HECHA);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        // WHEN, THEN
        this.mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("1 de 2 tareas hechas (50 %)"),
                        containsString("Hecha"),
                        containsString("Pendiente"))));
    }

    @Test
    public void listadoEquiposMuestraElProgreso() throws Exception {
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData t1 = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Tarea 1");
        tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Tarea 2");
        tareaService.cambiarEstado(t1.getId(), EstadoTarea.HECHA);
        when(managerUserSession.usuarioLogeado()).thenReturn(ana.getId());

        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Progreso"),
                        containsString("50 %"))));
    }
}
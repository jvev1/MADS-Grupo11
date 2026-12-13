package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.ProgresoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.EstadoTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de servicio de las tareas de equipo (historia 011)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaEquipoServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario en la BD de test y devuelve su id
    private Long addUsuarioBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void miembroCreaTareaEnEquipo() {
        // GIVEN
        // Un equipo con un miembro
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);

        // WHEN
        // el miembro crea una tarea en el equipo
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");

        // THEN
        // la tarea pertenece al equipo y aparece en sus tareas
        assertThat(tarea.getEquipoId()).isEqualTo(equipo.getId());
        assertThat(tareaService.tareasEquipo(equipo.getId()))
                .extracting(TareaData::getTitulo)
                .containsExactly("Preparar demo");
    }

    @Test
    public void noMiembroNoPuedeCrearTareaEnEquipo() {
        // GIVEN
        // Un usuario que no pertenece al equipo
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");

        // WHEN, THEN
        // no puede crear tareas en el equipo
        assertThatThrownBy(() -> tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void tituloVacioLanzaExcepcion() {
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);

        assertThatThrownBy(() -> tareaService.nuevaTareaEquipo(equipo.getId(), ana, "  "))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void tareasDeEquipoNoSalenEnTareasPersonales() {
        // GIVEN
        // Un usuario con una tarea personal y otra de su equipo
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        tareaService.nuevaTareaUsuario(ana, "Personal");
        tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Del equipo");

        // WHEN, THEN
        // cada tarea sale solo en su sitio
        assertThat(tareaService.allTareasUsuario(ana))
                .extracting(TareaData::getTitulo)
                .containsExactly("Personal");
        assertThat(tareaService.tareasEquipo(equipo.getId()))
                .extracting(TareaData::getTitulo)
                .containsExactly("Del equipo");
    }

    @Test
    public void borrarEquipoBorraSusTareas() {
        // GIVEN
        // Un equipo con una tarea
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Del equipo");

        // WHEN
        equipoService.borrarEquipo(equipo.getId());

        // THEN
        // la tarea ya no existe en la BD
        assertThat(tareaService.findById(tarea.getId())).isNull();
    }

    @Test
    public void esMiembroDevuelveSiPertenece() {
        Long ana = addUsuarioBD("ana@ua");
        Long luis = addUsuarioBD("luis@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);

        assertThat(equipoService.esMiembro(equipo.getId(), ana)).isTrue();
        assertThat(equipoService.esMiembro(equipo.getId(), luis)).isFalse();
    }

    // ---- Historia 012: asignar tareas del equipo ----

    @Test
    public void asignarResponsableMiembro() {
        // GIVEN
        // Un equipo con dos miembros y una tarea
        Long ana = addUsuarioBD("ana@ua");
        Long luis = addUsuarioBD("luis@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");

        // WHEN
        // se asigna la tarea a Luis
        tareaService.asignarResponsable(tarea.getId(), luis);

        // THEN
        // Luis es el responsable y la tiene en sus tareas asignadas
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isEqualTo(luis);
        assertThat(tareaService.tareasAsignadas(luis))
                .extracting(TareaData::getTitulo)
                .containsExactly("Preparar demo");
    }

    @Test
    public void noSePuedeAsignarANoMiembro() {
        // GIVEN
        // Luis no pertenece al equipo
        Long ana = addUsuarioBD("ana@ua");
        Long luis = addUsuarioBD("luis@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");

        // WHEN, THEN
        assertThatThrownBy(() -> tareaService.asignarResponsable(tarea.getId(), luis))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void noSePuedeAsignarTareaPersonal() {
        // GIVEN
        // Una tarea personal (sin equipo)
        Long ana = addUsuarioBD("ana@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(ana, "Personal");

        // WHEN, THEN
        assertThatThrownBy(() -> tareaService.asignarResponsable(tarea.getId(), ana))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void quitarResponsable() {
        // GIVEN
        // Una tarea asignada
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");
        tareaService.asignarResponsable(tarea.getId(), ana);

        // WHEN
        // se quita el responsable
        tareaService.asignarResponsable(tarea.getId(), null);

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();
        assertThat(tareaService.tareasAsignadas(ana)).isEmpty();
    }

    @Test
    public void salirDelEquipoDesasignaSusTareas() {
        // GIVEN
        // Luis es responsable de una tarea del equipo
        Long ana = addUsuarioBD("ana@ua");
        Long luis = addUsuarioBD("luis@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");
        tareaService.asignarResponsable(tarea.getId(), luis);

        // WHEN
        // Luis sale del equipo
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), luis);

        // THEN
        // la tarea queda sin asignar
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();
        assertThat(tareaService.tareasAsignadas(luis)).isEmpty();
    }



    // ---- Historia 013: estado y progreso de las tareas del equipo ----

    @Test
    public void tareaNuevaDelEquipoEmpiezaPendiente() {
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);

        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");

        assertThat(tarea.getEstado()).isEqualTo(EstadoTarea.PENDIENTE);
    }

    @Test
    public void cambiarEstadoDeTareaDeEquipo() {
        // GIVEN
        // Una tarea del equipo recién creada (pendiente)
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Preparar demo");

        // WHEN
        tareaService.cambiarEstado(tarea.getId(), EstadoTarea.EN_CURSO);

        // THEN
        // el cambio queda guardado en la BD
        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.EN_CURSO);
    }

    @Test
    public void noSePuedeCambiarEstadoDeTareaPersonal() {
        Long ana = addUsuarioBD("ana@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(ana, "Personal");

        assertThatThrownBy(() -> tareaService.cambiarEstado(tarea.getId(), EstadoTarea.HECHA))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void progresoEquipoCuentaLasTareasHechas() {
        // GIVEN
        // 4 tareas: 1 hecha, 1 en curso y 2 pendientes
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        TareaData t1 = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Tarea 1");
        TareaData t2 = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Tarea 2");
        tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Tarea 3");
        tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Tarea 4");
        tareaService.cambiarEstado(t1.getId(), EstadoTarea.HECHA);
        tareaService.cambiarEstado(t2.getId(), EstadoTarea.EN_CURSO);

        // WHEN
        ProgresoData progreso = tareaService.progresoEquipo(equipo.getId());

        // THEN
        // solo cuentan las hechas: 1 de 4 = 25 %
        assertThat(progreso.getHechas()).isEqualTo(1);
        assertThat(progreso.getTotal()).isEqualTo(4);
        assertThat(progreso.getPorcentaje()).isEqualTo(25);
    }

    @Test
    public void progresoEquipoSinTareasEsCero() {
        // Un equipo sin tareas no debe dividir entre cero
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");

        ProgresoData progreso = tareaService.progresoEquipo(equipo.getId());

        assertThat(progreso.getTotal()).isEqualTo(0);
        assertThat(progreso.getPorcentaje()).isEqualTo(0);
    }



    // ---- Historia 014: tablero Kanban del equipo ----

    @Test
    public void tareasEquipoPorEstadoAgrupaEnLasTresColumnas() {
        // GIVEN
        // 3 tareas: 1 pendiente y 2 hechas (ninguna en curso)
        Long ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana);
        tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Pendiente 1");
        TareaData t2 = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Hecha 1");
        TareaData t3 = tareaService.nuevaTareaEquipo(equipo.getId(), ana, "Hecha 2");
        tareaService.cambiarEstado(t2.getId(), EstadoTarea.HECHA);
        tareaService.cambiarEstado(t3.getId(), EstadoTarea.HECHA);

        // WHEN
        Map<EstadoTarea, List<TareaData>> columnas = tareaService.tareasEquipoPorEstado(equipo.getId());

        // THEN
        // salen las 3 columnas en orden, también la vacía, y cada tarea en la suya
        assertThat(columnas.keySet())
                .containsExactly(EstadoTarea.PENDIENTE, EstadoTarea.EN_CURSO, EstadoTarea.HECHA);
        assertThat(columnas.get(EstadoTarea.PENDIENTE))
                .extracting(TareaData::getTitulo)
                .containsExactly("Pendiente 1");
        assertThat(columnas.get(EstadoTarea.EN_CURSO)).isEmpty();
        assertThat(columnas.get(EstadoTarea.HECHA))
                .extracting(TareaData::getTitulo)
                .containsExactly("Hecha 1", "Hecha 2");
    }
}
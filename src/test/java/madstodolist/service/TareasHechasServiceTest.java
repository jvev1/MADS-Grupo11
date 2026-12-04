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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de servicio de la historia 020 Marcar tareas como hechas y barra de progreso (issue #36).
// Reutiliza el campo estado de la historia 013: cambiarHecha alterna una tarea personal
// entre PENDIENTE y HECHA, y progresoUsuario cuenta las tareas personales y las de equipo asignadas
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class TareasHechasServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    EquipoService equipoService;

    // Registra un usuario con el email indicado y devuelve su id
    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void cambiarHechaMarcaYDesmarcaLaTarea() {
        Long anaId = addUsuario("ana@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(anaId, "Hacer la compra");
        assertThat(tarea.getEstado()).isEqualTo(EstadoTarea.PENDIENTE);

        // WHEN la marcamos, THEN queda hecha
        tareaService.cambiarHecha(tarea.getId());
        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.HECHA);

        // WHEN la desmarcamos, THEN vuelve a pendiente
        tareaService.cambiarHecha(tarea.getId());
        assertThat(tareaService.findById(tarea.getId()).getEstado()).isEqualTo(EstadoTarea.PENDIENTE);
    }

    @Test
    public void lasTareasDeEquipoNoSeMarcanConLaCasilla() {
        // Las tareas de equipo cambian de estado en el tablero (historia 013), no aquí
        Long anaId = addUsuario("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto MADS");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), anaId);
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), anaId, "Preparar la demo");

        assertThatThrownBy(() -> tareaService.cambiarHecha(tarea.getId()))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void progresoCuentaLasHechasSobreElTotal() {
        // GIVEN 4 tareas personales, 1 hecha
        Long anaId = addUsuario("ana@ua");
        TareaData hecha = tareaService.nuevaTareaUsuario(anaId, "Tarea 1");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 2");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 3");
        tareaService.nuevaTareaUsuario(anaId, "Tarea 4");
        tareaService.cambiarHecha(hecha.getId());

        // THEN 1 de 4, un 25 %
        ProgresoData progreso = tareaService.progresoUsuario(anaId);
        assertThat(progreso.getHechas()).isEqualTo(1);
        assertThat(progreso.getTotal()).isEqualTo(4);
        assertThat(progreso.getPorcentaje()).isEqualTo(25);
    }

    @Test
    public void progresoSinTareasEsCero() {
        Long anaId = addUsuario("ana@ua");

        ProgresoData progreso = tareaService.progresoUsuario(anaId);
        assertThat(progreso.getTotal()).isEqualTo(0);
        assertThat(progreso.getPorcentaje()).isEqualTo(0);
    }

    @Test
    public void progresoIncluyeLasTareasDeEquipoAsignadasAlUsuario() {
        // GIVEN Ana con una tarea personal pendiente y dos tareas de equipo:
        // una asignada a ella y hecha en el tablero, y otra sin asignar
        Long anaId = addUsuario("ana@ua");
        tareaService.nuevaTareaUsuario(anaId, "Personal");
        EquipoData equipo = equipoService.crearEquipo("Proyecto MADS");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), anaId);
        TareaData asignada = tareaService.nuevaTareaEquipo(equipo.getId(), anaId, "Asignada a Ana");
        tareaService.asignarResponsable(asignada.getId(), anaId);
        tareaService.cambiarEstado(asignada.getId(), EstadoTarea.HECHA);
        tareaService.nuevaTareaEquipo(equipo.getId(), anaId, "Sin asignar");

        // THEN cuentan la personal y la asignada: 1 de 2
        ProgresoData progreso = tareaService.progresoUsuario(anaId);
        assertThat(progreso.getHechas()).isEqualTo(1);
        assertThat(progreso.getTotal()).isEqualTo(2);
    }
}

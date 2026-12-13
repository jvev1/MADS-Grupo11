package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.PlazoTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Tests del servicio para la fecha límite de las tareas (historia 022)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class FechaLimiteServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    TareaService tareaService;

    private UsuarioData addUsuarioBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    @Test
    public void unaTareaNuevaNoTieneFechaLimite() {
        // GIVEN, WHEN
        UsuarioData usuario = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");

        // THEN
        assertThat(tarea.getFechaLimite()).isNull();
        assertThat(tarea.getPlazo()).isEqualTo(PlazoTarea.SIN_FECHA);
    }

    @Test
    public void establecerFechaLimite() {
        // GIVEN
        UsuarioData usuario = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");
        LocalDate fecha = LocalDate.now().plusDays(3);

        // WHEN
        tareaService.establecerFechaLimite(tarea.getId(), fecha);

        // THEN
        // la fecha queda guardada en la BD
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isEqualTo(fecha);
        assertThat(tareaService.findById(tarea.getId()).getPlazo()).isEqualTo(PlazoTarea.EN_PLAZO);
    }

    @Test
    public void cambiarYQuitarLaFechaLimite() {
        // GIVEN
        UsuarioData usuario = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.now().plusDays(3));

        // WHEN
        // la cambiamos a una fecha pasada
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.now().minusDays(1));

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getPlazo()).isEqualTo(PlazoTarea.VENCIDA);

        // WHEN
        // y ahora la quitamos
        tareaService.establecerFechaLimite(tarea.getId(), null);

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isNull();
    }

    @Test
    public void establecerFechaLimiteDeTareaInexistenteLanzaExcepcion() {
        assertThrows(TareaServiceException.class,
                () -> tareaService.establecerFechaLimite(999L, LocalDate.now()));
    }

    @Test
    public void modificarLaTareaNoBorraLaFechaLimite() {
        // GIVEN
        // una tarea con fecha límite
        UsuarioData usuario = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");
        LocalDate fecha = LocalDate.now().plusDays(2);
        tareaService.establecerFechaLimite(tarea.getId(), fecha);

        // WHEN
        // cambiamos solo el título
        tareaService.modificaTarea(tarea.getId(), "Lavar el coche");

        // THEN
        assertThat(tareaService.findById(tarea.getId()).getFechaLimite()).isEqualTo(fecha);
    }

    @Test
    public void tareasConFechaLimiteDevuelveLasPersonalesYLasAsignadasOrdenadasPorFecha() {
        // GIVEN
        // Un usuario con dos tareas personales con fecha, una sin fecha y una tarea de equipo asignada a él
        UsuarioData ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());

        LocalDate hoy = LocalDate.now();
        TareaData lejana = tareaService.nuevaTareaUsuario(ana.getId(), "Lejana");
        TareaData cercana = tareaService.nuevaTareaUsuario(ana.getId(), "Cercana");
        tareaService.nuevaTareaUsuario(ana.getId(), "Sin fecha");
        TareaData deEquipo = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "De equipo");
        tareaService.establecerFechaLimite(lejana.getId(), hoy.plusDays(10));
        tareaService.establecerFechaLimite(cercana.getId(), hoy.plusDays(1));
        tareaService.establecerFechaLimite(deEquipo.getId(), hoy.plusDays(5));
        tareaService.asignarResponsable(deEquipo.getId(), ana.getId());

        // WHEN
        List<TareaData> tareas = tareaService.tareasConFechaLimite(ana.getId());

        // THEN
        // salen 3 tareas (la que no tiene fecha no), ordenadas por fecha
        assertThat(tareas).extracting(TareaData::getTitulo)
                .containsExactly("Cercana", "De equipo", "Lejana");
    }

    @Test
    public void tareasConFechaLimiteNoIncluyeLasDeEquipoSinAsignar() {
        // GIVEN
        // Una tarea de equipo con fecha pero sin responsable
        UsuarioData ana = addUsuarioBD("ana@ua");
        EquipoData equipo = equipoService.crearEquipo("Proyecto A");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), ana.getId());
        TareaData deEquipo = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "De equipo");
        tareaService.establecerFechaLimite(deEquipo.getId(), LocalDate.now().plusDays(5));

        // WHEN, THEN
        assertThat(tareaService.tareasConFechaLimite(ana.getId())).isEmpty();
    }
}
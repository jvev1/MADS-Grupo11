package madstodolist.service;

import madstodolist.dto.AvisoData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.EstadoTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests del servicio de avisos de incumplimiento (historia 023)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class AvisoServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    TareaService tareaService;

    @Autowired
    AvisoService avisoService;

    private UsuarioData addUsuarioBD(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    // Equipo "Proyecto A" con Ana de responsable y Luis de miembro
    private EquipoData equipoConAnaYLuis(UsuarioData ana, UsuarioData luis) {
        EquipoData equipo = equipoService.crearEquipo("Proyecto A", null, ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        return equipo;
    }

    // Tarea del equipo asignada a un miembro con una fecha límite
    private TareaData tareaAsignada(EquipoData equipo, UsuarioData creador, UsuarioData miembro,
                                    String titulo, LocalDate fecha) {
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), creador.getId(), titulo);
        tareaService.asignarResponsable(tarea.getId(), miembro.getId());
        tareaService.establecerFechaLimite(tarea.getId(), fecha);
        return tarea;
    }

    @Test
    public void tareaVencidaDeUnMiembroAvisaAlResponsable() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        tareaAsignada(equipo, ana, luis, "Preparar demo", LocalDate.now().minusDays(3));

        // WHEN
        List<AvisoData> avisos = avisoService.avisosPendientes(ana.getId());

        // THEN
        assertThat(avisos).hasSize(1);
        AvisoData aviso = avisos.get(0);
        assertThat(aviso.getEquipoId()).isEqualTo(equipo.getId());
        assertThat(aviso.getEquipoNombre()).isEqualTo("Proyecto A");
        assertThat(aviso.getMiembroId()).isEqualTo(luis.getId());
        assertThat(aviso.getMiembroNombre()).isEqualTo("Luis");
        assertThat(aviso.getTareas()).hasSize(1);
        assertThat(aviso.getTareas().get(0).getTitulo()).isEqualTo("Preparar demo");
        assertThat(aviso.getTareas().get(0).getDiasRetraso()).isEqualTo(3);
        assertThat(avisoService.numAvisosPendientes(ana.getId())).isEqualTo(1);
    }

    @Test
    public void soloRecibeAvisosElResponsableDelEquipo() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        tareaAsignada(equipo, ana, luis, "Preparar demo", LocalDate.now().minusDays(3));

        // WHEN, THEN
        // Luis es miembro pero no responsable: no recibe ningún aviso
        assertThat(avisoService.avisosPendientes(luis.getId())).isEmpty();
        assertThat(avisoService.numAvisosPendientes(luis.getId())).isEqualTo(0);
        assertThat(avisoService.numAvisosPendientes(null)).isEqualTo(0);
    }

    @Test
    public void soloElResponsableDeAlgunEquipoEsResponsable() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        UsuarioData eva = addUsuarioBD("eva@ua", "Eva");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);

        // WHEN, THEN
        assertThat(avisoService.esResponsableDeAlgunEquipo(ana.getId())).isTrue();
        // Luis es miembro, Eva no está en ningún equipo y sin usuario tampoco
        assertThat(avisoService.esResponsableDeAlgunEquipo(luis.getId())).isFalse();
        assertThat(avisoService.esResponsableDeAlgunEquipo(eva.getId())).isFalse();
        assertThat(avisoService.esResponsableDeAlgunEquipo(null)).isFalse();
        assertThat(avisoService.esResponsableDeAlgunEquipo(999L)).isFalse();

        // si Ana traspasa la responsabilidad a Luis, cambian los papeles
        equipoService.traspasarResponsabilidad(equipo.getId(), luis.getId());
        assertThat(avisoService.esResponsableDeAlgunEquipo(ana.getId())).isFalse();
        assertThat(avisoService.esResponsableDeAlgunEquipo(luis.getId())).isTrue();
    }


    @Test
    public void sinAvisoSiLaTareaEstaEnPlazoHechaSinAsignarOSinFecha() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        // vence hoy: todavía está a tiempo
        tareaAsignada(equipo, ana, luis, "Vence hoy", LocalDate.now());
        // vencida pero hecha
        TareaData hecha = tareaAsignada(equipo, ana, luis, "Hecha", LocalDate.now().minusDays(5));
        tareaService.cambiarEstado(hecha.getId(), EstadoTarea.HECHA);
        // vencida pero sin responsable
        TareaData sinAsignar = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Sin asignar");
        tareaService.establecerFechaLimite(sinAsignar.getId(), LocalDate.now().minusDays(5));
        // asignada pero sin fecha límite
        TareaData sinFecha = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Sin fecha");
        tareaService.asignarResponsable(sinFecha.getId(), luis.getId());

        // WHEN, THEN
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
    }

    @Test
    public void lasTareasVencidasDeUnMiembroSeAgrupanEnUnSoloAviso() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        tareaAsignada(equipo, ana, luis, "Segunda", LocalDate.now().minusDays(2));
        tareaAsignada(equipo, ana, luis, "Primera", LocalDate.now().minusDays(10));

        // WHEN
        List<AvisoData> avisos = avisoService.avisosPendientes(ana.getId());

        // THEN
        // un aviso con las dos tareas, la más atrasada primero
        assertThat(avisos).hasSize(1);
        assertThat(avisos.get(0).getTareas()).extracting("titulo").containsExactly("Primera", "Segunda");
        assertThat(avisos.get(0).getMaxDiasRetraso()).isEqualTo(10);
    }

    @Test
    public void elAvisoDesapareceSiElMiembroTerminaLaTarea() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        TareaData tarea = tareaAsignada(equipo, ana, luis, "Preparar demo", LocalDate.now().minusDays(3));
        assertThat(avisoService.avisosPendientes(ana.getId())).hasSize(1);

        // WHEN
        tareaService.cambiarEstado(tarea.getId(), EstadoTarea.HECHA);

        // THEN
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
    }

    @Test
    public void descartarAvisoLoQuitaHastaQueCambieLaFecha() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        TareaData tarea = tareaAsignada(equipo, ana, luis, "Preparar demo", LocalDate.now().minusDays(3));

        // WHEN
        String nombre = avisoService.descartarAviso(equipo.getId(), luis.getId());

        // THEN
        // Luis sigue en el equipo y el aviso ya no sale
        assertThat(nombre).isEqualTo("Luis");
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isTrue();

        // WHEN
        // la fecha se aplaza y vuelve a vencer: el aviso empieza de cero
        tareaService.establecerFechaLimite(tarea.getId(), LocalDate.now().minusDays(1));

        // THEN
        assertThat(avisoService.avisosPendientes(ana.getId())).hasSize(1);
    }

    @Test
    public void descartarUnAvisoQueYaNoEstaPendienteLanzaExcepcion() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);

        // WHEN, THEN
        assertThatThrownBy(() -> avisoService.descartarAviso(equipo.getId(), luis.getId()))
                .isInstanceOf(AvisoServiceException.class);
    }

    @Test
    public void expulsarPorIncumplimientoSacaAlMiembroYLiberaSusTareas() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        TareaData tarea = tareaAsignada(equipo, ana, luis, "Preparar demo", LocalDate.now().minusDays(3));

        // WHEN
        String nombre = avisoService.expulsarPorIncumplimiento(equipo.getId(), luis.getId());

        // THEN
        assertThat(nombre).isEqualTo("Luis");
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isFalse();
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
    }

    @Test
    public void noSePuedeExpulsarSinAvisoPendienteNiAlResponsable() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        // Luis no tiene tareas vencidas; Ana sí, pero es la responsable
        tareaAsignada(equipo, ana, ana, "Tarea de Ana", LocalDate.now().minusDays(3));

        // WHEN, THEN
        assertThatThrownBy(() -> avisoService.expulsarPorIncumplimiento(equipo.getId(), luis.getId()))
                .isInstanceOf(AvisoServiceException.class);
        assertThatThrownBy(() -> avisoService.expulsarPorIncumplimiento(equipo.getId(), ana.getId()))
                .isInstanceOf(AvisoServiceException.class);
        assertThat(equipoService.esMiembro(equipo.getId(), luis.getId())).isTrue();
        assertThat(avisoService.avisosPendientes(ana.getId())).isEmpty();
    }

    @Test
    public void avisosDeVariosMiembrosSeOrdenanPorElMasAtrasado() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        UsuarioData luis = addUsuarioBD("luis@ua", "Luis");
        UsuarioData marta = addUsuarioBD("marta@ua", "Marta");
        EquipoData equipo = equipoConAnaYLuis(ana, luis);
        equipoService.añadirUsuarioAEquipo(equipo.getId(), marta.getId());
        tareaAsignada(equipo, ana, luis, "De Luis", LocalDate.now().minusDays(2));
        tareaAsignada(equipo, ana, marta, "De Marta", LocalDate.now().minusDays(9));

        // WHEN
        List<AvisoData> avisos = avisoService.avisosPendientes(ana.getId());

        // THEN
        assertThat(avisos).extracting("miembroNombre").containsExactly("Marta", "Luis");
    }
}
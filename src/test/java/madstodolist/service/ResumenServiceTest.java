package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.ResumenData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorCategoria;
import madstodolist.model.EstadoTarea;
import madstodolist.model.PrioridadTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

// Tests de servicio de la historia 028 Panel "Mi resumen" con gráficos (issue #49).
// resumenUsuario(usuario) cuenta las tareas personales y las de equipo asignadas al usuario
// (igual que la barra de progreso de la 020) y las agrupa por categoría y por prioridad
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class ResumenServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ResumenService resumenService;

    @Autowired
    TareaService tareaService;

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    EquipoService equipoService;

    // Registra un usuario de prueba y devuelve su id
    private Long addUsuario() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("resumen@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void resumenDeUnUsuarioSinTareasEstaVacio() {
        Long usuarioId = addUsuario();

        ResumenData resumen = resumenService.resumenUsuario(usuarioId);

        assertThat(resumen.getTotal()).isEqualTo(0);
        assertThat(resumen.getPorcentaje()).isEqualTo(0);
        assertThat(resumen.getPorCategoria()).isEmpty();
    }

    @Test
    public void cuentaTotalesHechasPendientesYDestacadas() {
        // GIVEN 4 tareas: 1 hecha y 1 destacada
        Long usuarioId = addUsuario();
        TareaData hecha = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 1");
        TareaData destacada = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 2");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea 3");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea 4");
        tareaService.cambiarHecha(hecha.getId());
        tareaService.cambiarDestacada(destacada.getId());

        ResumenData resumen = resumenService.resumenUsuario(usuarioId);

        assertThat(resumen.getTotal()).isEqualTo(4);
        assertThat(resumen.getHechas()).isEqualTo(1);
        assertThat(resumen.getPendientes()).isEqualTo(3);
        assertThat(resumen.getDestacadas()).isEqualTo(1);
        assertThat(resumen.getPorcentaje()).isEqualTo(25);
    }

    @Test
    public void agrupaPorCategoriaConSusColoresYSinCategoriaAlFinal() {
        // GIVEN 2 tareas de Trabajo, 1 de Estudios y 1 sin categoría
        Long usuarioId = addUsuario();
        CategoriaData trabajo = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);
        CategoriaData estudios = categoriaService.crearCategoria(usuarioId, "Estudios", ColorCategoria.VERDE);
        tareaService.asignarCategoria(tareaService.nuevaTareaUsuario(usuarioId, "Informe").getId(), trabajo.getId());
        tareaService.asignarCategoria(tareaService.nuevaTareaUsuario(usuarioId, "Reunión").getId(), trabajo.getId());
        tareaService.asignarCategoria(tareaService.nuevaTareaUsuario(usuarioId, "Tema 3").getId(), estudios.getId());
        tareaService.nuevaTareaUsuario(usuarioId, "Gimnasio");

        ResumenData resumen = resumenService.resumenUsuario(usuarioId);

        // THEN una porción por categoría (por orden alfabético) con su color, y "Sin categoría" al final
        assertThat(resumen.getPorCategoria())
                .extracting("etiqueta", "cantidad")
                .containsExactly(tuple("Estudios", 1), tuple("Trabajo", 2), tuple("Sin categoría", 1));
        assertThat(resumen.getPorCategoria().get(0).getColor()).isEqualTo(ColorCategoria.VERDE.getHex());
        assertThat(resumen.getPorCategoria().get(1).getColor()).isEqualTo(ColorCategoria.AZUL.getHex());
    }

    @Test
    public void agrupaPorPrioridadEnOrdenAltaMediaBaja() {
        // GIVEN 2 tareas de prioridad alta y 1 baja (ninguna media)
        Long usuarioId = addUsuario();
        tareaService.nuevaTareaUsuario(usuarioId, "Entregar práctica", PrioridadTarea.ALTA);
        tareaService.nuevaTareaUsuario(usuarioId, "Pagar luz", PrioridadTarea.ALTA);
        tareaService.nuevaTareaUsuario(usuarioId, "Regar plantas", PrioridadTarea.BAJA);

        ResumenData resumen = resumenService.resumenUsuario(usuarioId);

        // THEN siempre salen las tres prioridades, aunque alguna tenga 0
        assertThat(resumen.getPorPrioridad())
                .extracting("etiqueta", "cantidad")
                .containsExactly(tuple("Alta", 2), tuple("Media", 0), tuple("Baja", 1));
    }

    @Test
    public void incluyeLasTareasDeEquipoAsignadasAlUsuario() {
        // GIVEN 1 tarea personal pendiente, 1 de equipo asignada y hecha, y 1 de equipo sin asignar
        Long usuarioId = addUsuario();
        tareaService.nuevaTareaUsuario(usuarioId, "Personal");
        EquipoData equipo = equipoService.crearEquipo("Proyecto MADS");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuarioId);
        TareaData asignada = tareaService.nuevaTareaEquipo(equipo.getId(), usuarioId, "Asignada");
        tareaService.asignarResponsable(asignada.getId(), usuarioId);
        tareaService.cambiarEstado(asignada.getId(), EstadoTarea.HECHA);
        tareaService.nuevaTareaEquipo(equipo.getId(), usuarioId, "Sin asignar");

        ResumenData resumen = resumenService.resumenUsuario(usuarioId);

        // THEN cuentan la personal y la asignada, igual que la barra de progreso
        assertThat(resumen.getTotal()).isEqualTo(2);
        assertThat(resumen.getHechas()).isEqualTo(1);
    }
}

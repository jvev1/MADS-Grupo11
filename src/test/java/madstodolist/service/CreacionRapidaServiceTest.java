package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorCategoria;
import madstodolist.model.PrioridadTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de servicio de la historia 027 Creación rápida de tareas escribiendo (issue #48).
// crearTareaRapida(usuario, linea) interpreta una línea como "Preparar informe !alta #Trabajo":
//  - !alta / !media / !baja ponen la prioridad (por defecto Media)
//  - #Nombre pone la categoría (el guion bajo hace de espacio); si no existe, se crea
//  - el resto es el título
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class CreacionRapidaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    CreacionRapidaService creacionRapidaService;

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario de prueba y devuelve su id
    private Long addUsuario() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("rapida@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void lineaCompletaCreaTareaConPrioridadYCategoria() {
        Long usuarioId = addUsuario();
        CategoriaData trabajo = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Preparar informe !alta #Trabajo");

        assertThat(tarea.getTitulo()).isEqualTo("Preparar informe");
        assertThat(tarea.getPrioridad()).isEqualTo(PrioridadTarea.ALTA);
        assertThat(tarea.getCategoriaId()).isEqualTo(trabajo.getId());
    }

    @Test
    public void sinPrioridadNiCategoriaEsMediaYSinCategoria() {
        Long usuarioId = addUsuario();

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Comprar pan");

        assertThat(tarea.getTitulo()).isEqualTo("Comprar pan");
        assertThat(tarea.getPrioridad()).isEqualTo(PrioridadTarea.MEDIA);
        assertThat(tarea.getCategoriaId()).isNull();
    }

    @Test
    public void noDistingueMayusculasNiCreaUnaCategoriaRepetida() {
        Long usuarioId = addUsuario();
        CategoriaData trabajo = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Enviar el presupuesto !ALTA #trabajo");

        // THEN usa la categoría que ya existía, sin crear otra
        assertThat(tarea.getPrioridad()).isEqualTo(PrioridadTarea.ALTA);
        assertThat(tarea.getCategoriaId()).isEqualTo(trabajo.getId());
        assertThat(categoriaService.categoriasUsuario(usuarioId)).hasSize(1);
    }

    @Test
    public void categoriaQueNoExisteSeCreaAutomaticamente() {
        Long usuarioId = addUsuario();

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Comprar billetes #Viajes");

        // THEN existe la categoría Viajes, con un color de la paleta, y la tarea la tiene
        List<CategoriaData> categorias = categoriaService.categoriasUsuario(usuarioId);
        assertThat(categorias).hasSize(1);
        assertThat(categorias.get(0).getNombre()).isEqualTo("Viajes");
        assertThat(categorias.get(0).getColor()).isNotNull();
        assertThat(tarea.getCategoriaId()).isEqualTo(categorias.get(0).getId());
    }

    @Test
    public void elGuionBajoHaceDeEspacioEnLaCategoria() {
        Long usuarioId = addUsuario();
        CategoriaData proyecto = categoriaService.crearCategoria(usuarioId, "Mi proyecto", ColorCategoria.MORADO);

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Revisar la memoria #Mi_proyecto");

        assertThat(tarea.getCategoriaId()).isEqualTo(proyecto.getId());
    }

    @Test
    public void laPrioridadPuedeIrEnMedioDelTexto() {
        Long usuarioId = addUsuario();

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Llamar !baja a Ana");

        assertThat(tarea.getTitulo()).isEqualTo("Llamar a Ana");
        assertThat(tarea.getPrioridad()).isEqualTo(PrioridadTarea.BAJA);
    }

    @Test
    public void unaPrioridadNoReconocidaSeQuedaEnElTitulo() {
        Long usuarioId = addUsuario();

        TareaData tarea = creacionRapidaService.crearTareaRapida(usuarioId, "Llamar al banco !urgente");

        assertThat(tarea.getTitulo()).isEqualTo("Llamar al banco !urgente");
        assertThat(tarea.getPrioridad()).isEqualTo(PrioridadTarea.MEDIA);
    }

    @Test
    public void unaLineaSinTituloNoCreaNada() {
        Long usuarioId = addUsuario();

        // WHEN la línea solo tiene prioridad y categoría, THEN error
        assertThatThrownBy(() -> creacionRapidaService.crearTareaRapida(usuarioId, "!alta #Trabajo"))
                .isInstanceOf(TareaServiceException.class);

        // y no se ha creado ni la tarea ni la categoría
        assertThat(tareaService.allTareasUsuario(usuarioId)).isEmpty();
        assertThat(categoriaService.categoriasUsuario(usuarioId)).isEmpty();
    }
}

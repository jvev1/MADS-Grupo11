package madstodolist.service;

import madstodolist.dto.ComentarioData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.EstadoTarea;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ComentarioServiceTest {

    @Autowired
    ComentarioService comentarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    private UsuarioData ana;
    private UsuarioData luis;
    private UsuarioData pepe;
    private EquipoData equipo;
    private TareaData tarea;

    private UsuarioData registrarUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    @BeforeEach
    public void crearDatos() {
        ana = registrarUsuario("ana@ua", "Ana");
        luis = registrarUsuario("luis@ua", "Luis");
        pepe = registrarUsuario("pepe@ua", "Pepe");
        equipo = equipoService.crearEquipo("Proyecto 1", null, ana.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), luis.getId());
        tarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Preparar la demo");
    }

    private String textoDeLongitud(int longitud) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < longitud; i++) sb.append('a');
        return sb.toString();
    }

    @Test
    public void miembroAñadeComentario() {
        // WHEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "  Yo me encargo  ");

        // THEN se guarda con su autor, la fecha y el texto sin espacios de más
        assertThat(comentario.getId()).isNotNull();
        assertThat(comentario.getTexto()).isEqualTo("Yo me encargo");
        assertThat(comentario.getAutorId()).isEqualTo(luis.getId());
        assertThat(comentario.getAutorNombre()).isEqualTo("Luis");
        assertThat(comentario.getTareaId()).isEqualTo(tarea.getId());
        assertThat(comentario.getFecha()).isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Yo me encargo");
    }

    @Test
    public void comentariosDeLaTareaOrdenadosDelMasAntiguoAlMasReciente() {
        // GIVEN tres comentarios de los dos miembros, y uno en otra tarea
        TareaData otraTarea = tareaService.nuevaTareaEquipo(equipo.getId(), ana.getId(), "Otra tarea");
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Primero");
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Segundo");
        comentarioService.nuevoComentario(otraTarea.getId(), luis.getId(), "De otra tarea");
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Tercero");

        // WHEN
        List<ComentarioData> comentarios = comentarioService.comentariosTarea(tarea.getId());

        // THEN salen solo los de la tarea, en orden; los dos miembros ven los mismos
        assertThat(comentarios.stream().map(ComentarioData::getTexto).collect(Collectors.toList()))
                .containsExactly("Primero", "Segundo", "Tercero");
        assertThat(comentarios.stream().map(ComentarioData::getAutorNombre).collect(Collectors.toList()))
                .containsExactly("Ana", "Luis", "Ana");
    }

    @Test
    public void comentarioVacioODemasiadoLargoNoSeGuarda() {
        // Vacío, en blanco o nulo
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), ana.getId(), ""))
                .isInstanceOf(ComentarioServiceException.class);
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "   "))
                .isInstanceOf(ComentarioServiceException.class);
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), ana.getId(), null))
                .isInstanceOf(ComentarioServiceException.class);
        // 501 caracteres
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), ana.getId(), textoDeLongitud(501)))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("500");

        assertThat(comentarioService.comentariosTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void comentarioDe500CaracteresSeGuarda() {
        // 500 caracteres justos (los espacios de los extremos no cuentan)
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), textoDeLongitud(500));
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "  " + textoDeLongitud(500) + "  ");

        assertThat(comentarioService.comentariosTarea(tarea.getId())).hasSize(2);
        assertThat(comentarioService.comentariosTarea(tarea.getId()).get(0).getTexto()).hasSize(500);
    }

    @Test
    public void tareaPersonalNoTieneComentarios() {
        // GIVEN una tarea personal de ana
        TareaData personal = tareaService.nuevaTareaUsuario(ana.getId(), "Tarea personal");

        // WHEN, THEN
        assertThatThrownBy(() -> comentarioService.nuevoComentario(personal.getId(), ana.getId(), "Hola"))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("personales");
        assertThat(comentarioService.comentariosTarea(personal.getId())).isEmpty();
    }

    @Test
    public void quienNoEsMiembroNoPuedeComentar() {
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), pepe.getId(), "Hola"))
                .isInstanceOf(ComentarioServiceException.class);
        assertThat(comentarioService.comentariosTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void excepcionesTareaOUsuarioInexistentes() {
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId() + 1000, ana.getId(), "Hola"))
                .isInstanceOf(ComentarioServiceException.class);
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), pepe.getId() + 1000, "Hola"))
                .isInstanceOf(ComentarioServiceException.class);
        assertThatThrownBy(() -> comentarioService.comentariosTarea(tarea.getId() + 1000))
                .isInstanceOf(ComentarioServiceException.class);
        assertThat(comentarioService.findById(9999L)).isNull();
    }

    @Test
    public void autorBorraSuComentarioPeroNoElDeOtro() {
        // GIVEN un comentario de cada miembro
        ComentarioData deAna = comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "De Ana");
        ComentarioData deLuis = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "De Luis");

        // WHEN ana borra el suyo
        comentarioService.borrarComentario(deAna.getId(), ana.getId());

        // THEN desaparece; el de luis no lo puede borrar (aunque ana sea la responsable del equipo)
        assertThat(comentarioService.findById(deAna.getId())).isNull();
        assertThatThrownBy(() -> comentarioService.borrarComentario(deLuis.getId(), ana.getId()))
                .isInstanceOf(ComentarioServiceException.class);
        assertThat(comentarioService.comentariosTarea(tarea.getId()))
                .extracting(ComentarioData::getTexto).containsExactly("De Luis");
        // Borrar uno que no existe
        assertThatThrownBy(() -> comentarioService.borrarComentario(deAna.getId(), ana.getId()))
                .isInstanceOf(ComentarioServiceException.class);
    }

    @Test
    public void borrarTareaBorraSusComentarios() {
        // GIVEN una tarea con comentarios
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Hola");
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Adiós");

        // WHEN
        tareaService.borraTarea(tarea.getId());

        // THEN la tarea y sus comentarios desaparecen sin errores
        assertThat(tareaService.findById(tarea.getId())).isNull();
        assertThat(comentarioService.findById(comentario.getId())).isNull();
    }

    @Test
    public void borrarEquipoBorraLosComentariosDeSusTareas() {
        // GIVEN dos tareas del equipo con comentarios
        TareaData otraTarea = tareaService.nuevaTareaEquipo(equipo.getId(), luis.getId(), "Otra tarea");
        ComentarioData comentario1 = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Hola");
        ComentarioData comentario2 = comentarioService.nuevoComentario(otraTarea.getId(), ana.getId(), "Adiós");

        // WHEN
        equipoService.borrarEquipo(equipo.getId());

        // THEN se borra todo sin errores
        assertThat(equipoService.findAllOrdenadoPorNombre()).isEmpty();
        assertThat(comentarioService.findById(comentario1.getId())).isNull();
        assertThat(comentarioService.findById(comentario2.getId())).isNull();
    }

    @Test
    public void comentariosSeConservanAlCambiarEstadoYResponsable() {
        // GIVEN una tarea con dos comentarios
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Primero");
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Segundo");

        // WHEN cambiamos el estado y el responsable
        tareaService.cambiarEstado(tarea.getId(), EstadoTarea.EN_CURSO);
        tareaService.asignarResponsable(tarea.getId(), luis.getId());
        tareaService.asignarResponsable(tarea.getId(), null);

        // THEN los comentarios siguen ahí
        assertThat(comentarioService.comentariosTarea(tarea.getId()))
                .extracting(ComentarioData::getTexto).containsExactly("Primero", "Segundo");
    }

    @Test
    public void miembroExpulsadoNoPuedeComentarPeroSusComentariosSeQuedan() {
        // GIVEN luis comenta y después le expulsan
        comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Comentario de Luis");
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), luis.getId());

        // THEN ya no puede comentar, pero su comentario se conserva
        assertThatThrownBy(() -> comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Otro"))
                .isInstanceOf(ComentarioServiceException.class);
        assertThat(comentarioService.comentariosTarea(tarea.getId()))
                .extracting(ComentarioData::getAutorNombre).containsExactly("Luis");
    }

    @Test
    public void autorEditaSuComentario() {
        // GIVEN un comentario de luis
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");
        LocalDateTime fechaOriginal = comentarioService.findById(comentario.getId()).getFecha();

        // WHEN lo edita
        ComentarioData editado = comentarioService.modificarComentario(comentario.getId(), luis.getId(), "Me encargo yo mañana");

        // THEN cambia el texto, queda marcado como editado y conserva su fecha
        assertThat(editado.getTexto()).isEqualTo("Me encargo yo mañana");
        assertThat(editado.getFechaEdicion()).isNotNull();
        ComentarioData comentarioBD = comentarioService.findById(comentario.getId());
        assertThat(comentarioBD.getTexto()).isEqualTo("Me encargo yo mañana");
        assertThat(comentarioBD.getFechaEdicion()).isNotNull();
        assertThat(comentarioBD.getFecha()).isEqualTo(fechaOriginal);
        assertThat(comentarioBD.getFechaEdicion()).isAfterOrEqualTo(comentarioBD.getFecha());
    }

    @Test
    public void editarQuitaEspaciosDeLosExtremos() {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");

        // WHEN
        comentarioService.modificarComentario(comentario.getId(), luis.getId(), "   Texto corregido  ");

        // THEN
        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Texto corregido");
    }

    @Test
    public void editarConElMismoTextoNoLoMarcaComoEditado() {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");

        // WHEN se guarda con el mismo texto, también rodeado de espacios
        comentarioService.modificarComentario(comentario.getId(), luis.getId(), "Yo me encargo");
        comentarioService.modificarComentario(comentario.getId(), luis.getId(), "  Yo me encargo  ");

        // THEN no se marca como editado
        ComentarioData comentarioBD = comentarioService.findById(comentario.getId());
        assertThat(comentarioBD.getTexto()).isEqualTo("Yo me encargo");
        assertThat(comentarioBD.getFechaEdicion()).isNull();
    }

    @Test
    public void editarConTextoVacioODemasiadoLargoLanzaExcepcion() {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");
        Long id = comentario.getId();
        Long idLuis = luis.getId();

        // WHEN, THEN
        assertThatThrownBy(() -> comentarioService.modificarComentario(id, idLuis, ""))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("vacío");
        assertThatThrownBy(() -> comentarioService.modificarComentario(id, idLuis, "   "))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("vacío");
        assertThatThrownBy(() -> comentarioService.modificarComentario(id, idLuis, null))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("vacío");
        assertThatThrownBy(() -> comentarioService.modificarComentario(id, idLuis, textoDeLongitud(501)))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("500");

        // El comentario no cambia
        ComentarioData comentarioBD = comentarioService.findById(id);
        assertThat(comentarioBD.getTexto()).isEqualTo("Yo me encargo");
        assertThat(comentarioBD.getFechaEdicion()).isNull();
    }

    @Test
    public void editarConTextoDe500CaracteresFunciona() {
        // GIVEN
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");

        // WHEN
        comentarioService.modificarComentario(comentario.getId(), luis.getId(), textoDeLongitud(500));

        // THEN
        assertThat(comentarioService.findById(comentario.getId()).getTexto()).hasSize(500);
    }

    @Test
    public void otroUsuarioNoPuedeEditarComentarioAjeno() {
        // GIVEN un comentario de luis
        ComentarioData comentario = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Yo me encargo");

        // WHEN, THEN ni ana (responsable del equipo) ni pepe (no es miembro) pueden editarlo
        assertThatThrownBy(() -> comentarioService.modificarComentario(comentario.getId(), ana.getId(), "Cambiado"))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("tus propios comentarios");
        assertThatThrownBy(() -> comentarioService.modificarComentario(comentario.getId(), pepe.getId(), "Cambiado"))
                .isInstanceOf(ComentarioServiceException.class);

        ComentarioData comentarioBD = comentarioService.findById(comentario.getId());
        assertThat(comentarioBD.getTexto()).isEqualTo("Yo me encargo");
        assertThat(comentarioBD.getFechaEdicion()).isNull();
    }

    @Test
    public void editarComentarioInexistenteLanzaExcepcion() {
        // WHEN, THEN
        assertThatThrownBy(() -> comentarioService.modificarComentario(9999L, luis.getId(), "Texto"))
                .isInstanceOf(ComentarioServiceException.class)
                .hasMessageContaining("No existe el comentario");
    }

    @Test
    public void editarMantieneElOrdenDeLosComentarios() {
        // GIVEN tres comentarios
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Primero");
        ComentarioData segundo = comentarioService.nuevoComentario(tarea.getId(), luis.getId(), "Segundo");
        comentarioService.nuevoComentario(tarea.getId(), ana.getId(), "Tercero");

        // WHEN se edita el segundo
        comentarioService.modificarComentario(segundo.getId(), luis.getId(), "Segundo, corregido");

        // THEN sigue en su sitio
        assertThat(comentarioService.comentariosTarea(tarea.getId()))
                .extracting(ComentarioData::getTexto)
                .containsExactly("Primero", "Segundo, corregido", "Tercero");
    }
}

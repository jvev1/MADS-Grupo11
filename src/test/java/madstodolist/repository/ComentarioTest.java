package madstodolist.repository;

import madstodolist.dto.ComentarioData;
import madstodolist.model.Comentario;
import madstodolist.model.Equipo;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ComentarioTest {

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private TareaRepository tareaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private ModelMapper modelMapper;

    private Tarea addTareaEquipoBD(Usuario usuario) {
        Equipo equipo = equipoRepository.save(new Equipo("Proyecto 1"));
        Tarea tarea = new Tarea(usuario, "Tarea del equipo");
        tarea.setEquipo(equipo);
        return tareaRepository.save(tarea);
    }

    @Test
    public void crearComentario() {
        // GIVEN una tarea y un usuario
        Usuario usuario = new Usuario("autor@ua");
        Tarea tarea = new Tarea(usuario, "Tarea");

        // WHEN creamos un comentario
        Comentario comentario = new Comentario(tarea, usuario, "Hola equipo");

        // THEN tiene sus datos, la fecha actual y se añade a la tarea
        assertThat(comentario.getTexto()).isEqualTo("Hola equipo");
        assertThat(comentario.getAutor()).isEqualTo(usuario);
        assertThat(comentario.getTarea()).isEqualTo(tarea);
        assertThat(comentario.getFecha()).isNotNull();
        assertThat(comentario.getFecha()).isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(tarea.getComentarios()).containsExactly(comentario);
    }

    @Test
    @Transactional
    public void grabarYBuscarComentario() {
        // GIVEN una tarea de equipo en la BD
        Usuario usuario = usuarioRepository.save(new Usuario("autor@ua"));
        Tarea tarea = addTareaEquipoBD(usuario);

        // WHEN guardamos un comentario
        Comentario comentario = comentarioRepository.save(new Comentario(tarea, usuario, "Hola equipo"));

        // THEN tiene id y se recupera con todos sus datos
        assertThat(comentario.getId()).isNotNull();
        Comentario comentarioBD = comentarioRepository.findById(comentario.getId()).orElse(null);
        assertThat(comentarioBD).isNotNull();
        assertThat(comentarioBD.getTexto()).isEqualTo("Hola equipo");
        assertThat(comentarioBD.getFecha()).isNotNull();
        assertThat(comentarioBD.getAutor().getId()).isEqualTo(usuario.getId());
        assertThat(comentarioBD.getTarea().getId()).isEqualTo(tarea.getId());
    }

    @Test
    @Transactional
    public void buscarComentariosDeUnaTareaOrdenadosPorFecha() {
        // GIVEN dos tareas; la primera con tres comentarios guardados en desorden
        Usuario usuario = usuarioRepository.save(new Usuario("autor@ua"));
        Tarea tarea = addTareaEquipoBD(usuario);
        Tarea otraTarea = addTareaEquipoBD(usuario);
        LocalDateTime ahora = LocalDateTime.now();
        Comentario segundo = new Comentario(tarea, usuario, "Segundo");
        segundo.setFecha(ahora.minusMinutes(5));
        Comentario tercero = new Comentario(tarea, usuario, "Tercero");
        tercero.setFecha(ahora);
        Comentario primero = new Comentario(tarea, usuario, "Primero");
        primero.setFecha(ahora.minusMinutes(10));
        comentarioRepository.save(segundo);
        comentarioRepository.save(tercero);
        comentarioRepository.save(primero);
        comentarioRepository.save(new Comentario(otraTarea, usuario, "De otra tarea"));

        // WHEN buscamos los de la primera tarea
        List<Comentario> comentarios = comentarioRepository.findByTareaIdOrderByFechaAscIdAsc(tarea.getId());

        // THEN salen solo los suyos, del más antiguo al más reciente
        assertThat(comentarios.stream().map(Comentario::getTexto).collect(Collectors.toList()))
                .containsExactly("Primero", "Segundo", "Tercero");
    }

    @Test
    public void borrarTareaBorraSusComentarios() {
        // GIVEN una tarea de equipo con dos comentarios (sin @Transactional: cada paso es una transacción, como en la app)
        Usuario usuario = usuarioRepository.save(new Usuario("autor@ua"));
        Tarea tarea = addTareaEquipoBD(usuario);
        comentarioRepository.save(new Comentario(tarea, usuario, "Uno"));
        comentarioRepository.save(new Comentario(tarea, usuario, "Dos"));
        assertThat(comentarioRepository.count()).isEqualTo(2);

        // WHEN borramos la tarea
        tareaRepository.deleteById(tarea.getId());

        // THEN sus comentarios se borran con ella, sin errores de clave ajena
        assertThat(tareaRepository.findById(tarea.getId())).isEmpty();
        assertThat(comentarioRepository.count()).isZero();
    }

    @Test
    @Transactional
    public void mapearComentarioAComentarioData() {
        // GIVEN un comentario guardado de un autor con nombre
        Usuario usuario = new Usuario("autor@ua");
        usuario.setNombre("Ana");
        usuarioRepository.save(usuario);
        Tarea tarea = addTareaEquipoBD(usuario);
        Comentario comentario = comentarioRepository.save(new Comentario(tarea, usuario, "Hola equipo"));

        // WHEN lo pasamos a DTO
        ComentarioData data = modelMapper.map(comentario, ComentarioData.class);

        // THEN ModelMapper rellena los datos de la tarea y del autor
        assertThat(data.getId()).isEqualTo(comentario.getId());
        assertThat(data.getTexto()).isEqualTo("Hola equipo");
        assertThat(data.getFecha()).isEqualTo(comentario.getFecha());
        assertThat(data.getTareaId()).isEqualTo(tarea.getId());
        assertThat(data.getAutorId()).isEqualTo(usuario.getId());
        assertThat(data.getAutorNombre()).isEqualTo("Ana");
        assertThat(data.getAutorEmail()).isEqualTo("autor@ua");
    }

    @Test
    public void comentarioNuevoNoEstaEditado() {
        // GIVEN una tarea de equipo en la BD
        Usuario usuario = usuarioRepository.save(new Usuario("autor@ua"));
        Tarea tarea = addTareaEquipoBD(usuario);

        // WHEN creamos y guardamos un comentario
        Comentario comentario = new Comentario(tarea, usuario, "Hola equipo");
        assertThat(comentario.getFechaEdicion()).isNull();
        comentario = comentarioRepository.save(comentario);

        // THEN al recuperarlo sigue sin fecha de edición
        Comentario comentarioBD = comentarioRepository.findById(comentario.getId()).orElse(null);
        assertThat(comentarioBD).isNotNull();
        assertThat(comentarioBD.getFechaEdicion()).isNull();
    }

    @Test
    public void grabarYRecuperarFechaEdicion() {
        // GIVEN un comentario guardado (sin @Transactional: se lee de la BD, no de la caché)
        Usuario usuario = usuarioRepository.save(new Usuario("autor@ua"));
        Tarea tarea = addTareaEquipoBD(usuario);
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 1, 10, 30);
        LocalDateTime fechaEdicion = LocalDateTime.of(2026, 12, 2, 18, 45);
        Comentario comentario = new Comentario(tarea, usuario, "Hola equipo");
        comentario.setFecha(fecha);
        comentario = comentarioRepository.save(comentario);

        // WHEN le ponemos fecha de edición y lo volvemos a guardar
        comentario.setTexto("Hola equipo, corregido");
        comentario.setFechaEdicion(fechaEdicion);
        comentarioRepository.save(comentario);

        // THEN se recupera con la fecha de edición y la fecha original no cambia
        Comentario comentarioBD = comentarioRepository.findById(comentario.getId()).orElse(null);
        assertThat(comentarioBD).isNotNull();
        assertThat(comentarioBD.getTexto()).isEqualTo("Hola equipo, corregido");
        assertThat(comentarioBD.getFechaEdicion()).isEqualTo(fechaEdicion);
        assertThat(comentarioBD.getFecha()).isEqualTo(fecha);
    }

    @Test
    @Transactional
    public void mapearFechaEdicionAComentarioData() {
        // GIVEN un comentario sin editar y otro editado
        Usuario usuario = usuarioRepository.save(new Usuario("autor@ua"));
        Tarea tarea = addTareaEquipoBD(usuario);
        LocalDateTime fechaEdicion = LocalDateTime.of(2026, 12, 2, 18, 45);
        Comentario sinEditar = comentarioRepository.save(new Comentario(tarea, usuario, "Sin editar"));
        Comentario editado = new Comentario(tarea, usuario, "Editado");
        editado.setFechaEdicion(fechaEdicion);
        editado = comentarioRepository.save(editado);

        // WHEN los pasamos a DTO
        ComentarioData dataSinEditar = modelMapper.map(sinEditar, ComentarioData.class);
        ComentarioData dataEditado = modelMapper.map(editado, ComentarioData.class);

        // THEN ModelMapper copia la fecha de edición
        assertThat(dataSinEditar.getFechaEdicion()).isNull();
        assertThat(dataEditado.getFechaEdicion()).isEqualTo(fechaEdicion);
    }
}

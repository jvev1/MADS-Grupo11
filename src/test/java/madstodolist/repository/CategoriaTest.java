package madstodolist.repository;

import madstodolist.model.Categoria;
import madstodolist.model.ColorCategoria;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// Tests de repositorio de la historia 019 Categorías personalizadas con color (issue #35).
// Comprueban que la entidad Categoria se guarda en la BD y su relación con usuarios y tareas.
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class CategoriaTest {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TareaRepository tareaRepository;

    @Test
    public void crearCategoria() {
        // GIVEN un usuario
        Usuario usuario = new Usuario("categorias@ua");

        // WHEN creamos una categoría con nombre y color
        Categoria categoria = new Categoria(usuario, "Trabajo", ColorCategoria.AZUL);

        // THEN guarda los tres datos
        assertThat(categoria.getNombre()).isEqualTo("Trabajo");
        assertThat(categoria.getColor()).isEqualTo(ColorCategoria.AZUL);
        assertThat(categoria.getUsuario()).isEqualTo(usuario);
    }

    @Test
    @Transactional
    public void grabarYBuscarCategoria() {
        // GIVEN un usuario guardado en la BD
        Usuario usuario = new Usuario("categorias@ua");
        usuarioRepository.save(usuario);

        // WHEN guardamos una categoría suya
        Categoria categoria = new Categoria(usuario, "Trabajo", ColorCategoria.AZUL);
        categoriaRepository.save(categoria);

        // THEN tiene id y la podemos recuperar con todos sus datos
        assertThat(categoria.getId()).isNotNull();
        Categoria categoriaBD = categoriaRepository.findById(categoria.getId()).orElse(null);
        assertThat(categoriaBD).isNotNull();
        assertThat(categoriaBD.getNombre()).isEqualTo("Trabajo");
        assertThat(categoriaBD.getColor()).isEqualTo(ColorCategoria.AZUL);
        assertThat(categoriaBD.getUsuario().getId()).isEqualTo(usuario.getId());
    }

    @Test
    @Transactional
    public void buscarCategoriasDeUnUsuarioOrdenadasPorNombre() {
        // GIVEN dos usuarios con categorías
        Usuario ana = usuarioRepository.save(new Usuario("ana@ua"));
        Usuario pepe = usuarioRepository.save(new Usuario("pepe@ua"));
        categoriaRepository.save(new Categoria(ana, "Trabajo", ColorCategoria.AZUL));
        categoriaRepository.save(new Categoria(ana, "Estudios", ColorCategoria.VERDE));
        categoriaRepository.save(new Categoria(pepe, "Personal", ColorCategoria.ROSA));

        // WHEN buscamos las de Ana
        List<Categoria> categorias = categoriaRepository.findByUsuarioIdOrderByNombreAsc(ana.getId());

        // THEN salen solo las suyas, por orden alfabético
        assertThat(categorias.stream().map(Categoria::getNombre).collect(Collectors.toList()))
                .containsExactly("Estudios", "Trabajo");
    }

    @Test
    @Transactional
    public void tareaGuardaSuCategoria() {
        // GIVEN un usuario con una categoría y una tarea
        Usuario usuario = usuarioRepository.save(new Usuario("categorias@ua"));
        Categoria categoria = categoriaRepository.save(new Categoria(usuario, "Trabajo", ColorCategoria.AZUL));
        Tarea tarea = new Tarea(usuario, "Preparar la reunión");

        // WHEN le asignamos la categoría y la guardamos
        tarea.setCategoria(categoria);
        tareaRepository.save(tarea);

        // THEN al recuperarla tiene esa categoría, y la búsqueda por categoría la encuentra
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getCategoria()).isEqualTo(categoria);
        assertThat(tareaRepository.findByCategoriaId(categoria.getId())).containsExactly(tarea);
    }
}

package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorCategoria;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de servicio de la historia 019 Categorías personalizadas con color (issue #35)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class CategoriaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario con el email indicado y devuelve su id
    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Nombres de las categorías de un usuario, para comparar fácilmente
    private List<String> nombres(Long usuarioId) {
        return categoriaService.categoriasUsuario(usuarioId).stream()
                .map(CategoriaData::getNombre)
                .collect(Collectors.toList());
    }

    @Test
    public void crearCategoriaYListarla() {
        Long usuarioId = addUsuario("ana@ua");

        // WHEN creamos la categoría "Trabajo" de color azul
        CategoriaData categoria = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);

        // THEN aparece en sus categorías con ese color
        assertThat(categoria.getId()).isNotNull();
        List<CategoriaData> categorias = categoriaService.categoriasUsuario(usuarioId);
        assertThat(categorias).hasSize(1);
        assertThat(categorias.get(0).getNombre()).isEqualTo("Trabajo");
        assertThat(categorias.get(0).getColor()).isEqualTo(ColorCategoria.AZUL);
        assertThat(categorias.get(0).getUsuarioId()).isEqualTo(usuarioId);
    }

    @Test
    public void categoriasSalenOrdenadasPorNombre() {
        Long usuarioId = addUsuario("ana@ua");
        categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);
        categoriaService.crearCategoria(usuarioId, "Estudios", ColorCategoria.VERDE);
        categoriaService.crearCategoria(usuarioId, "Personal", ColorCategoria.ROSA);

        assertThat(nombres(usuarioId)).containsExactly("Estudios", "Personal", "Trabajo");
    }

    @Test
    public void noSePuedeCrearCategoriaSinNombre() {
        Long usuarioId = addUsuario("ana@ua");

        // Un nombre vacío o solo con espacios no vale
        assertThatThrownBy(() -> categoriaService.crearCategoria(usuarioId, "   ", ColorCategoria.AZUL))
                .isInstanceOf(CategoriaServiceException.class);
        assertThat(nombres(usuarioId)).isEmpty();
    }

    @Test
    public void noSePuedeRepetirNombreParaElMismoUsuario() {
        Long usuarioId = addUsuario("ana@ua");
        categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);

        // Tampoco vale el mismo nombre con otras mayúsculas
        assertThatThrownBy(() -> categoriaService.crearCategoria(usuarioId, "trabajo", ColorCategoria.ROJO))
                .isInstanceOf(CategoriaServiceException.class);
        assertThat(nombres(usuarioId)).containsExactly("Trabajo");
    }

    @Test
    public void otroUsuarioPuedeUsarElMismoNombre() {
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        // WHEN Pepe crea también "Trabajo", THEN se permite: cada usuario tiene sus categorías
        categoriaService.crearCategoria(pepeId, "Trabajo", ColorCategoria.VERDE);
        assertThat(nombres(pepeId)).containsExactly("Trabajo");
    }

    @Test
    public void modificarCategoriaCambiaNombreYColor() {
        Long usuarioId = addUsuario("ana@ua");
        CategoriaData categoria = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);

        // WHEN la modificamos
        categoriaService.modificarCategoria(categoria.getId(), "Oficina", ColorCategoria.NARANJA);

        // THEN se guardan los dos cambios
        CategoriaData modificada = categoriaService.findById(categoria.getId());
        assertThat(modificada.getNombre()).isEqualTo("Oficina");
        assertThat(modificada.getColor()).isEqualTo(ColorCategoria.NARANJA);
    }

    @Test
    public void asignarCategoriaATarea() {
        Long usuarioId = addUsuario("ana@ua");
        CategoriaData categoria = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Preparar la reunión");

        // WHEN asignamos la categoría a la tarea
        tareaService.asignarCategoria(tarea.getId(), categoria.getId());

        // THEN la tarea lleva el nombre y el color de la categoría
        TareaData tareaBD = tareaService.findById(tarea.getId());
        assertThat(tareaBD.getCategoriaId()).isEqualTo(categoria.getId());
        assertThat(tareaBD.getCategoriaNombre()).isEqualTo("Trabajo");
        assertThat(tareaBD.getCategoriaColor()).isEqualTo(ColorCategoria.AZUL);

        // WHEN asignamos null, THEN la tarea se queda sin categoría
        tareaService.asignarCategoria(tarea.getId(), null);
        assertThat(tareaService.findById(tarea.getId()).getCategoriaId()).isNull();
    }

    @Test
    public void cambiarColorDeLaCategoriaSeVeEnSusTareas() {
        Long usuarioId = addUsuario("ana@ua");
        CategoriaData categoria = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Preparar la reunión");
        tareaService.asignarCategoria(tarea.getId(), categoria.getId());

        // WHEN cambiamos el color de la categoría
        categoriaService.modificarCategoria(categoria.getId(), "Trabajo", ColorCategoria.VERDE);

        // THEN la tarea muestra el color nuevo
        assertThat(tareaService.findById(tarea.getId()).getCategoriaColor()).isEqualTo(ColorCategoria.VERDE);
    }

    @Test
    public void borrarCategoriaDejaSusTareasSinCategoria() {
        Long usuarioId = addUsuario("ana@ua");
        CategoriaData categoria = categoriaService.crearCategoria(usuarioId, "Trabajo", ColorCategoria.AZUL);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Preparar la reunión");
        tareaService.asignarCategoria(tarea.getId(), categoria.getId());

        // WHEN borramos la categoría
        categoriaService.borrarCategoria(categoria.getId());

        // THEN la categoría ya no existe, pero la tarea sigue, sin categoría
        assertThat(categoriaService.findById(categoria.getId())).isNull();
        TareaData tareaBD = tareaService.findById(tarea.getId());
        assertThat(tareaBD).isNotNull();
        assertThat(tareaBD.getCategoriaId()).isNull();
    }

    @Test
    public void noSePuedeAsignarLaCategoriaDeOtroUsuario() {
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        CategoriaData categoriaDePepe = categoriaService.crearCategoria(pepeId, "Trabajo", ColorCategoria.AZUL);
        TareaData tareaDeAna = tareaService.nuevaTareaUsuario(anaId, "Tarea de Ana");

        // WHEN intentamos poner a la tarea de Ana una categoría de Pepe, THEN error
        assertThatThrownBy(() -> tareaService.asignarCategoria(tareaDeAna.getId(), categoriaDePepe.getId()))
                .isInstanceOf(TareaServiceException.class);
        assertThat(tareaService.findById(tareaDeAna.getId()).getCategoriaId()).isNull();
    }
}

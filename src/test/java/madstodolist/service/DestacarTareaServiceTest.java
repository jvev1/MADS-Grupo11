package madstodolist.service;

import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// Tests de servicio de la historia 017 Destacar tareas (issue #33)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class DestacarTareaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario de prueba y devuelve su id
    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("destacar@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Devuelve solo los títulos del listado, para comprobar el orden fácilmente
    private List<String> titulos(Long usuarioId) {
        return tareaService.allTareasUsuario(usuarioId).stream()
                .map(TareaData::getTitulo)
                .collect(Collectors.toList());
    }

    @Test
    public void tareaNuevaNoEstaDestacada() {
        Long usuarioId = addUsuarioBD();

        // WHEN creamos una tarea
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Hacer la compra");

        // THEN por defecto no está destacada
        assertThat(tareaService.findById(tarea.getId()).isDestacada()).isFalse();
    }

    @Test
    public void cambiarDestacadaMarcaYDesmarcaLaTarea() {
        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Entregar la práctica");

        // WHEN la destacamos, THEN queda destacada
        tareaService.cambiarDestacada(tarea.getId());
        assertThat(tareaService.findById(tarea.getId()).isDestacada()).isTrue();

        // WHEN volvemos a pulsar, THEN deja de estar destacada
        tareaService.cambiarDestacada(tarea.getId());
        assertThat(tareaService.findById(tarea.getId()).isDestacada()).isFalse();
    }

    @Test
    public void tareasDestacadasSalenPrimeroEnElListado() {
        // GIVEN tres tareas creadas en orden A, B, C
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "A");
        tareaService.nuevaTareaUsuario(usuarioId, "B");
        TareaData c = tareaService.nuevaTareaUsuario(usuarioId, "C");

        // WHEN destacamos C
        tareaService.cambiarDestacada(c.getId());

        // THEN C sale la primera y el resto mantiene su orden
        assertThat(titulos(usuarioId)).containsExactly("C", "A", "B");

        // WHEN la desmarcamos, THEN vuelve a su posición
        tareaService.cambiarDestacada(c.getId());
        assertThat(titulos(usuarioId)).containsExactly("A", "B", "C");
    }
}

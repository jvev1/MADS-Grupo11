package madstodolist.service;

import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.PrioridadTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

// Tests de servicio de la historia 016 Prioridad de las tareas (issue #32)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class PrioridadTareaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario de prueba y devuelve su id
    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("prioridad@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void tareaCreadaSinPrioridadEsMedia() {
        // GIVEN un usuario
        Long usuarioId = addUsuarioBD();

        // WHEN creamos una tarea con el método de siempre (sin prioridad)
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Hacer la compra");

        // THEN su prioridad por defecto es MEDIA
        assertThat(tareaService.findById(tarea.getId()).getPrioridad()).isEqualTo(PrioridadTarea.MEDIA);
    }

    @Test
    public void tareaCreadaConPrioridadAlta() {
        Long usuarioId = addUsuarioBD();

        // WHEN creamos una tarea indicando la prioridad
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Entregar la práctica", PrioridadTarea.ALTA);

        // THEN se guarda con esa prioridad
        assertThat(tareaService.findById(tarea.getId()).getPrioridad()).isEqualTo(PrioridadTarea.ALTA);
    }

    @Test
    public void tareaCreadaConPrioridadNulaEsMedia() {
        Long usuarioId = addUsuarioBD();

        // WHEN el formulario no envía prioridad (llega null)
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Llamar al banco", null);

        // THEN se usa MEDIA
        assertThat(tareaService.findById(tarea.getId()).getPrioridad()).isEqualTo(PrioridadTarea.MEDIA);
    }

    @Test
    public void modificarTareaCambiaTituloYPrioridad() {
        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Leer un libro", PrioridadTarea.ALTA);

        // WHEN modificamos título y prioridad
        tareaService.modificaTarea(tarea.getId(), "Leer dos libros", PrioridadTarea.BAJA);

        // THEN se guardan los dos cambios
        TareaData modificada = tareaService.findById(tarea.getId());
        assertThat(modificada.getTitulo()).isEqualTo("Leer dos libros");
        assertThat(modificada.getPrioridad()).isEqualTo(PrioridadTarea.BAJA);
    }
}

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

// Test de servicio del filtro por categoría de la historia 019 (amplía el buscador de la 018):
// buscarTareasUsuario(usuario, texto, prioridad, idCategoria, orden)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class CategoriaFiltroServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    TareaService tareaService;

    @Test
    public void filtrarPorCategoriaDevuelveSoloSusTareas() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ana@ua");
        usuario.setPassword("123");
        Long anaId = usuarioService.registrar(usuario).getId();
        CategoriaData trabajo = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        TareaData informe = tareaService.nuevaTareaUsuario(anaId, "Preparar el informe");
        tareaService.asignarCategoria(informe.getId(), trabajo.getId());
        tareaService.nuevaTareaUsuario(anaId, "Ir al gimnasio");
        TareaData reunion = tareaService.nuevaTareaUsuario(anaId, "Reunión de equipo");
        tareaService.asignarCategoria(reunion.getId(), trabajo.getId());

        // WHEN filtramos por Trabajo
        List<TareaData> tareas = tareaService.buscarTareasUsuario(anaId, null, null, trabajo.getId(), null);

        // THEN solo salen sus dos tareas
        assertThat(tareas.stream().map(TareaData::getTitulo).collect(Collectors.toList()))
                .containsExactly("Preparar el informe", "Reunión de equipo");

        // y sin filtro de categoría (null) salen las tres
        assertThat(tareaService.buscarTareasUsuario(anaId, null, null, null, null)).hasSize(3);
    }
}

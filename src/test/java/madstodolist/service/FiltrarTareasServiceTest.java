package madstodolist.service;

import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.PrioridadTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// Tests de servicio de la historia 018 Filtrar y ordenar el listado de tareas (issue #34).
// buscarTareasUsuario(usuario, texto, prioridad, orden): texto y prioridad pueden ser null (= sin filtro)
// y orden puede ser null (= destacadas primero), "prioridad" o "alfabetico".
@SpringBootTest
@Sql(scripts = "/clean-db.sql")   // vacía la BD de test antes de cada test
public class FiltrarTareasServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario de prueba y devuelve su id
    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("filtrar@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Convierte una lista de tareas en la lista de sus títulos, para comparar fácilmente
    private List<String> titulos(List<TareaData> tareas) {
        return tareas.stream().map(TareaData::getTitulo).collect(Collectors.toList());
    }

    @Test
    public void buscarPorTextoSinDistinguirMayusculas() {
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "Comprar pan");
        tareaService.nuevaTareaUsuario(usuarioId, "Llamar al banco");
        tareaService.nuevaTareaUsuario(usuarioId, "comprar leche");

        // WHEN buscamos "COMPRAR" en mayúsculas
        List<TareaData> tareas = tareaService.buscarTareasUsuario(usuarioId, "COMPRAR", null, null);

        // THEN salen las dos tareas que contienen "comprar"
        assertThat(titulos(tareas)).containsExactly("Comprar pan", "comprar leche");
    }

    @Test
    public void filtrarPorPrioridad() {
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "Entregar práctica", PrioridadTarea.ALTA);
        tareaService.nuevaTareaUsuario(usuarioId, "Regar plantas", PrioridadTarea.BAJA);
        tareaService.nuevaTareaUsuario(usuarioId, "Pagar luz", PrioridadTarea.ALTA);

        // WHEN filtramos por ALTA
        List<TareaData> tareas = tareaService.buscarTareasUsuario(usuarioId, null, PrioridadTarea.ALTA, null);

        // THEN solo salen las de prioridad alta
        assertThat(titulos(tareas)).containsExactly("Entregar práctica", "Pagar luz");
    }

    @Test
    public void buscarYFiltrarALaVez() {
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "Comprar pan", PrioridadTarea.ALTA);
        tareaService.nuevaTareaUsuario(usuarioId, "Comprar flores", PrioridadTarea.BAJA);
        tareaService.nuevaTareaUsuario(usuarioId, "Pagar luz", PrioridadTarea.ALTA);

        // WHEN buscamos "comprar" y filtramos por ALTA
        List<TareaData> tareas = tareaService.buscarTareasUsuario(usuarioId, "comprar", PrioridadTarea.ALTA, null);

        // THEN solo sale la que cumple las dos condiciones
        assertThat(titulos(tareas)).containsExactly("Comprar pan");
    }

    @Test
    public void ordenarPorPrioridad() {
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "Baja", PrioridadTarea.BAJA);
        tareaService.nuevaTareaUsuario(usuarioId, "Alta", PrioridadTarea.ALTA);
        tareaService.nuevaTareaUsuario(usuarioId, "Media", PrioridadTarea.MEDIA);

        // WHEN ordenamos por prioridad
        List<TareaData> tareas = tareaService.buscarTareasUsuario(usuarioId, null, null, "prioridad");

        // THEN primero alta, luego media y luego baja
        assertThat(titulos(tareas)).containsExactly("Alta", "Media", "Baja");
    }

    @Test
    public void ordenarAlfabeticamente() {
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "banana");
        tareaService.nuevaTareaUsuario(usuarioId, "Cereza");
        tareaService.nuevaTareaUsuario(usuarioId, "almendra");

        // WHEN ordenamos alfabéticamente (sin distinguir mayúsculas)
        List<TareaData> tareas = tareaService.buscarTareasUsuario(usuarioId, null, null, "alfabetico");

        // THEN salen en orden alfabético
        assertThat(titulos(tareas)).containsExactly("almendra", "banana", "Cereza");
    }

    @Test
    public void sinFiltrosDevuelveTodasConLasDestacadasPrimero() {
        Long usuarioId = addUsuarioBD();
        tareaService.nuevaTareaUsuario(usuarioId, "A");
        TareaData b = tareaService.nuevaTareaUsuario(usuarioId, "B");
        tareaService.cambiarDestacada(b.getId());

        // WHEN no hay filtros (texto vacío, sin prioridad ni orden)
        List<TareaData> tareas = tareaService.buscarTareasUsuario(usuarioId, "", null, null);

        // THEN salen todas, igual que en el listado normal
        assertThat(titulos(tareas)).containsExactly("B", "A");
    }
}

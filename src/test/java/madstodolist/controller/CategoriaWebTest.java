package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.CategoriaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorCategoria;
import madstodolist.service.CategoriaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la página "Mis categorías" de la historia 019 (issue #35).
// Rutas: GET/POST /usuarios/{id}/categorias (listar y crear),
//        GET/POST /categorias/{id}/editar y POST /categorias/{id}/borrar
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class CategoriaWebTest {

    @Autowired
    private MockMvc mockMvc;              // simula peticiones HTTP

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CategoriaService categoriaService;

    @MockBean
    private ManagerUserSession managerUserSession; // sesión falsa: decidimos quién está logeado

    // Registra un usuario con el email indicado y devuelve su id
    private Long addUsuario(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Deja "logeado" al usuario indicado
    private void logear(Long usuarioId) {
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
    }

    @Test
    public void menuTieneEnlaceAMisCategorias() throws Exception {
        // Con sesión, el menú enlaza a la página de categorías del usuario
        this.mockMvc.perform(get("/about")
                        .sessionAttr("idUsuarioLogeado", 1L)
                        .sessionAttr("nombreUsuarioLogeado", "Ana"))
                .andExpect(content().string(containsString("href=\"/usuarios/1/categorias\"")));

        // Sin sesión, no aparece
        this.mockMvc.perform(get("/about"))
                .andExpect(content().string(not(containsString("/categorias"))));
    }

    @Test
    public void paginaMuestraMisCategoriasYElFormulario() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        // THEN la página lista "Trabajo" y tiene el formulario de nueva categoría (nombre y color)
        this.mockMvc.perform(get("/usuarios/" + anaId + "/categorias"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Trabajo"),
                        containsString("name=\"nombre\""),
                        containsString("name=\"color\""))));
    }

    @Test
    public void crearCategoriaDesdeElFormulario() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);

        // WHEN enviamos el formulario, THEN volvemos a la página con un mensaje
        this.mockMvc.perform(post("/usuarios/" + anaId + "/categorias")
                        .param("nombre", "Trabajo")
                        .param("color", "AZUL"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/categorias"))
                .andExpect(flash().attributeExists("mensaje"));

        // THEN la categoría existe con ese color
        assertThat(categoriaService.categoriasUsuario(anaId)).hasSize(1);
        assertThat(categoriaService.categoriasUsuario(anaId).get(0).getColor()).isEqualTo(ColorCategoria.AZUL);
    }

    @Test
    public void crearCategoriaSinNombreOConNombreRepetidoMuestraError() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        // Sin nombre: error y no se crea
        this.mockMvc.perform(post("/usuarios/" + anaId + "/categorias")
                        .param("nombre", "")
                        .param("color", "VERDE"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/categorias"))
                .andExpect(flash().attributeExists("error"));

        // Nombre repetido: error y no se crea
        this.mockMvc.perform(post("/usuarios/" + anaId + "/categorias")
                        .param("nombre", "trabajo")
                        .param("color", "VERDE"))
                .andExpect(flash().attributeExists("error"));

        assertThat(categoriaService.categoriasUsuario(anaId)).hasSize(1);
    }

    @Test
    public void editarCategoria() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        CategoriaData categoria = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        // El formulario de edición sale con el nombre actual
        this.mockMvc.perform(get("/categorias/" + categoria.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Trabajo\"")));

        // WHEN guardamos nombre y color nuevos, THEN volvemos a la lista y se han guardado
        this.mockMvc.perform(post("/categorias/" + categoria.getId() + "/editar")
                        .param("nombre", "Oficina")
                        .param("color", "NARANJA"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/categorias"));

        CategoriaData modificada = categoriaService.findById(categoria.getId());
        assertThat(modificada.getNombre()).isEqualTo("Oficina");
        assertThat(modificada.getColor()).isEqualTo(ColorCategoria.NARANJA);
    }

    @Test
    public void borrarCategoria() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);
        CategoriaData categoria = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);

        this.mockMvc.perform(post("/categorias/" + categoria.getId() + "/borrar"))
                .andExpect(redirectedUrl("/usuarios/" + anaId + "/categorias"));

        assertThat(categoriaService.findById(categoria.getId())).isNull();
    }

    @Test
    public void otroUsuarioNoPuedeVerEditarNiBorrarMisCategorias() throws Exception {
        // GIVEN una categoría de Ana, y Pepe logeado
        Long anaId = addUsuario("ana@ua");
        Long pepeId = addUsuario("pepe@ua");
        CategoriaData categoria = categoriaService.crearCategoria(anaId, "Trabajo", ColorCategoria.AZUL);
        logear(pepeId);

        // THEN todo devuelve 401 (no autorizado)
        this.mockMvc.perform(get("/usuarios/" + anaId + "/categorias"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/categorias/" + categoria.getId() + "/editar"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/categorias/" + categoria.getId() + "/editar")
                        .param("nombre", "Robada")
                        .param("color", "ROJO"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/categorias/" + categoria.getId() + "/borrar"))
                .andExpect(status().isUnauthorized());

        // y la categoría de Ana sigue igual
        assertThat(categoriaService.findById(categoria.getId()).getNombre()).isEqualTo("Trabajo");
    }

    @Test
    public void categoriaQueNoExisteDevuelve404() throws Exception {
        Long anaId = addUsuario("ana@ua");
        logear(anaId);

        this.mockMvc.perform(get("/categorias/9999/editar"))
                .andExpect(status().isNotFound());
    }
}

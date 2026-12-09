package madstodolist.service;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EquipoServiceTest {

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Test
    public void crearRecuperarEquipo() {
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThat(equipo.getId()).isNotNull();

        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd).isNotNull();
        assertThat(equipoBd.getNombre()).isEqualTo("Proyecto 1");
    }

    @Test
    public void crearEquipoNombreVacioLanzaExcepcion() {
        assertThatThrownBy(() -> equipoService.crearEquipo(""))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.crearEquipo("   "))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.crearEquipo(null))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void modificarNombreEquipo() {
        // GIVEN
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");

        // WHEN
        EquipoData equipoModificado = equipoService.modificarNombreEquipo(equipo.getId(), "Proyecto 2");

        // THEN
        assertThat(equipoModificado.getNombre()).isEqualTo("Proyecto 2");
        assertThat(equipoService.recuperarEquipo(equipo.getId()).getNombre()).isEqualTo("Proyecto 2");
    }

    @Test
    public void modificarNombreEquipoExcepciones() {
        // Equipo inexistente
        assertThatThrownBy(() -> equipoService.modificarNombreEquipo(1L, "Proyecto 2"))
                .isInstanceOf(EquipoServiceException.class);

        // Nombre vacío, en blanco o nulo
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThatThrownBy(() -> equipoService.modificarNombreEquipo(equipo.getId(), ""))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.modificarNombreEquipo(equipo.getId(), "   "))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.modificarNombreEquipo(equipo.getId(), null))
                .isInstanceOf(EquipoServiceException.class);

        // El nombre no ha cambiado
        assertThat(equipoService.recuperarEquipo(equipo.getId()).getNombre()).isEqualTo("Proyecto 1");
    }

    @Test
    public void listadoEquiposOrdenAlfabetico() {
        // GIVEN
        // Dos equipos en la base de datos
        equipoService.crearEquipo("Proyecto BBB");
        equipoService.crearEquipo("Proyecto AAA");

        // WHEN
        // Recuperamos los equipos
        List<EquipoData> equipos = equipoService.findAllOrdenadoPorNombre();

        // THEN
        // Los equipos están ordenados por nombre
        assertThat(equipos).hasSize(2);
        assertThat(equipos.get(0).getNombre()).isEqualTo("Proyecto AAA");
        assertThat(equipos.get(1).getNombre()).isEqualTo("Proyecto BBB");
    }

    @Test
    public void añadirUsuarioAEquipo() {
        // GIVEN
        // Un usuario y un equipo en la base de datos
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");

        // WHEN
        // Añadimos el usuario al equipo
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());

        // THEN
        // El usuario pertenece al equipo
        List<UsuarioData> usuarios = equipoService.usuariosEquipo(equipo.getId());
        assertThat(usuarios).hasSize(1);
        assertThat(usuarios.get(0).getEmail()).isEqualTo("user@ua");
    }

    @Test
    public void añadirUsuarioYaPerteneceAEquipoLanzaExcepcion() {
        // GIVEN
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        UsuarioData usuarioBd = usuarioService.registrar(usuario);
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuarioBd.getId());

        // WHEN, THEN
        // Volver a añadirlo
        assertThatThrownBy(() -> equipoService.añadirUsuarioAEquipo(equipo.getId(), usuarioBd.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void recuperarEquiposDeUsuario() {
        // GIVEN
        // Un usuario y dos equipos en la base de datos
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);
        EquipoData equipo1 = equipoService.crearEquipo("Proyecto 1");
        EquipoData equipo2 = equipoService.crearEquipo("Proyecto 2");
        equipoService.añadirUsuarioAEquipo(equipo1.getId(), usuario.getId());
        equipoService.añadirUsuarioAEquipo(equipo2.getId(), usuario.getId());

        // WHEN
        // Recuperamos los equipos del usuario
        List<EquipoData> equipos = equipoService.equiposUsuario(usuario.getId());

        // THEN
        // El usuario pertenece a los dos equipos
        assertThat(equipos).hasSize(2);
        assertThat(equipos.get(0).getNombre()).isEqualTo("Proyecto 1");
        assertThat(equipos.get(1).getNombre()).isEqualTo("Proyecto 2");
    }

    @Test
    public void eliminarUsuarioDeEquipo() {
        // GIVEN
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());

        // WHEN
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), usuario.getId());

        // THEN
        assertThat(equipoService.usuariosEquipo(equipo.getId())).isEmpty();
        assertThat(equipoService.equiposUsuario(usuario.getId())).isEmpty();
    }

    @Test
    public void borrarEquipo() {
        // GIVEN
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);
        EquipoData equipo1 = equipoService.crearEquipo("Proyecto 1");
        EquipoData equipo2 = equipoService.crearEquipo("Proyecto 2");
        equipoService.añadirUsuarioAEquipo(equipo1.getId(), usuario.getId());
        equipoService.añadirUsuarioAEquipo(equipo2.getId(), usuario.getId());

        // WHEN
        equipoService.borrarEquipo(equipo1.getId());

        // THEN
        assertThatThrownBy(() -> equipoService.recuperarEquipo(equipo1.getId()))
                .isInstanceOf(EquipoServiceException.class);
        assertThat(usuarioService.findById(usuario.getId())).isNotNull();
        List<EquipoData> equiposUsuario = equipoService.equiposUsuario(usuario.getId());
        assertThat(equiposUsuario).hasSize(1);
        assertThat(equiposUsuario.get(0).getNombre()).isEqualTo("Proyecto 2");
    }

    @Test
    public void borrarEquipoInexistenteLanzaExcepcion() {
        // GIVEN
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");

        // WHEN, THEN
        assertThatThrownBy(() -> equipoService.borrarEquipo(equipo.getId() + 1))
                .isInstanceOf(EquipoServiceException.class);
        assertThat(equipoService.findAllOrdenadoPorNombre()).hasSize(1);
    }

    @Test
    public void eliminarUsuarioDeEquipoExcepciones() {
        // No existe ni el equipo ni el usuario
        assertThatThrownBy(() -> equipoService.eliminarUsuarioDeEquipo(1L, 1L))
                .isInstanceOf(EquipoServiceException.class);

        // Existe el equipo pero no el usuario
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThatThrownBy(() -> equipoService.eliminarUsuarioDeEquipo(equipo.getId(), 1L))
                .isInstanceOf(EquipoServiceException.class);

        // Existen los dos, pero el usuario no pertenece al equipo
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        UsuarioData usuarioBd = usuarioService.registrar(usuario);
        assertThatThrownBy(() -> equipoService.eliminarUsuarioDeEquipo(equipo.getId(), usuarioBd.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void comprobarExcepciones() {
        // Comprobamos las excepciones lanzadas por los métodos
        assertThatThrownBy(() -> equipoService.recuperarEquipo(1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.añadirUsuarioAEquipo(1L, 1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.usuariosEquipo(1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.equiposUsuario(1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.numUsuariosEquipo(1L))
                .isInstanceOf(EquipoServiceException.class);

        // Creamos un equipo pero no un usuario y comprobamos que también se lanza una excepción
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThatThrownBy(() -> equipoService.añadirUsuarioAEquipo(equipo.getId(), 1L))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void contarUsuariosEquipo() {
        //Given
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        UsuarioData usuario2 = new UsuarioData();
        usuario2.setEmail("user@umh");
        usuario2.setPassword("123");
        usuario2 = usuarioService.registrar(usuario2);

        //Comprobamos que no hay usuarios en el equipo
        assertThat(equipoService.numUsuariosEquipo(equipo.getId())).isEqualTo(0);

        //When
        equipoService.añadirUsuarioAEquipo(equipo.getId(),usuario.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(),usuario2.getId());

        //Then
        assertThat(equipoService.numUsuariosEquipo(equipo.getId())).isEqualTo(2);

    }

    @Test
    public void crearEquipoConDescripcion() {
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", "Equipo de pruebas");
        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd.getDescripcion()).isEqualTo("Equipo de pruebas");
    }

    @Test
    public void crearEquipoSinDescripcion() {
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThat(equipoService.recuperarEquipo(equipo.getId()).getDescripcion()).isNull();
    }

    @Test
    public void modificarEquipoCambiaNombreYDescripcion() {
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", "Antigua");
        equipoService.modificarEquipo(equipo.getId(), "Proyecto 2", "Nueva");
        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd.getNombre()).isEqualTo("Proyecto 2");
        assertThat(equipoBd.getDescripcion()).isEqualTo("Nueva");
    }
    
    private UsuarioData registrarUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    @Test
    public void crearEquipoConCreadorLoHaceMiembroYResponsable() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");

        // WHEN
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", "Descripción", creador.getId());

        // THEN
        // El creador es miembro y responsable
        assertThat(equipo.getResponsableId()).isEqualTo(creador.getId());
        assertThat(equipo.getResponsableNombre()).isEqualTo("Ana");
        assertThat(equipoService.esMiembro(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.usuariosEquipo(equipo.getId())).hasSize(1);
        assertThat(equipoService.responsableEquipo(equipo.getId()).getEmail()).isEqualTo("creador@ua");
        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd.getResponsableId()).isEqualTo(creador.getId());
        assertThat(equipoBd.getDescripcion()).isEqualTo("Descripción");
    }

    @Test
    public void crearEquipoConCreadorExcepciones() {
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        // Nombre vacío
        assertThatThrownBy(() -> equipoService.crearEquipo("  ", null, creador.getId()))
                .isInstanceOf(EquipoServiceException.class);
        // Creador inexistente
        assertThatThrownBy(() -> equipoService.crearEquipo("Proyecto 1", null, creador.getId() + 1000))
                .isInstanceOf(EquipoServiceException.class);
        assertThat(equipoService.findAllOrdenadoPorNombre()).isEmpty();
    }

    @Test
    public void esResponsable() {
        // GIVEN
        // Un equipo con responsable y otro miembro, y un equipo antiguo sin responsable
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        UsuarioData miembro = registrarUsuario("miembro@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        EquipoData antiguo = equipoService.crearEquipo("Proyecto antiguo");
        equipoService.añadirUsuarioAEquipo(antiguo.getId(), creador.getId());

        // THEN
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.esResponsable(equipo.getId(), miembro.getId())).isFalse();
        assertThat(equipoService.esResponsable(antiguo.getId(), creador.getId())).isFalse();
        assertThat(equipoService.responsableEquipo(antiguo.getId())).isNull();
    }

    @Test
    public void expulsarMiembroDejaSusTareasSinAsignar() {
        // GIVEN
        // Un equipo con un miembro que se encarga de una tarea del equipo
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        UsuarioData miembro = registrarUsuario("miembro@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        TareaData tarea = tareaService.nuevaTareaEquipo(equipo.getId(), miembro.getId(), "Tarea del miembro");
        tareaService.asignarResponsable(tarea.getId(), miembro.getId());

        // WHEN
        // Se expulsa al miembro
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), miembro.getId());

        // THEN
        // Ya no es miembro y su tarea del equipo queda sin asignar
        assertThat(equipoService.esMiembro(equipo.getId(), miembro.getId())).isFalse();
        assertThat(equipoService.equiposUsuario(miembro.getId())).isEmpty();
        assertThat(tareaService.findById(tarea.getId()).getResponsableId()).isNull();
        assertThat(tareaService.tareasAsignadas(miembro.getId())).isEmpty();
    }

    @Test
    public void responsableNoPuedeSalirNiSerExpulsado() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());

        // WHEN, THEN
        // Salir y expulsar usan el mismo método: lanza la excepción
        assertThatThrownBy(() -> equipoService.eliminarUsuarioDeEquipo(equipo.getId(), creador.getId()))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("responsable");

        // Sigue siendo miembro y responsable
        assertThat(equipoService.esMiembro(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isTrue();
    }

    @Test
    public void equipoSinResponsableFuncionaSinErrores() {
        // GIVEN
        // Un equipo antiguo, sin responsable
        UsuarioData usuario = registrarUsuario("user@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", "Antigua");
        assertThat(equipo.getResponsableId()).isNull();

        // WHEN
        // Se modifica y se añade y quita un miembro
        equipoService.modificarEquipo(equipo.getId(), "Proyecto 2", "Nueva");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), usuario.getId());

        // THEN
        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd.getNombre()).isEqualTo("Proyecto 2");
        assertThat(equipoBd.getResponsableId()).isNull();
        assertThat(equipoService.usuariosEquipo(equipo.getId())).isEmpty();
    }

    // 031 Traspasar la responsabilidad del equipo

    @Test
    public void traspasarResponsabilidadCambiaElResponsable() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        UsuarioData miembro = registrarUsuario("miembro@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        // WHEN
        equipoService.traspasarResponsabilidad(equipo.getId(), miembro.getId());

        // THEN
        // El nuevo es el responsable, el antiguo ya no, y los dos siguen siendo miembros
        assertThat(equipoService.esResponsable(equipo.getId(), miembro.getId())).isTrue();
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isFalse();
        assertThat(equipoService.esMiembro(equipo.getId(), miembro.getId())).isTrue();
        assertThat(equipoService.esMiembro(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.numUsuariosEquipo(equipo.getId())).isEqualTo(2);
    }

    @Test
    public void antiguoResponsablePuedeSalirTrasTraspasar() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        UsuarioData miembro = registrarUsuario("miembro@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.traspasarResponsabilidad(equipo.getId(), miembro.getId());

        // WHEN
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), creador.getId());

        // THEN
        // El antiguo ha salido; el nuevo responsable no puede salir
        assertThat(equipoService.esMiembro(equipo.getId(), creador.getId())).isFalse();
        assertThatThrownBy(() -> equipoService.eliminarUsuarioDeEquipo(equipo.getId(), miembro.getId()))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("responsable");
        assertThat(equipoService.esMiembro(equipo.getId(), miembro.getId())).isTrue();
    }

    @Test
    public void traspasarANoMiembroLanzaExcepcion() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        UsuarioData otro = registrarUsuario("otro@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());

        // WHEN, THEN
        assertThatThrownBy(() -> equipoService.traspasarResponsabilidad(equipo.getId(), otro.getId()))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("miembro");

        // El responsable no cambia
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.esMiembro(equipo.getId(), otro.getId())).isFalse();
    }

    @Test
    public void traspasarAlMismoResponsableLanzaExcepcion() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());

        // WHEN, THEN
        assertThatThrownBy(() -> equipoService.traspasarResponsabilidad(equipo.getId(), creador.getId()))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("ya es el responsable");
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isTrue();
    }

    @Test
    public void traspasarConEquipoOUsuarioInexistenteLanzaExcepcion() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());

        // WHEN, THEN
        assertThatThrownBy(() -> equipoService.traspasarResponsabilidad(equipo.getId() + 1000, creador.getId()))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.traspasarResponsabilidad(equipo.getId(), creador.getId() + 1000))
                .isInstanceOf(EquipoServiceException.class);
        assertThat(equipoService.esResponsable(equipo.getId(), creador.getId())).isTrue();
    }

    @Test
    public void asignarResponsableAEquipoSinResponsable() {
        // GIVEN
        // Un equipo antiguo, sin responsable, con un miembro
        UsuarioData usuario = registrarUsuario("user@ua", "Ana");
        EquipoData equipo = equipoService.crearEquipo("Proyecto antiguo");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());

        // WHEN
        equipoService.traspasarResponsabilidad(equipo.getId(), usuario.getId());

        // THEN
        assertThat(equipoService.esResponsable(equipo.getId(), usuario.getId())).isTrue();
        assertThat(equipoService.responsableEquipo(equipo.getId()).getId()).isEqualTo(usuario.getId());
    }

    @Test
    public void recuperarEquipoDevuelveElNuevoResponsable() {
        // GIVEN
        UsuarioData creador = registrarUsuario("creador@ua", "Ana");
        UsuarioData miembro = registrarUsuario("miembro@ua", "Luis");
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", null, creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        // WHEN
        EquipoData devuelto = equipoService.traspasarResponsabilidad(equipo.getId(), miembro.getId());

        // THEN
        assertThat(devuelto.getResponsableId()).isEqualTo(miembro.getId());
        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd.getResponsableId()).isEqualTo(miembro.getId());
        assertThat(equipoBd.getResponsableNombre()).isEqualTo("Luis");
    }
}

package madstodolist.repository;

import madstodolist.dto.EquipoData;
import madstodolist.model.Equipo;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EquipoTest {

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Test
    public void crearEquipo() {
        Equipo equipo = new Equipo("Proyecto P1");
        assertThat(equipo.getNombre()).isEqualTo("Proyecto P1");
    }

    @Test
    @Transactional
    public void grabarYBuscarEquipo() {
        // GIVEN
        // Probamos el constructor vacío, necesario para que funcione JPA/Hibernate
        Equipo equipo = new Equipo();

        // Creamos ya el equipo nuevo
        equipo = new Equipo("Proyecto P1");

        // WHEN
        // Salvamos el equipo en la base de datos
        equipoRepository.save(equipo);

        // THEN
        // Su identificador se ha actualizado y lo podemos
        // usar para recuperarlo de la base de datos
        Long equipoId = equipo.getId();
        assertThat(equipoId).isNotNull();
        Equipo equipoDB = equipoRepository.findById(equipoId).orElse(null);
        assertThat(equipoDB).isNotNull();
        assertThat(equipoDB.getNombre()).isEqualTo("Proyecto P1");
    }

    @Test
    public void comprobarIgualdadEquipos() {
        // GIVEN
        // Creamos tres equipos sin id, sólo con el nombre
        Equipo equipo1 = new Equipo("Proyecto P1");
        Equipo equipo2 = new Equipo("Proyecto P2");
        Equipo equipo3 = new Equipo("Proyecto P2");

        // THEN
        // Comprobamos igualdad basada en el atributo nombre y que el
        // hashCode es el mismo para dos equipos con igual nombre
        assertThat(equipo1).isNotEqualTo(equipo2);
        assertThat(equipo2).isEqualTo(equipo3);
        assertThat(equipo2.hashCode()).isEqualTo(equipo3.hashCode());

        // WHEN
        // Añadimos identificadores y comprobamos igualdad por identificadores
        equipo1.setId(1L);
        equipo2.setId(1L);
        equipo3.setId(2L);

        // THEN
        // Comprobamos igualdad basada en el atributo nombre
        assertThat(equipo1).isEqualTo(equipo2);
        assertThat(equipo2).isNotEqualTo(equipo3);
    }

    @Test
    @Transactional
    public void comprobarRelacionBaseDatos() {
        // GIVEN
        // Un equipo y un usuario en la BD
        Equipo equipo = new Equipo("Proyecto 1");
        equipoRepository.save(equipo);

        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        // WHEN
        // Añadimos el usuario al equipo
        equipo.addUsuario(usuario);

        // THEN
        // La relación entre usuario y equipo queda actualizada en BD
        Equipo equipoBD = equipoRepository.findById(equipo.getId()).orElse(null);
        Usuario usuarioBD = usuarioRepository.findById(usuario.getId()).orElse(null);

        assertThat(equipo.getUsuarios()).hasSize(1);
        assertThat(equipo.getUsuarios()).contains(usuario);
        assertThat(usuario.getEquipos()).hasSize(1);
        assertThat(usuario.getEquipos()).contains(equipo);
    }

    @Test
    @Transactional
    public void comprobarFindAll() {
        // GIVEN
        // Dos equipos en la base de datos
        equipoRepository.save(new Equipo("Proyecto 2"));
        equipoRepository.save(new Equipo("Proyecto 3"));

        // WHEN
        List<Equipo> equipos = equipoRepository.findAll();

        // THEN
        assertThat(equipos).hasSize(2);
    }

    @Test
    @Transactional
    public void grabarEquipoConResponsable() {
        // GIVEN
        // Un usuario en la BD y un equipo del que es responsable
        Usuario usuario = new Usuario("responsable@ua");
        usuarioRepository.save(usuario);
        Equipo equipo = new Equipo("Proyecto con responsable");
        equipo.setResponsable(usuario);

        // WHEN
        equipoRepository.save(equipo);

        // THEN
        // Al recuperarlo, el responsable se mantiene
        Equipo equipoBD = equipoRepository.findById(equipo.getId()).orElse(null);
        assertThat(equipoBD).isNotNull();
        assertThat(equipoBD.getResponsable()).isNotNull();
        assertThat(equipoBD.getResponsable().getId()).isEqualTo(usuario.getId());
    }

    @Test
    @Transactional
    public void grabarEquipoSinResponsable() {
        // GIVEN
        // Un equipo antiguo, sin responsable
        Equipo equipo = new Equipo("Proyecto sin responsable");

        // WHEN
        equipoRepository.save(equipo);

        // THEN
        // Se guarda y se recupera con el responsable a null
        Equipo equipoBD = equipoRepository.findById(equipo.getId()).orElse(null);
        assertThat(equipoBD).isNotNull();
        assertThat(equipoBD.getResponsable()).isNull();
    }

    @Test
    @Transactional
    public void mapearResponsableAEquipoData() {
        // GIVEN
        // Un equipo con responsable y otro sin responsable
        Usuario usuario = new Usuario("responsable@ua");
        usuario.setNombre("Ana");
        usuarioRepository.save(usuario);
        Equipo conResponsable = new Equipo("Proyecto A");
        conResponsable.setResponsable(usuario);
        equipoRepository.save(conResponsable);
        Equipo sinResponsable = new Equipo("Proyecto B");
        equipoRepository.save(sinResponsable);

        // WHEN
        EquipoData dataCon = modelMapper.map(conResponsable, EquipoData.class);
        EquipoData dataSin = modelMapper.map(sinResponsable, EquipoData.class);

        // THEN
        // ModelMapper rellena el id y el nombre del responsable a partir de 'responsable'
        assertThat(dataCon.getId()).isEqualTo(conResponsable.getId());
        assertThat(dataCon.getResponsableId()).isEqualTo(usuario.getId());
        assertThat(dataCon.getResponsableNombre()).isEqualTo("Ana");
        assertThat(dataSin.getResponsableId()).isNull();
        assertThat(dataSin.getResponsableNombre()).isNull();
    }
}

package madstodolist.service;

import madstodolist.dto.FotoData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.Calendar;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests del servicio para editar el perfil y la foto de un usuario (historia 024)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class PerfilServiceTest {

    @Autowired
    UsuarioService usuarioService;

    // Primeros bytes de cada formato, seguidos de unos bytes cualquiera
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
    private static final byte[] GIF = {'G', 'I', 'F', '8', '9', 'a', 1, 2, 3};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 1, 2, 3, 4, 'W', 'E', 'B', 'P', 5, 6};

    private UsuarioData addUsuarioBD(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    private Date fecha(int anyo, int mes, int dia) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(anyo, mes - 1, dia);
        return c.getTime();
    }

    @Test
    public void actualizarNombreYFechaDeNacimiento() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");

        // WHEN
        UsuarioData actualizado = usuarioService.actualizarPerfil(ana.getId(), "  Ana María  ", fecha(2000, 5, 17));

        // THEN
        // se quitan los espacios sobrantes y se guarda en la BD
        assertThat(actualizado.getNombre()).isEqualTo("Ana María");
        UsuarioData deBD = usuarioService.findById(ana.getId());
        assertThat(deBD.getNombre()).isEqualTo("Ana María");
        assertThat(deBD.getFechaNacimiento()).isEqualTo(fecha(2000, 5, 17));
        // el correo no cambia
        assertThat(deBD.getEmail()).isEqualTo("ana@ua");
    }

    @Test
    public void laFechaDeNacimientoSePuedeQuitar() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        usuarioService.actualizarPerfil(ana.getId(), "Ana", fecha(2000, 5, 17));

        // WHEN
        usuarioService.actualizarPerfil(ana.getId(), "Ana", null);

        // THEN
        assertThat(usuarioService.findById(ana.getId()).getFechaNacimiento()).isNull();
    }

    @Test
    public void actualizarPerfilConDatosNoValidosLanzaExcepcion() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        Date manyana = new Date(System.currentTimeMillis() + 24L * 3600 * 1000);
        String largo = new String(new char[101]).replace('\0', 'a');

        // WHEN, THEN
        assertThatThrownBy(() -> usuarioService.actualizarPerfil(ana.getId(), "   ", null))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.actualizarPerfil(ana.getId(), null, null))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.actualizarPerfil(ana.getId(), largo, null))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.actualizarPerfil(ana.getId(), "Ana", manyana))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.actualizarPerfil(999L, "Ana", null))
                .isInstanceOf(UsuarioServiceException.class);
        // nada de lo anterior cambia el nombre
        assertThat(usuarioService.findById(ana.getId()).getNombre()).isEqualTo("Ana");
    }

    @Test
    public void unUsuarioNuevoNoTieneFoto() {
        // GIVEN, WHEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");

        // THEN
        assertThat(ana.isTieneFoto()).isFalse();
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
        assertThat(usuarioService.obtenerFoto(ana.getId())).isNull();
        assertThat(usuarioService.tieneFoto(null)).isFalse();
    }

    @Test
    public void guardarYRecuperarLaFoto() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");

        // WHEN
        usuarioService.guardarFoto(ana.getId(), PNG);

        // THEN
        FotoData foto = usuarioService.obtenerFoto(ana.getId());
        assertThat(foto.getDatos()).isEqualTo(PNG);
        assertThat(foto.getTipo()).isEqualTo("image/png");
        assertThat(usuarioService.tieneFoto(ana.getId())).isTrue();
        assertThat(usuarioService.findById(ana.getId()).isTieneFoto()).isTrue();
    }

    @Test
    public void elTipoSeDeduceDeLosBytesDeLaImagen() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");

        // WHEN, THEN
        usuarioService.guardarFoto(ana.getId(), JPG);
        assertThat(usuarioService.obtenerFoto(ana.getId()).getTipo()).isEqualTo("image/jpeg");
        usuarioService.guardarFoto(ana.getId(), GIF);
        assertThat(usuarioService.obtenerFoto(ana.getId()).getTipo()).isEqualTo("image/gif");
        usuarioService.guardarFoto(ana.getId(), WEBP);
        assertThat(usuarioService.obtenerFoto(ana.getId()).getTipo()).isEqualTo("image/webp");
    }

    @Test
    public void unaFotoNuevaSustituyeALaAnterior() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN
        usuarioService.guardarFoto(ana.getId(), JPG);

        // THEN
        assertThat(usuarioService.obtenerFoto(ana.getId()).getDatos()).isEqualTo(JPG);
    }

    @Test
    public void noSeAceptanFotosQueNoSonImagenesOSonDemasiadoGrandes() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        byte[] texto = "esto no es una imagen".getBytes();
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".getBytes();
        byte[] grande = new byte[UsuarioService.MAX_BYTES_FOTO + 1];
        System.arraycopy(PNG, 0, grande, 0, PNG.length);

        // WHEN, THEN
        assertThatThrownBy(() -> usuarioService.guardarFoto(ana.getId(), texto))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.guardarFoto(ana.getId(), svg))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.guardarFoto(ana.getId(), new byte[0]))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.guardarFoto(ana.getId(), null))
                .isInstanceOf(UsuarioServiceException.class);
        assertThatThrownBy(() -> usuarioService.guardarFoto(ana.getId(), grande))
                .isInstanceOf(UsuarioServiceException.class);
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
    }

    @Test
    public void unaFotoDeExactamenteUnMegaSeAcepta() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        byte[] justa = new byte[UsuarioService.MAX_BYTES_FOTO];
        System.arraycopy(PNG, 0, justa, 0, PNG.length);

        // WHEN
        usuarioService.guardarFoto(ana.getId(), justa);

        // THEN
        assertThat(usuarioService.obtenerFoto(ana.getId()).getDatos()).hasSize(UsuarioService.MAX_BYTES_FOTO);
    }

    @Test
    public void eliminarLaFoto() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN
        usuarioService.eliminarFoto(ana.getId());

        // THEN
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
        assertThat(usuarioService.obtenerFoto(ana.getId())).isNull();
        // quitar una foto que no existe no da error
        usuarioService.eliminarFoto(ana.getId());
    }

    @Test
    public void actualizarPerfilConFotoGuardaTodoDeUnaVez() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");

        // WHEN
        UsuarioData actualizado = usuarioService.actualizarPerfil(ana.getId(), "Ana María", fecha(2000, 5, 17), PNG, false);

        // THEN
        assertThat(actualizado.getNombre()).isEqualTo("Ana María");
        assertThat(actualizado.isTieneFoto()).isTrue();
        assertThat(usuarioService.obtenerFoto(ana.getId()).getDatos()).isEqualTo(PNG);
    }

    @Test
    public void actualizarPerfilSinFotoConservaLaQueHabia() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN
        // sin foto nueva (ni null ni vacía) y sin pedir quitarla
        usuarioService.actualizarPerfil(ana.getId(), "Ana María", null, null, false);
        usuarioService.actualizarPerfil(ana.getId(), "Ana María", null, new byte[0], false);

        // THEN
        assertThat(usuarioService.tieneFoto(ana.getId())).isTrue();
    }

    @Test
    public void actualizarPerfilPuedeQuitarLaFoto() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN
        UsuarioData actualizado = usuarioService.actualizarPerfil(ana.getId(), "Ana", null, null, true);

        // THEN
        assertThat(actualizado.isTieneFoto()).isFalse();
        assertThat(usuarioService.tieneFoto(ana.getId())).isFalse();
    }

    @Test
    public void siLaFotoNoEsValidaNoSeGuardaNiElNombre() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");

        // WHEN, THEN
        // la foto falla y, como todo va junto, el nombre nuevo tampoco se guarda
        assertThatThrownBy(() -> usuarioService.actualizarPerfil(ana.getId(), "Otro nombre", null,
                "no soy una imagen".getBytes(), false))
                .isInstanceOf(UsuarioServiceException.class);
        assertThat(usuarioService.findById(ana.getId()).getNombre()).isEqualTo("Ana");
    }

    @Test
    public void editarElPerfilNoQuitaLaFoto() {
        // GIVEN
        UsuarioData ana = addUsuarioBD("ana@ua", "Ana");
        usuarioService.guardarFoto(ana.getId(), PNG);

        // WHEN
        usuarioService.actualizarPerfil(ana.getId(), "Ana María", null);

        // THEN
        assertThat(usuarioService.tieneFoto(ana.getId())).isTrue();
    }
}
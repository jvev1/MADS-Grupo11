package madstodolist.service;

import madstodolist.dto.UsuarioData;
import madstodolist.dto.FotoData;
import madstodolist.model.Usuario;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    Logger logger = LoggerFactory.getLogger(UsuarioService.class);

    public enum LoginStatus {LOGIN_OK, USER_NOT_FOUND, ERROR_PASSWORD, USER_BLOCKED}
    public static final int MAX_BYTES_FOTO = 1024 * 1024;   // 1 MB
    public static final int MAX_LONGITUD_NOMBRE = 100;

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ModelMapper modelMapper;

    @Transactional(readOnly = true)
    public LoginStatus login(String eMail, String password) {
        Optional<Usuario> usuario = usuarioRepository.findByEmail(eMail);
        if (!usuario.isPresent()) {
            return LoginStatus.USER_NOT_FOUND;
        } else if (!usuario.get().getPassword().equals(password)) {
            return LoginStatus.ERROR_PASSWORD;
        } else if (usuario.get().isBloqueado()) {
            return LoginStatus.USER_BLOCKED;
        } else {
            return LoginStatus.LOGIN_OK;
        }
    }

    // Se añade un usuario en la aplicación.
    // El email y password del usuario deben ser distinto de null
    // El email no debe estar registrado en la base de datos
    // Sólo puede existir un usuario administrador
    @Transactional
    public UsuarioData registrar(UsuarioData usuario) {
        Optional<Usuario> usuarioBD = usuarioRepository.findByEmail(usuario.getEmail());
        if (usuarioBD.isPresent())
            throw new UsuarioServiceException("El usuario " + usuario.getEmail() + " ya está registrado");
        else if (usuario.getEmail() == null)
            throw new UsuarioServiceException("El usuario no tiene email");
        else if (usuario.getPassword() == null)
            throw new UsuarioServiceException("El usuario no tiene password");
        else if (usuario.isAdmin() && usuarioRepository.existsByAdminTrue())
            throw new UsuarioServiceException("Ya existe un usuario administrador");
        else {
            Usuario usuarioNuevo = modelMapper.map(usuario, Usuario.class);
            usuarioNuevo = usuarioRepository.save(usuarioNuevo);
            return modelMapper.map(usuarioNuevo, UsuarioData.class);
        }
    }

    // Bloquea o habilita el acceso de un usuario. El administrador no puede bloquearse.
    @Transactional
    public UsuarioData cambiarBloqueo(Long usuarioId, boolean bloqueado) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null)
            throw new UsuarioServiceException("Usuario " + usuarioId + " no existe");
        if (bloqueado && usuario.isAdmin())
            throw new UsuarioServiceException("No se puede bloquear al administrador");
        usuario.setBloqueado(bloqueado);
        return modelMapper.map(usuario, UsuarioData.class);
    }

    @Transactional(readOnly = true)
    public boolean existeAdministrador() {
        return usuarioRepository.existsByAdminTrue();
    }

    @Transactional(readOnly = true)
    public UsuarioData findByEmail(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null) return null;
        else {
            return modelMapper.map(usuario, UsuarioData.class);
        }
    }

    @Transactional(readOnly = true)
    public UsuarioData findById(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) return null;
        else {
            return modelMapper.map(usuario, UsuarioData.class);
        }
    }

    @Transactional(readOnly = true)
    public List<UsuarioData> allUsuarios() {
        List<UsuarioData> usuarios = new ArrayList<>();
        for (Usuario usuario : usuarioRepository.findAll()) {
            usuarios.add(modelMapper.map(usuario, UsuarioData.class));
        }
        return usuarios;
    }


    // 024: cambia el nombre y la fecha de nacimiento (opcional) de un usuario.
    // El correo no se puede cambiar: es lo que identifica al usuario
    @Transactional
    public UsuarioData actualizarPerfil(Long usuarioId, String nombre, Date fechaNacimiento) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null)
            throw new UsuarioServiceException("Usuario " + usuarioId + " no existe");
        String nombreLimpio = nombre == null ? "" : nombre.trim();
        if (nombreLimpio.isEmpty())
            throw new UsuarioServiceException("El nombre no puede estar vacío");
        if (nombreLimpio.length() > MAX_LONGITUD_NOMBRE)
            throw new UsuarioServiceException("El nombre no puede tener más de " + MAX_LONGITUD_NOMBRE + " caracteres");
        if (fechaNacimiento != null && fechaNacimiento.after(new Date()))
            throw new UsuarioServiceException("La fecha de nacimiento no puede ser futura");
        usuario.setNombre(nombreLimpio);
        usuario.setFechaNacimiento(fechaNacimiento);
        return modelMapper.map(usuario, UsuarioData.class);
    }

    // 024: lo que hace el formulario "Editar perfil", todo de una vez: si algo falla (por ejemplo la foto
    // no es válida), no se guarda nada. Una foto vacía (null o sin bytes) deja la que hubiera, salvo
    // que quitarFoto sea true
    @Transactional
    public UsuarioData actualizarPerfil(Long usuarioId, String nombre, Date fechaNacimiento,
                                        byte[] foto, boolean quitarFoto) {
        actualizarPerfil(usuarioId, nombre, fechaNacimiento);
        if (foto != null && foto.length > 0)
            guardarFoto(usuarioId, foto);
        else if (quitarFoto)
            eliminarFoto(usuarioId);
        return modelMapper.map(usuarioRepository.findById(usuarioId).get(), UsuarioData.class);
    }

    // 024: guarda la foto de perfil. Solo se admiten PNG, JPG, GIF y WebP de hasta 1 MB.
    // El tipo se deduce de los primeros bytes de la imagen y no de lo que diga el navegador
    @Transactional
    public void guardarFoto(Long usuarioId, byte[] datos) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null)
            throw new UsuarioServiceException("Usuario " + usuarioId + " no existe");
        if (datos == null || datos.length == 0)
            throw new UsuarioServiceException("La foto está vacía");
        if (datos.length > MAX_BYTES_FOTO)
            throw new UsuarioServiceException("La foto no puede pesar más de 1 MB");
        String tipo = tipoDeImagen(datos);
        if (tipo == null)
            throw new UsuarioServiceException("La foto tiene que ser una imagen PNG, JPG, GIF o WebP");
        usuario.setFoto(datos);
        usuario.setFotoTipo(tipo);
    }

    // 024: quita la foto de perfil (si no tenía, no pasa nada)
    @Transactional
    public void eliminarFoto(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null)
            throw new UsuarioServiceException("Usuario " + usuarioId + " no existe");
        usuario.setFoto(null);
        usuario.setFotoTipo(null);
    }

    // 024: la foto de perfil, o null si el usuario no existe o no tiene
    @Transactional(readOnly = true)
    public FotoData obtenerFoto(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null || usuario.getFoto() == null) return null;
        return new FotoData(usuario.getFoto(), usuario.getFotoTipo());
    }

    // 024: si el usuario tiene foto, sin cargar sus bytes (lo usa el menú en todas las páginas)
    @Transactional(readOnly = true)
    public boolean tieneFoto(Long usuarioId) {
        return usuarioId != null && usuarioRepository.existsByIdAndFotoIsNotNull(usuarioId);
    }

    // Tipo de imagen según los primeros bytes (la "firma" de cada formato), o null si no es una imagen admitida
    private String tipoDeImagen(byte[] d) {
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A)
            return "image/png";
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF)
            return "image/jpeg";
        if (d.length >= 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F' && d[3] == '8'
                && (d[4] == '7' || d[4] == '9') && d[5] == 'a')
            return "image/gif";
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P')
            return "image/webp";
        return null;
    }
}

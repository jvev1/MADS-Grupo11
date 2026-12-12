package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoAutorizadoException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.FotoData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.UsuarioService;
import madstodolist.service.UsuarioServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

@Controller
public class UsuarioController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    private void comprobarUsuarioAdministrador() {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (idUsuarioLogeado == null)
            throw new UsuarioNoAutorizadoException();

        UsuarioData usuario = usuarioService.findById(idUsuarioLogeado);
        if (usuario == null || !usuario.isAdmin())
            throw new UsuarioNoAutorizadoException();
    }

    @GetMapping("/registrados")
    public String listadoUsuarios(Model model) {
        comprobarUsuarioAdministrador();
        model.addAttribute("usuarios", usuarioService.allUsuarios());
        return "listaUsuarios";
    }

    @PostMapping("/registrados/{id}/bloqueo")
    public String cambiarBloqueo(@PathVariable(value="id") Long idUsuario, RedirectAttributes flash) {
        comprobarUsuarioAdministrador();
        UsuarioData usuario = usuarioService.findById(idUsuario);
        if (usuario == null) {
            flash.addFlashAttribute("error", "El usuario no existe");
        } else if (usuario.isAdmin()) {
            flash.addFlashAttribute("error", "No se puede bloquear al administrador");
        } else {
            usuarioService.cambiarBloqueo(idUsuario, !usuario.isBloqueado());
        }
        return "redirect:/registrados";
    }

    @GetMapping("/registrados/{id}")
    public String descripcionUsuario(@PathVariable(value="id") Long idUsuario, Model model) {
        comprobarUsuarioAdministrador();
        model.addAttribute("usuario", usuarioService.findById(idUsuario));
        return "descripcionUsuario";
    }

    // Página "Cuenta": datos del usuario logeado (issue #6)
    @GetMapping("/cuenta")
    public String cuenta(Model model, RedirectAttributes flash) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        // Si no hay sesión (o el usuario ya no existe), no hay cuenta que mostrar
        UsuarioData usuario = (idUsuarioLogeado == null) ? null : usuarioService.findById(idUsuarioLogeado);

        if (usuario == null) {
            // En vez de un error 401, mandamos al login con un aviso.
            // El atributo flash sobrevive a la redirección y formLogin.html ya lo muestra.
            flash.addFlashAttribute("error", "Debes iniciar sesión para ver tu cuenta");
            return "redirect:/login";
        }

        model.addAttribute("usuario", usuario); // la plantilla no muestra la contraseña
        return "cuenta";
    }


    // 024: formulario para editar el perfil (nombre, fecha de nacimiento y foto)
    @GetMapping("/cuenta/editar")
    public String formEditarPerfil(Model model, RedirectAttributes flash) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        UsuarioData usuario = (idUsuarioLogeado == null) ? null : usuarioService.findById(idUsuarioLogeado);
        if (usuario == null) {
            flash.addFlashAttribute("error", "Debes iniciar sesión para editar tu perfil");
            return "redirect:/login";
        }
        rellenarFormulario(model, usuario, usuario.getNombre(), usuario.getFechaNacimiento());
        return "formEditarPerfil";
    }

    // Guarda el perfil. El correo no se puede cambiar. Si algo no es válido se vuelve a mostrar
    // el formulario con el error y lo que el usuario había escrito
    @PostMapping("/cuenta/editar")
    public String guardarPerfil(@RequestParam(value = "nombre", required = false) String nombre,
                                @RequestParam(value = "fechaNacimiento", required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date fechaNacimiento,
                                @RequestParam(value = "foto", required = false) MultipartFile foto,
                                @RequestParam(value = "quitarFoto", defaultValue = "false") boolean quitarFoto,
                                Model model, RedirectAttributes flash) throws IOException {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        UsuarioData usuario = (idUsuarioLogeado == null) ? null : usuarioService.findById(idUsuarioLogeado);
        if (usuario == null) {
            flash.addFlashAttribute("error", "Debes iniciar sesión para editar tu perfil");
            return "redirect:/login";
        }
        try {
            byte[] bytesFoto = (foto == null) ? null : foto.getBytes();
            UsuarioData actualizado = usuarioService.actualizarPerfil(idUsuarioLogeado, nombre, fechaNacimiento,
                    bytesFoto, quitarFoto);
            // El menú muestra el nombre que hay en la sesión: lo actualizamos
            managerUserSession.logearUsuario(actualizado.getId(), actualizado.getNombre());
        } catch (UsuarioServiceException e) {
            model.addAttribute("error", e.getMessage());
            rellenarFormulario(model, usuario, nombre, fechaNacimiento);
            return "formEditarPerfil";
        }
        flash.addFlashAttribute("mensaje", "Perfil actualizado");
        return "redirect:/cuenta";
    }

    private void rellenarFormulario(Model model, UsuarioData usuario, String nombre, Date fechaNacimiento) {
        model.addAttribute("usuario", usuario);
        model.addAttribute("nombre", nombre);
        // el campo de fecha del navegador (type="date") usa el formato aaaa-mm-dd
        model.addAttribute("fechaNacimiento",
                fechaNacimiento == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(fechaNacimiento));
    }

    // 024: foto de perfil de un usuario. La puede ver cualquier usuario logeado.
    // El navegador la guarda en caché y pregunta si ha cambiado (ETag), así no se descarga en cada página
    @GetMapping("/usuarios/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable(value = "id") Long idUsuario, WebRequest request) {
        if (managerUserSession.usuarioLogeado() == null)
            throw new UsuarioNoLogeadoException();
        FotoData foto = usuarioService.obtenerFoto(idUsuario);
        if (foto == null)
            return ResponseEntity.notFound().build();
        String etag = "\"" + DigestUtils.md5DigestAsHex(foto.getDatos()) + "\"";
        if (request.checkNotModified(etag))
            return null;
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .eTag(etag)
                .cacheControl(CacheControl.noCache())
                .header("X-Content-Type-Options", "nosniff")
                .body(foto.getDatos());
    }
}

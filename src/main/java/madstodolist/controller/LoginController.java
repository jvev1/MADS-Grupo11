package madstodolist.controller;

import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.Map;
import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.LoginData;
import madstodolist.dto.RegistroData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.CaptchaService;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import javax.servlet.http.HttpSession;
import javax.validation.Valid;

@Controller
public class LoginController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    @Autowired
    CaptchaService captchaService;

    @GetMapping("/")
    public String home(Model model) {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginForm(Model model, HttpSession session) {
        model.addAttribute("loginData", new LoginData());
        model.addAttribute("captchaPregunta", captchaService.generar(session));
        return "formLogin";
    }

    @PostMapping("/login")
    public String loginSubmit(@ModelAttribute LoginData loginData, Model model, HttpSession session) {

        // Lo primero es el captcha: si falla, ni se mira el usuario ni la contraseña
        if (!captchaService.comprobar(session, loginData.getCaptcha())) {
            return loginConError(model, session, "La respuesta del captcha no es correcta");
        }

        // Llamada al servicio para comprobar si el login es correcto
        UsuarioService.LoginStatus loginStatus = usuarioService.login(loginData.geteMail(), loginData.getPassword());

        if (loginStatus == UsuarioService.LoginStatus.LOGIN_OK) {
            UsuarioData usuario = usuarioService.findByEmail(loginData.geteMail());

            managerUserSession.logearUsuario(usuario.getId(), usuario.getNombre());

            if (usuario.isAdmin()) {
                return "redirect:/registrados";
            }
            return "redirect:/usuarios/" + usuario.getId() + "/tareas";
        } else if (loginStatus == UsuarioService.LoginStatus.USER_NOT_FOUND) {
            return loginConError(model, session, "No existe usuario");
        } else if (loginStatus == UsuarioService.LoginStatus.ERROR_PASSWORD) {
            return loginConError(model, session, "Contraseña incorrecta");
        } else if (loginStatus == UsuarioService.LoginStatus.USER_BLOCKED) {
            return loginConError(model, session, "Tu acceso ha sido bloqueado por el administrador");
        }
        return loginConError(model, session, null);
    }

    // Vuelve al formulario con un mensaje de error y un captcha nuevo,
    // porque la pregunta anterior ya se ha gastado
    private String loginConError(Model model, HttpSession session, String error) {
        if (error != null) {
            model.addAttribute("error", error);
        }
        model.addAttribute("captchaPregunta", captchaService.generar(session));
        return "formLogin";
    }

    // Devuelve una pregunta de captcha nueva (la usa el botón de refrescar del login).
    // La respuesta correcta queda guardada en la sesión, nunca viaja al navegador
    @GetMapping("/captcha")
    @ResponseBody
    public Map<String, String> nuevoCaptcha(HttpSession session) {
        return Collections.singletonMap("pregunta", captchaService.generar(session));
    }

    @GetMapping("/registro")
    public String registroForm(Model model) {
        model.addAttribute("registroData", new RegistroData());
        model.addAttribute("existeAdmin", usuarioService.existeAdministrador());
        return "formRegistro";
    }

    @PostMapping("/registro")
    public String registroSubmit(@Valid RegistroData registroData, BindingResult result, Model model) {

        boolean existeAdmin = usuarioService.existeAdministrador();
        model.addAttribute("existeAdmin", existeAdmin);

        if (result.hasErrors()) {
            return "formRegistro";
        }

        if (usuarioService.findByEmail(registroData.getEmail()) != null) {
            model.addAttribute("registroData", registroData);
            model.addAttribute("error", "El usuario " + registroData.getEmail() + " ya existe");
            return "formRegistro";
        }

        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(registroData.getEmail());
        usuario.setPassword(registroData.getPassword());
        usuario.setFechaNacimiento(registroData.getFechaNacimiento());
        usuario.setNombre(registroData.getNombre());
        usuario.setAdmin(registroData.isAdmin() && !existeAdmin);

        usuarioService.registrar(usuario);
        return "redirect:/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        managerUserSession.logout();
        return "redirect:/login";
    }
}
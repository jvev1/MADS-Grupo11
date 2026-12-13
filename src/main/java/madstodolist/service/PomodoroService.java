package madstodolist.service;

import madstodolist.dto.PomodoroData;
import madstodolist.model.ConfiguracionPomodoro;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 029 Pomodoro en las tareas: configuración de cada usuario y pomodoros terminados por tarea
@Service
public class PomodoroService {

    // Rangos permitidos (en minutos, salvo los ciclos)
    public static final int TRABAJO_MIN = 1, TRABAJO_MAX = 90;
    public static final int DESCANSO_MIN = 1, DESCANSO_MAX = 30;
    public static final int DESCANSO_LARGO_MIN = 1, DESCANSO_LARGO_MAX = 60;
    public static final int CICLOS_MIN = 2, CICLOS_MAX = 8;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TareaRepository tareaRepository;

    @Transactional(readOnly = true)
    public PomodoroData configuracion(Long idUsuario) {
        return PomodoroData.desde(buscarUsuario(idUsuario).getConfiguracionPomodoro());
    }

    // Guarda la configuración solo si todos los valores están dentro de su rango
    @Transactional
    public PomodoroData guardarConfiguracion(Long idUsuario, PomodoroData datos) {
        Usuario usuario = buscarUsuario(idUsuario);
        comprobarRango("La concentración", datos.getTrabajo(), TRABAJO_MIN, TRABAJO_MAX, "minutos");
        comprobarRango("El descanso", datos.getDescanso(), DESCANSO_MIN, DESCANSO_MAX, "minutos");
        comprobarRango("El descanso largo", datos.getDescansoLargo(), DESCANSO_LARGO_MIN, DESCANSO_LARGO_MAX, "minutos");
        comprobarRango("El número de pomodoros antes del descanso largo", datos.getCiclos(), CICLOS_MIN, CICLOS_MAX, "");
        usuario.setConfiguracionPomodoro(new ConfiguracionPomodoro(
                datos.getTrabajo(), datos.getDescanso(), datos.getDescansoLargo(), datos.getCiclos()));
        usuarioRepository.save(usuario);
        return PomodoroData.desde(usuario.getConfiguracionPomodoro());
    }

    // Suma un pomodoro terminado a la tarea y devuelve cuántos lleva
    @Transactional
    public int registrarPomodoro(Long idTarea) {
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null)
            throw new PomodoroServiceException("No existe la tarea " + idTarea);
        tarea.sumarPomodoro();
        tareaRepository.save(tarea);
        return tarea.getPomodoros();
    }

    private Usuario buscarUsuario(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null)
            throw new PomodoroServiceException("No existe el usuario " + idUsuario);
        return usuario;
    }

    private void comprobarRango(String campo, Integer valor, int min, int max, String unidad) {
        if (valor == null || valor < min || valor > max) {
            String sufijo = unidad.isEmpty() ? "" : " " + unidad;
            throw new PomodoroServiceException(campo + " tiene que estar entre " + min + " y " + max + sufijo);
        }
    }
}

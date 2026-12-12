package madstodolist.service;

// 029: error de negocio del pomodoro (por ejemplo, una duración fuera de rango)
public class PomodoroServiceException extends RuntimeException {

    public PomodoroServiceException(String message) {
        super(message);
    }
}

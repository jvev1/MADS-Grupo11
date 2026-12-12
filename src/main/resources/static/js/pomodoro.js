// 029 Pomodoro en las tareas: temporizador que NO vuelve a 0 al cambiar de pestaña, recargar o navegar.
//
// La idea clave: no se guarda "cuántos segundos quedan" (eso se pierde al recargar y se retrasa cuando
// el navegador congela los temporizadores de las pestañas en segundo plano). Se guarda en localStorage
// el INSTANTE en que termina la fase (fin, en milisegundos) y lo que queda se calcula siempre como
// fin - Date.now(). Así da igual cuánto tiempo haya estado la pestaña oculta o cerrada.
//
// Estado guardado (una clave por usuario, para que dos cuentas en el mismo navegador no se mezclen):
//   { id, tareaId, titulo, fase: 'trabajo' | 'descanso' | 'descansoLargo', ciclo,
//     config: {trabajo, descanso, descansoLargo, ciclos}, duracion, fin, pausado, restante }
(function () {
    'use strict';

    const panel = document.getElementById('pomodoro-panel');   // solo existe en Mis tareas
    const usuarioId = panel ? panel.dataset.usuarioId
        : (document.getElementById('pomodoro-mini') || {}).dataset?.usuarioId;
    if (!usuarioId) return;

    const CLAVE = 'pomodoro:' + usuarioId;
    const NOMBRES = { trabajo: 'Concentración', descanso: 'Descanso', descansoLargo: 'Descanso largo' };
    const CIRCUNFERENCIA = 326.73;                  // 2 · π · 52 (radio del anillo en el SVG)
    const tituloOriginal = document.title;
    const $ = (id) => document.getElementById(id);

    // ---------- Estado en localStorage ----------
    function leer() {
        try { return JSON.parse(localStorage.getItem(CLAVE)); } catch (e) { return null; }
    }
    function guardar(estado) {
        try {
            if (estado) localStorage.setItem(CLAVE, JSON.stringify(estado));
            else localStorage.removeItem(CLAVE);
        } catch (e) { /* modo privado sin almacenamiento: el temporizador sigue funcionando en esta página */ }
        pintar();
    }
    function restante(estado) {
        return estado.pausado ? estado.restante : Math.max(0, estado.fin - Date.now());
    }

    // Configuración actual del usuario (la del panel si estamos en Mis tareas; si no, la que se guardó al empezar)
    function configActual(estado) {
        if (!panel) return estado.config;
        return {
            trabajo: +panel.dataset.trabajo, descanso: +panel.dataset.descanso,
            descansoLargo: +panel.dataset.descansoLargo, ciclos: +panel.dataset.ciclos
        };
    }

    function nuevaFase(base, fase, ciclo, config) {
        const duracion = config[fase] * 60 * 1000;
        return Object.assign({}, base, {
            id: Date.now() + '-' + Math.random().toString(36).slice(2, 7),
            fase: fase, ciclo: ciclo, config: config, duracion: duracion,
            fin: Date.now() + duracion, pausado: false, restante: duracion
        });
    }

    // ---------- Acciones ----------
    function empezar(tareaId, titulo) {
        const actual = leer();
        if (actual && String(actual.tareaId) !== String(tareaId) &&
            !confirm('Ya tienes un pomodoro en marcha en "' + actual.titulo + '". ¿Empezar uno nuevo en "' + titulo + '"?'))
            return;
        pedirPermisoNotificaciones();
        prepararSonido();
        const config = configActual(null);
        guardar(nuevaFase({ tareaId: tareaId, titulo: titulo }, 'trabajo', 1, config));
    }

    function pausarOReanudar() {
        const e = leer();
        if (!e) return;
        if (e.pausado) { e.fin = Date.now() + e.restante; e.pausado = false; }
        else { e.restante = restante(e); e.pausado = true; }
        guardar(e);
    }

    function parar() {
        const e = leer();
        if (e && confirm('¿Parar el pomodoro de "' + e.titulo + '"?')) guardar(null);
    }

    // Pasa a la fase siguiente. Si la fase de concentración ha terminado de verdad (no saltada), se registra
    function siguienteFase(e, terminada) {
        const config = configActual(e);
        let siguiente;
        if (e.fase === 'trabajo') {
            if (terminada) registrarPomodoro(e.tareaId);
            siguiente = e.ciclo >= config.ciclos
                ? nuevaFase(e, 'descansoLargo', e.ciclo, config)
                : nuevaFase(e, 'descanso', e.ciclo, config);
        } else {
            const ciclo = e.fase === 'descansoLargo' ? 1 : e.ciclo + 1;
            siguiente = nuevaFase(e, 'trabajo', ciclo, config);
        }
        guardar(siguiente);
        if (terminada) avisar(e, siguiente);
    }

    function saltar() {
        const e = leer();
        if (e) siguienteFase(e, false);
    }

    // Se llama en cada "tic": si la fase ha llegado a 0, avanza.
    // Con varias pestañas abiertas, la visible se encarga; las ocultas esperan un poco más
    // y vuelven a leer el estado, para no registrar el mismo pomodoro dos veces.
    function comprobarFin() {
        const e = leer();
        if (!e || e.pausado || Date.now() < e.fin) return;
        const margen = document.visibilityState === 'visible' ? 0 : 2000;
        if (Date.now() < e.fin + margen) return;
        const otraVez = leer();
        if (otraVez && otraVez.id === e.id) siguienteFase(e, true);
    }

    // ---------- Servidor ----------
    function registrarPomodoro(tareaId) {
        fetch('/tareas/' + tareaId + '/pomodoro', { method: 'POST' })
            .then((r) => (r.ok ? r.json() : null))
            .then((datos) => {
                if (!datos) return;
                document.querySelectorAll('.contador-pomodoros[data-tarea-id="' + tareaId + '"]').forEach((c) => {
                    c.classList.remove('d-none');
                    c.querySelector('.contador-pomodoros-num').textContent = datos.pomodoros;
                });
            })
            .catch(() => { /* sin conexión: el temporizador sigue; ese pomodoro no se suma */ });
    }

    // ---------- Avisos al terminar una fase ----------
    let audio = null;
    function prepararSonido() {
        try { audio = audio || new (window.AudioContext || window.webkitAudioContext)(); } catch (e) { audio = null; }
    }
    function pitar() {
        prepararSonido();
        if (!audio) return;
        [0, 0.25, 0.5].forEach((t) => {
            const osc = audio.createOscillator(), gan = audio.createGain();
            osc.frequency.value = 880;
            gan.gain.setValueAtTime(0.15, audio.currentTime + t);
            gan.gain.exponentialRampToValueAtTime(0.001, audio.currentTime + t + 0.2);
            osc.connect(gan).connect(audio.destination);
            osc.start(audio.currentTime + t);
            osc.stop(audio.currentTime + t + 0.2);
        });
    }
    function pedirPermisoNotificaciones() {
        if ('Notification' in window && Notification.permission === 'default') Notification.requestPermission();
    }
    function avisar(terminada, siguiente) {
        pitar();
        const texto = terminada.fase === 'trabajo'
            ? '¡Pomodoro terminado! Ahora toca ' + NOMBRES[siguiente.fase].toLowerCase() + '.'
            : 'Se acabó el descanso. Vuelve a "' + siguiente.titulo + '".';
        if ('Notification' in window && Notification.permission === 'granted' && document.visibilityState !== 'visible') {
            try { new Notification('🍅 ' + NOMBRES[terminada.fase] + ' terminada', { body: texto }); } catch (e) { /* nada */ }
        }
    }

    // ---------- Pintar ----------
    function mmss(ms) {
        const s = Math.ceil(ms / 1000);
        return String(Math.floor(s / 60)).padStart(2, '0') + ':' + String(s % 60).padStart(2, '0');
    }

    function pintar() {
        const e = leer();
        const queda = e ? restante(e) : 0;

        // Título de la pestaña: la cuenta atrás se ve aunque estés en otra pestaña
        document.title = e ? (e.pausado ? '⏸ ' : '▶ ') + mmss(queda) + ' · ' + NOMBRES[e.fase] : tituloOriginal;

        // Botón de la tarea que está en marcha
        document.querySelectorAll('.btn-pomodoro').forEach((b) => {
            b.classList.toggle('activo', !!e && String(e.tareaId) === b.dataset.tareaId);
        });

        // Mini temporizador de la barra de navegación (commit 7)
        const mini = $('pomodoro-mini');
        if (mini) {
            mini.hidden = !e || !!panel;     // en Mis tareas ya se ve el panel grande
            if (e) {
                $('pomodoro-mini-tiempo').textContent = mmss(queda);
                mini.classList.toggle('fase-descanso', e.fase !== 'trabajo');
                mini.classList.toggle('pomodoro-pausado', e.pausado);
                mini.title = NOMBRES[e.fase] + ': ' + e.titulo;
            }
        }

        if (!panel) return;
        $('pomodoro-reposo').hidden = !!e;
        $('pomodoro-activo').hidden = !e;
        panel.classList.toggle('fase-descanso', !!e && e.fase !== 'trabajo');
        panel.classList.toggle('pomodoro-pausado', !!e && e.pausado);
        if (!e) return;
        $('pomodoro-tiempo').textContent = mmss(queda);
        $('pomodoro-fase').textContent = NOMBRES[e.fase];
        $('pomodoro-fase').className = 'badge ' + (e.fase === 'trabajo' ? 'badge-soft-accent' : 'badge-soft-success');
        $('pomodoro-tarea').textContent = e.titulo;
        $('pomodoro-ciclo').textContent = e.fase === 'descansoLargo'
            ? 'Descanso largo después de ' + e.config.ciclos + ' pomodoros'
            : 'Pomodoro ' + e.ciclo + ' de ' + e.config.ciclos;
        $('pomodoro-progreso').style.strokeDashoffset = CIRCUNFERENCIA * (1 - queda / e.duracion);
        const pausar = $('pomodoro-pausar');
        pausar.querySelector('i').className = 'bi ' + (e.pausado ? 'bi-play-fill' : 'bi-pause-fill');
        pausar.querySelector('span').textContent = e.pausado ? 'Reanudar' : 'Pausar';
    }

    function tic() {
        comprobarFin();
        pintar();
    }

    // ---------- Eventos ----------
    document.addEventListener('click', (ev) => {
        const boton = ev.target.closest('.btn-pomodoro');
        if (boton) empezar(boton.dataset.tareaId, boton.dataset.titulo);
    });
    if (panel) {
        $('pomodoro-pausar').addEventListener('click', pausarOReanudar);
        $('pomodoro-saltar').addEventListener('click', saltar);
        $('pomodoro-parar').addEventListener('click', parar);
    }
    // Otra pestaña ha cambiado el estado (empezar, pausar, parar...): se repinta al momento
    window.addEventListener('storage', (ev) => { if (ev.key === CLAVE) pintar(); });
    // Al volver a la pestaña se recalcula enseguida, sin esperar al siguiente tic
    document.addEventListener('visibilitychange', tic);

    tic();
    setInterval(tic, 250);
})();

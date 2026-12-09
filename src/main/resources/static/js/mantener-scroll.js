// Mantiene la posición de la página en "Mis tareas" después de pulsar un botón.
// Cada acción (hecha, estrella, filtros, borrar...) recarga la página y volvía arriba.
// Ahora: justo antes de salir guardamos dónde estaba el usuario y, al volver, lo recolocamos.
(function () {
    var CLAVE = 'scroll:' + location.pathname;   // una posición por página
    var CADUCIDAD_MS = 60000;                     // solo vale durante 1 minuto
    var interactuando = false;                    // ¿la salida la ha provocado un clic dentro de la página?

    // Que el navegador no intente recolocar por su cuenta (evita saltos dobles)
    if ('scrollRestoration' in history) {
        history.scrollRestoration = 'manual';
    }

    // 1) Al volver a la página: si hay una posición reciente guardada, vamos a ella sin animación
    try {
        var guardado = JSON.parse(sessionStorage.getItem(CLAVE));
        sessionStorage.removeItem(CLAVE);
        if (guardado && Date.now() - guardado.t < CADUCIDAD_MS) {
            window.scrollTo({ top: guardado.y, left: 0, behavior: 'instant' });
        }
    } catch (e) { /* sin sessionStorage: no pasa nada, la página funciona igual */ }

    // 2) Marcamos que el usuario está actuando dentro del contenido (no en el menú)
    var contenido = document.querySelector('main');
    if (contenido) {
        ['pointerdown', 'keydown', 'change', 'submit'].forEach(function (evento) {
            contenido.addEventListener(evento, function () { interactuando = true; }, true);
        });
    }

    // 3) Al salir de la página por una acción del contenido, guardamos la posición actual
    window.addEventListener('pagehide', function () {
        if (!interactuando) return;   // si se va por el menú, la próxima vez empieza arriba
        try {
            sessionStorage.setItem(CLAVE, JSON.stringify({ y: window.scrollY, t: Date.now() }));
        } catch (e) { /* ignoramos */ }
    });
})();

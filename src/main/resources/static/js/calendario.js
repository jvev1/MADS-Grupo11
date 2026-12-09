// Calendario de tareas (historia 022)
// Pide al servidor las tareas con fecha límite (JSON) y dibuja el mes con JavaScript, sin librerías.
// Los textos se insertan con textContent, nunca como HTML, porque los títulos los escriben los usuarios.
(function () {
    'use strict';

    const calendario = document.getElementById('calendario');
    if (!calendario) return;

    const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio',
        'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
    const DIAS = ['domingo', 'lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado'];
    const MAX_ETIQUETAS = 2;      // etiquetas que caben en una casilla antes de poner "+n más"

    const rejilla = document.getElementById('cal-rejilla');
    const hoy = new Date();
    let mesMostrado = new Date(hoy.getFullYear(), hoy.getMonth(), 1);
    let diaSeleccionado = clave(hoy);
    let eventosPorDia = {};       // 'yyyy-MM-dd' -> lista de tareas

    // Convierte una fecha en el texto yyyy-MM-dd (el mismo formato que envía el servidor).
    // No usamos toISOString() porque pasa a UTC y puede cambiar el día
    function clave(fecha) {
        const mes = String(fecha.getMonth() + 1).padStart(2, '0');
        const dia = String(fecha.getDate()).padStart(2, '0');
        return fecha.getFullYear() + '-' + mes + '-' + dia;
    }

    // Convierte 'yyyy-MM-dd' en una fecha local (new Date('yyyy-MM-dd') la interpretaría en UTC)
    function aFecha(texto) {
        const partes = texto.split('-');
        return new Date(Number(partes[0]), Number(partes[1]) - 1, Number(partes[2]));
    }

    // Pone en mayúscula solo la primera letra: "diciembre de 2026" -> "Diciembre de 2026"
    function mayuscula(texto) {
        return texto.charAt(0).toUpperCase() + texto.slice(1);
    }

    function elemento(etiqueta, clases, texto) {
        const el = document.createElement(etiqueta);
        if (clases) el.className = clases;
        if (texto !== undefined) el.textContent = texto;
        return el;
    }

    function mostrarError(mensaje) {
        const alerta = document.getElementById('cal-error');
        alerta.textContent = mensaje;
        alerta.classList.remove('d-none');
    }

    // ---------- Resumen de arriba ----------
    function actualizarResumen(eventos) {
        const limite = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() + 7);
        const claveHoy = clave(hoy);
        let vencidas = 0, paraHoy = 0, semana = 0;
        eventos.forEach(function (e) {
            if (e.plazo === 'VENCIDA') vencidas++;
            if (e.plazo === 'HOY') paraHoy++;
            const fecha = aFecha(e.fecha);
            if (e.plazo !== 'COMPLETADA' && e.fecha > claveHoy && fecha <= limite) semana++;
        });
        document.getElementById('cal-vencidas').textContent = vencidas;
        document.getElementById('cal-hoy').textContent = paraHoy;
        document.getElementById('cal-semana').textContent = semana;
    }

    // ---------- Mes ----------
    function dibujarMes() {
        const año = mesMostrado.getFullYear();
        const mes = mesMostrado.getMonth();
        document.getElementById('cal-titulo').textContent = mayuscula(MESES[mes]) + ' de ' + año;

        // La semana empieza en lunes: getDay() da 0 para el domingo
        const huecosInicio = (mesMostrado.getDay() + 6) % 7;
        const diasMes = new Date(año, mes + 1, 0).getDate();
        const casillas = Math.ceil((huecosInicio + diasMes) / 7) * 7;
        const claveHoy = clave(hoy);

        rejilla.textContent = '';
        for (let i = 0; i < casillas; i++) {
            const fecha = new Date(año, mes, 1 - huecosInicio + i);
            const k = clave(fecha);
            const tareas = eventosPorDia[k] || [];

            const casilla = elemento('button', 'cal-dia');
            casilla.type = 'button';
            if (fecha.getMonth() !== mes) casilla.classList.add('cal-fuera');
            if (k === claveHoy) casilla.classList.add('cal-hoy');
            if (k === diaSeleccionado) casilla.classList.add('cal-seleccionado');
            casilla.setAttribute('aria-label', fecha.getDate() + ' de ' + MESES[fecha.getMonth()]
                + (tareas.length ? ', ' + tareas.length + ' tarea(s)' : ''));
            casilla.appendChild(elemento('span', 'cal-numero', fecha.getDate()));

            tareas.slice(0, MAX_ETIQUETAS).forEach(function (t) {
                const etiqueta = elemento('span', 'cal-evento cal-evento-' + t.plazo, t.titulo);
                etiqueta.title = t.titulo;
                casilla.appendChild(etiqueta);
            });
            if (tareas.length > MAX_ETIQUETAS)
                casilla.appendChild(elemento('span', 'cal-mas', '+' + (tareas.length - MAX_ETIQUETAS) + ' más'));

            casilla.addEventListener('click', function () {
                diaSeleccionado = k;
                dibujarMes();
                dibujarDia();
            });
            rejilla.appendChild(casilla);
        }
    }

    // ---------- Detalle del día seleccionado ----------
    function dibujarDia() {
        const fecha = aFecha(diaSeleccionado);
        document.getElementById('cal-dia-titulo').textContent =
            mayuscula(DIAS[fecha.getDay()]) + ', ' + fecha.getDate() + ' de ' + MESES[fecha.getMonth()];

        const lista = document.getElementById('cal-dia-lista');
        lista.textContent = '';
        const tareas = eventosPorDia[diaSeleccionado] || [];
        if (tareas.length === 0) {
            lista.appendChild(elemento('li', 'cal-vacio', 'No hay tareas con fecha límite este día.'));
            return;
        }
        tareas.forEach(function (t) {
            const fila = elemento('li', 'list-group-item');
            const enlace = elemento('a', 'cal-tarea-titulo', t.titulo);
            enlace.href = t.url;
            fila.appendChild(enlace);

            const etiquetas = elemento('div', 'mt-1');
            etiquetas.appendChild(elemento('span', 'badge cal-evento-' + t.plazo, t.plazoNombre));
            etiquetas.appendChild(elemento('span', 'badge badge-soft-muted ml-1', 'Prioridad ' + t.prioridad.toLowerCase()));
            if (t.equipo) {
                const equipo = elemento('span', 'badge badge-soft-muted ml-1');
                equipo.appendChild(elemento('i', 'bi bi-people mr-1'));
                equipo.appendChild(document.createTextNode(t.equipo));
                etiquetas.appendChild(equipo);
            }
            fila.appendChild(etiquetas);
            lista.appendChild(fila);
        });
    }

    // ---------- Navegación ----------
    function cambiarMes(delta) {
        mesMostrado = new Date(mesMostrado.getFullYear(), mesMostrado.getMonth() + delta, 1);
        dibujarMes();
    }

    document.getElementById('cal-anterior').addEventListener('click', function () { cambiarMes(-1); });
    document.getElementById('cal-siguiente').addEventListener('click', function () { cambiarMes(1); });
    document.getElementById('cal-hoy-boton').addEventListener('click', function () {
        mesMostrado = new Date(hoy.getFullYear(), hoy.getMonth(), 1);
        diaSeleccionado = clave(hoy);
        dibujarMes();
        dibujarDia();
    });

    // ---------- Carga de datos ----------
    dibujarMes();
    dibujarDia();
    fetch(calendario.dataset.url)
        .then(function (respuesta) {
            if (!respuesta.ok) throw new Error('HTTP ' + respuesta.status);
            return respuesta.json();
        })
        .then(function (eventos) {
            eventosPorDia = {};
            eventos.forEach(function (e) {
                (eventosPorDia[e.fecha] = eventosPorDia[e.fecha] || []).push(e);
            });
            actualizarResumen(eventos);
            dibujarMes();
            dibujarDia();
        })
        .catch(function () {
            mostrarError('No se han podido cargar las tareas del calendario. Recarga la página.');
        });
})();
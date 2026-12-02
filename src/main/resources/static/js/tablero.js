// Tablero Kanban del equipo (historia 014)
// Arrastrar y soltar con la API HTML5 Drag and Drop, sin librerías externas.
// Al soltar una tarjeta se guarda el nuevo estado con fetch; si falla, vuelve a su columna.
(function () {
    const tablero = document.getElementById('tablero');
    if (!tablero) return;

    const urlBase = tablero.dataset.url;        // /api/equipos/{idEquipo}/tareas/
    const columnas = Array.from(tablero.querySelectorAll('.kanban-col'));
    let tarjetaArrastrada = null;

    function listaDe(columna) {
        return columna.querySelector('.kanban-lista');
    }

    function actualizarContadores() {
        columnas.forEach(function (columna) {
            columna.querySelector('.kanban-contador').textContent =
                listaDe(columna).querySelectorAll('.kanban-card').length;
        });
    }

    function actualizarProgreso(progreso) {
        document.getElementById('progreso-texto').textContent =
            progreso.hechas + ' de ' + progreso.total + ' tareas hechas (' + progreso.porcentaje + ' %)';
        document.getElementById('progreso-barra').style.width = progreso.porcentaje + '%';
    }

    function mostrarError(mensaje) {
        const alerta = document.getElementById('tablero-error');
        alerta.textContent = mensaje;
        alerta.classList.remove('d-none');
    }

    // Mueve la tarjeta a la columna destino y guarda el cambio en el servidor
    function moverTarjeta(tarjeta, columnaDestino) {
        const columnaOrigen = tarjeta.closest('.kanban-col');
        if (columnaOrigen === columnaDestino) return;

        listaDe(columnaDestino).appendChild(tarjeta);
        actualizarContadores();
        tarjeta.classList.add('guardando');

        fetch(urlBase + tarjeta.dataset.tareaId + '/estado', {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ estado: columnaDestino.dataset.estado })
        })
            .then(function (respuesta) {
                if (!respuesta.ok) throw new Error('HTTP ' + respuesta.status);
                return respuesta.json();
            })
            .then(actualizarProgreso)
            .catch(function () {
                // Si no se ha podido guardar, la tarjeta vuelve a su columna
                listaDe(columnaOrigen).appendChild(tarjeta);
                actualizarContadores();
                mostrarError('No se ha podido guardar el cambio. Inténtalo de nuevo.');
            })
            .finally(function () {
                tarjeta.classList.remove('guardando');
            });
    }

    // ---- Arrastrar y soltar ----
    tablero.addEventListener('dragstart', function (e) {
        tarjetaArrastrada = e.target.closest('.kanban-card');
        if (!tarjetaArrastrada) return;
        tarjetaArrastrada.classList.add('arrastrando');
        e.dataTransfer.effectAllowed = 'move';
        e.dataTransfer.setData('text/plain', tarjetaArrastrada.dataset.tareaId); // necesario en Firefox
    });

    tablero.addEventListener('dragend', function () {
        if (tarjetaArrastrada) tarjetaArrastrada.classList.remove('arrastrando');
        columnas.forEach(function (columna) { columna.classList.remove('sobre'); });
        tarjetaArrastrada = null;
    });

    columnas.forEach(function (columna) {
        columna.addEventListener('dragover', function (e) {
            e.preventDefault();             // permite soltar en esta columna
            columna.classList.add('sobre');
        });
        columna.addEventListener('dragleave', function () {
            columna.classList.remove('sobre');
        });
        columna.addEventListener('drop', function (e) {
            e.preventDefault();
            columna.classList.remove('sobre');
            if (tarjetaArrastrada) moverTarjeta(tarjetaArrastrada, columna);
        });
    });

    // ---- Botones ◀ ▶: alternativa accesible sin ratón ----
    tablero.addEventListener('click', function (e) {
        const boton = e.target.closest('.kanban-mover');
        if (!boton) return;
        const tarjeta = boton.closest('.kanban-card');
        const destino = columnas.indexOf(tarjeta.closest('.kanban-col')) + parseInt(boton.dataset.dir, 10);
        if (destino >= 0 && destino < columnas.length) moverTarjeta(tarjeta, columnas[destino]);
    });
})();
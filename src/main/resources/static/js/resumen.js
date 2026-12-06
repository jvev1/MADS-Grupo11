// Historia 028: dibuja los gráficos de la página "Mi resumen" con Chart.js.
// Los datos los deja la página en window.datosResumen (calculados por ResumenService).
(function () {
    var datos = window.datosResumen;
    if (!datos) return;

    // Si Chart.js no ha cargado (sin internet), avisamos: las cifras y leyendas siguen visibles
    if (typeof Chart === 'undefined') {
        var aviso = document.getElementById('aviso-graficos');
        if (aviso) aviso.classList.remove('d-none');
        return;
    }

    var sinLeyenda = { legend: { display: false } };   // la leyenda ya está en HTML

    // Rosco de tareas por categoría, con el color de cada categoría
    new Chart(document.getElementById('grafico-categorias'), {
        type: 'doughnut',
        data: {
            labels: datos.porCategoria.map(function (c) { return c.etiqueta; }),
            datasets: [{
                data: datos.porCategoria.map(function (c) { return c.cantidad; }),
                backgroundColor: datos.porCategoria.map(function (c) { return c.color; }),
                borderWidth: 2
            }]
        },
        options: { maintainAspectRatio: false, cutout: '60%', plugins: sinLeyenda }
    });

    // Barras de tareas por prioridad (Alta, Media, Baja)
    new Chart(document.getElementById('grafico-prioridades'), {
        type: 'bar',
        data: {
            labels: datos.porPrioridad.map(function (p) { return p.etiqueta; }),
            datasets: [{
                data: datos.porPrioridad.map(function (p) { return p.cantidad; }),
                backgroundColor: datos.porPrioridad.map(function (p) { return p.color; }),
                borderRadius: 6
            }]
        },
        options: {
            maintainAspectRatio: false,
            plugins: sinLeyenda,
            scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
        }
    });

    // Barra horizontal apilada: hechas (verde) frente a pendientes (gris)
    new Chart(document.getElementById('grafico-estado'), {
        type: 'bar',
        data: {
            labels: ['Tareas'],
            datasets: [
                { label: 'Hechas', data: [datos.hechas], backgroundColor: '#16a34a', borderRadius: 6 },
                { label: 'Pendientes', data: [datos.pendientes], backgroundColor: '#cbd5e1', borderRadius: 6 }
            ]
        },
        options: {
            indexAxis: 'y',
            maintainAspectRatio: false,
            scales: {
                x: { stacked: true, beginAtZero: true, ticks: { precision: 0 } },
                y: { stacked: true, display: false }
            }
        }
    });
})();

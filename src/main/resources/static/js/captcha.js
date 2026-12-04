// Botón "otra pregunta" del captcha del login:
// pide una pregunta nueva al servidor sin recargar la página.
(function () {
    const boton = document.getElementById('captcha-refrescar');
    const pregunta = document.getElementById('captcha-pregunta');
    const campo = document.getElementById('captcha');
    if (!boton || !pregunta || !campo) return;

    boton.addEventListener('click', function () {
        boton.disabled = true;
        fetch(boton.dataset.url, { headers: { 'Accept': 'application/json' } })
            .then(function (res) {
                if (!res.ok) throw new Error('Error ' + res.status);
                return res.json();
            })
            .then(function (datos) {
                pregunta.textContent = datos.pregunta;
                campo.value = '';
                campo.focus();
            })
            .catch(function () {
                // Si falla, se mantiene la pregunta actual y el formulario sigue funcionando
            })
            .finally(function () {
                boton.disabled = false;
            });
    });
})();
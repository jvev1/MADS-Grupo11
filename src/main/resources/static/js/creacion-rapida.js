// Historia 027: vista previa de la creación rápida de tareas.
// Mientras el usuario escribe en el campo, aplica las mismas reglas que CreacionRapidaService
// (en el servidor) y enseña, antes de pulsar Enter, el título y las etiquetas que se van a crear.
// Los datos de las categorías del usuario los deja la página en window.categoriasUsuario.
(function () {
    var campo = document.getElementById('linea');
    var previa = document.getElementById('vista-previa');
    if (!campo || !previa) return;

    // Prioridades válidas: texto y clase CSS de su etiqueta (las mismas que PrioridadTarea)
    var prioridades = {
        alta: ['Alta', 'badge-soft-danger'],
        media: ['Media', 'badge-soft-warning'],
        baja: ['Baja', 'badge-soft-success']
    };
    // nombre en minúsculas -> [nombre, color]
    var categorias = window.categoriasUsuario || {};
    var colorNueva = window.colorNuevaCategoria || '#64748b';

    // Crea una etiqueta (badge) con su texto, clase y, si se indica, color de fondo
    function etiqueta(texto, clase, color) {
        var span = document.createElement('span');
        span.className = 'badge mr-1 ' + clase;
        if (color) span.style.backgroundColor = color;
        span.textContent = texto;
        return span;
    }

    function actualizar() {
        var palabras = campo.value.trim().split(/\s+/).filter(Boolean);
        var prioridad = 'media', categoria = null, titulo = [], ignoradas = [];

        // Mismas reglas que el servidor: !prioridad, #Categoria (con _ como espacio) y el resto es título
        palabras.forEach(function (palabra) {
            var valor = palabra.slice(1).toLowerCase();
            if (palabra.charAt(0) === '!' && prioridades[valor]) {
                prioridad = valor;
            } else if (palabra.charAt(0) === '#' && palabra.length > 1) {
                categoria = palabra.slice(1).replace(/_/g, ' ');
            } else {
                titulo.push(palabra);
                if (palabra.charAt(0) === '!' && palabra.length > 1) ignoradas.push(palabra);
            }
        });

        previa.innerHTML = '';
        if (!palabras.length) return;

        // Título (en rojo si falta)
        var textoTitulo = document.createElement('span');
        textoTitulo.className = 'mr-2 font-weight-bold' + (titulo.length ? '' : ' text-danger');
        textoTitulo.textContent = titulo.length ? titulo.join(' ') : 'Falta el título';
        previa.appendChild(textoTitulo);

        // Prioridad
        previa.appendChild(etiqueta(prioridades[prioridad][0], prioridades[prioridad][1]));

        // Categoría: la existente con su color, o aviso de que se creará una nueva
        if (categoria) {
            var existente = categorias[categoria.toLowerCase()];
            if (existente) {
                previa.appendChild(etiqueta(existente[0], 'badge-categoria', existente[1]));
            } else {
                previa.appendChild(etiqueta('Nueva categoría: ' + categoria, 'badge-categoria', colorNueva));
            }
        }

        // Palabras con ! que no son una prioridad: se quedan en el título
        ignoradas.forEach(function (palabra) {
            var aviso = document.createElement('small');
            aviso.className = 'text-muted ml-1';
            aviso.textContent = '"' + palabra + '" no es una prioridad';
            previa.appendChild(aviso);
        });
    }

    campo.addEventListener('input', actualizar);
})();

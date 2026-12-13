package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.dto.TareaData;
import madstodolist.model.ColorCategoria;
import madstodolist.model.PrioridadTarea;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Historia 027: crea una tarea a partir de una sola línea, por ejemplo "Preparar informe !alta #Trabajo".
//  - !alta / !media / !baja ponen la prioridad (sin distinguir mayúsculas; por defecto Media)
//  - #Nombre pone la categoría (el guion bajo hace de espacio); si no existe, se crea
//  - el resto de palabras forman el título (también "!urgente" u otras que no sean una prioridad)
// La vista previa de la página (js/creacion-rapida.js) aplica estas mismas reglas en el navegador
@Service
public class CreacionRapidaService {

    @Autowired
    private TareaService tareaService;

    @Autowired
    private CategoriaService categoriaService;

    // Todo en una transacción: si algo falla, no se queda nada a medias (ni tarea ni categoría)
    @Transactional
    public TareaData crearTareaRapida(Long idUsuario, String linea) {
        PrioridadTarea prioridad = PrioridadTarea.MEDIA;
        String nombreCategoria = null;
        List<String> palabrasTitulo = new ArrayList<>();

        // 1. Recorremos la línea palabra a palabra y clasificamos cada una
        String texto = linea == null ? "" : linea.trim();
        for (String palabra : texto.split("\\s+")) {
            if (palabra.isEmpty()) continue;
            PrioridadTarea leida = leerPrioridad(palabra);
            if (leida != null) {
                prioridad = leida;
            } else if (palabra.startsWith("#") && palabra.length() > 1) {
                nombreCategoria = palabra.substring(1).replace('_', ' ');
            } else {
                palabrasTitulo.add(palabra);
            }
        }

        // 2. Sin título no se crea nada (comprobado antes de tocar la base de datos)
        String titulo = String.join(" ", palabrasTitulo);
        if (titulo.isEmpty())
            throw new TareaServiceException("Escribe un título para la tarea, por ejemplo: Preparar informe !alta #Trabajo");

        // 3. Creamos la tarea y, si se ha escrito, le ponemos la categoría (creándola si hace falta)
        TareaData tarea = tareaService.nuevaTareaUsuario(idUsuario, titulo, prioridad);
        if (nombreCategoria != null) {
            CategoriaData categoria = buscarOCrearCategoria(idUsuario, nombreCategoria);
            tarea = tareaService.asignarCategoria(tarea.getId(), categoria.getId());
        }
        return tarea;
    }

    // Color que tendrá la próxima categoría creada automáticamente: el siguiente de la paleta,
    // para que cada categoría nueva salga de un color distinto. Lo usa también la vista previa
    @Transactional(readOnly = true)
    public ColorCategoria colorParaNuevaCategoria(Long idUsuario) {
        ColorCategoria[] paleta = ColorCategoria.values();
        return paleta[categoriaService.categoriasUsuario(idUsuario).size() % paleta.length];
    }

    // "!alta" -> ALTA, "!MEDIA" -> MEDIA... Devuelve null si la palabra no es una prioridad
    private PrioridadTarea leerPrioridad(String palabra) {
        if (!palabra.startsWith("!")) return null;
        String valor = palabra.substring(1).toUpperCase(Locale.ROOT);
        for (PrioridadTarea prioridad : PrioridadTarea.values()) {
            if (prioridad.name().equals(valor)) return prioridad;
        }
        return null;
    }

    // Busca la categoría del usuario por nombre sin distinguir mayúsculas; si no existe, la crea
    private CategoriaData buscarOCrearCategoria(Long idUsuario, String nombre) {
        return categoriaService.categoriasUsuario(idUsuario).stream()
                .filter(categoria -> categoria.getNombre().equalsIgnoreCase(nombre))
                .findFirst()
                .orElseGet(() -> categoriaService.crearCategoria(idUsuario, nombre, colorParaNuevaCategoria(idUsuario)));
    }
}

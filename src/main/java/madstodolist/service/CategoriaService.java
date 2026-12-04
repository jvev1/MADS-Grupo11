package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.model.Categoria;
import madstodolist.model.ColorCategoria;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.CategoriaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

// Lógica de las categorías personalizadas (historia 019)
@Service
public class CategoriaService {

    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private ModelMapper modelMapper;

    // Crea una categoría del usuario. El nombre no puede estar vacío ni repetirse entre sus categorías
    @Transactional
    public CategoriaData crearCategoria(Long idUsuario, String nombre, ColorCategoria color) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new CategoriaServiceException("No existe el usuario " + idUsuario));
        String nombreLimpio = comprobarNombre(idUsuario, nombre, null);
        comprobarColor(color);
        Categoria categoria = categoriaRepository.save(new Categoria(usuario, nombreLimpio, color));
        return modelMapper.map(categoria, CategoriaData.class);
    }

    // Categorías de un usuario ordenadas por nombre
    @Transactional(readOnly = true)
    public List<CategoriaData> categoriasUsuario(Long idUsuario) {
        return categoriaRepository.findByUsuarioIdOrderByNombreAsc(idUsuario).stream()
                .map(categoria -> modelMapper.map(categoria, CategoriaData.class))
                .collect(Collectors.toList());
    }

    // Devuelve la categoría, o null si no existe
    @Transactional(readOnly = true)
    public CategoriaData findById(Long idCategoria) {
        return categoriaRepository.findById(idCategoria)
                .map(categoria -> modelMapper.map(categoria, CategoriaData.class))
                .orElse(null);
    }

    // Cambia nombre y color. Las tareas apuntan a la categoría, así que ven el color nuevo sin tocarlas
    @Transactional
    public CategoriaData modificarCategoria(Long idCategoria, String nombre, ColorCategoria color) {
        Categoria categoria = getCategoriaOrThrow(idCategoria);
        String nombreLimpio = comprobarNombre(categoria.getUsuario().getId(), nombre, idCategoria);
        comprobarColor(color);
        categoria.setNombre(nombreLimpio);
        categoria.setColor(color);
        return modelMapper.map(categoria, CategoriaData.class);
    }

    // Borra la categoría. Antes quita la categoría a sus tareas: las tareas NO se borran
    @Transactional
    public void borrarCategoria(Long idCategoria) {
        Categoria categoria = getCategoriaOrThrow(idCategoria);
        for (Tarea tarea : tareaRepository.findByCategoriaId(idCategoria)) {
            tarea.setCategoria(null);
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria getCategoriaOrThrow(Long idCategoria) {
        return categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new CategoriaServiceException("No existe la categoría " + idCategoria));
    }

    // Comprueba que el nombre no está vacío ni repetido (sin distinguir mayúsculas) entre las
    // categorías del usuario. idExcluida es la categoría que se está editando (null al crear).
    // Devuelve el nombre sin espacios al principio ni al final
    private String comprobarNombre(Long idUsuario, String nombre, Long idExcluida) {
        if (nombre == null || nombre.trim().isEmpty())
            throw new CategoriaServiceException("El nombre de la categoría no puede estar vacío");
        String nombreLimpio = nombre.trim();
        boolean repetido = categoriaRepository.findByUsuarioIdOrderByNombreAsc(idUsuario).stream()
                .anyMatch(c -> c.getNombre().equalsIgnoreCase(nombreLimpio) && !c.getId().equals(idExcluida));
        if (repetido)
            throw new CategoriaServiceException("Ya tienes una categoría llamada " + nombreLimpio);
        return nombreLimpio;
    }

    private void comprobarColor(ColorCategoria color) {
        if (color == null)
            throw new CategoriaServiceException("Hay que elegir un color");
    }
}

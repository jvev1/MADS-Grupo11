package madstodolist.service;

import madstodolist.dto.ConteoData;
import madstodolist.dto.ResumenData;
import madstodolist.dto.TareaData;
import madstodolist.model.EstadoTarea;
import madstodolist.model.PrioridadTarea;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Historia 028: calcula el resumen de la página "Mi resumen".
// Cuenta las mismas tareas que la barra de progreso de la 020: las personales del usuario
// y las de equipo asignadas a él
@Service
public class ResumenService {

    // Gris claro para las tareas sin categoría (distinto del gris de la paleta de categorías)
    static final String COLOR_SIN_CATEGORIA = "#cbd5e1";

    // Colores de las prioridades en los gráficos: los mismos tonos que sus etiquetas
    private static final Map<PrioridadTarea, String> COLORES_PRIORIDAD = new EnumMap<>(PrioridadTarea.class);
    static {
        COLORES_PRIORIDAD.put(PrioridadTarea.ALTA, "#dc2626");
        COLORES_PRIORIDAD.put(PrioridadTarea.MEDIA, "#d97706");
        COLORES_PRIORIDAD.put(PrioridadTarea.BAJA, "#16a34a");
    }

    @Autowired
    private TareaService tareaService;

    @Transactional(readOnly = true)
    public ResumenData resumenUsuario(Long idUsuario) {
        // 1. Las tareas que cuentan: personales + de equipo asignadas al usuario
        List<TareaData> tareas = new ArrayList<>(tareaService.allTareasUsuario(idUsuario));
        tareas.addAll(tareaService.tareasAsignadas(idUsuario));

        // 2. Cifras
        int hechas = (int) tareas.stream().filter(t -> t.getEstado() == EstadoTarea.HECHA).count();
        int destacadas = (int) tareas.stream().filter(TareaData::isDestacada).count();

        return new ResumenData(tareas.size(), hechas, destacadas, porCategoria(tareas), porPrioridad(tareas));
    }

    // Agrupa por categoría usando el nombre y el color que lleva cada tarea, así una tarea de
    // equipo con la categoría de otro compañero también sale con su color.
    // Orden alfabético y "Sin categoría" al final
    private List<ConteoData> porCategoria(List<TareaData> tareas) {
        Map<Long, ConteoAcumulado> grupos = new LinkedHashMap<>();
        int sinCategoria = 0;
        for (TareaData tarea : tareas) {
            if (tarea.getCategoriaId() == null) {
                sinCategoria++;
            } else {
                grupos.computeIfAbsent(tarea.getCategoriaId(),
                        id -> new ConteoAcumulado(tarea.getCategoriaNombre(), tarea.getCategoriaColor().getHex()))
                        .cantidad++;
            }
        }

        List<ConteoData> resultado = new ArrayList<>();
        grupos.values().stream()
                .sorted(Comparator.comparing((ConteoAcumulado g) -> g.etiqueta, String.CASE_INSENSITIVE_ORDER))
                .forEach(g -> resultado.add(new ConteoData(g.etiqueta, g.color, g.cantidad)));
        if (sinCategoria > 0) {
            resultado.add(new ConteoData("Sin categoría", COLOR_SIN_CATEGORIA, sinCategoria));
        }
        return resultado;
    }

    // Una barra por prioridad, siempre en orden Alta, Media, Baja (aunque tenga 0 tareas)
    private List<ConteoData> porPrioridad(List<TareaData> tareas) {
        List<ConteoData> resultado = new ArrayList<>();
        for (PrioridadTarea prioridad : PrioridadTarea.values()) {
            int cantidad = (int) tareas.stream().filter(t -> t.getPrioridad() == prioridad).count();
            resultado.add(new ConteoData(prioridad.getNombre(), COLORES_PRIORIDAD.get(prioridad), cantidad));
        }
        return resultado;
    }

    // Contador auxiliar mientras se agrupan las tareas de cada categoría
    private static class ConteoAcumulado {
        final String etiqueta;
        final String color;
        int cantidad = 0;

        ConteoAcumulado(String etiqueta, String color) {
            this.etiqueta = etiqueta;
            this.color = color;
        }
    }
}

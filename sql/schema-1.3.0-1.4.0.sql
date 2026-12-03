-- Migración de la base de datos de la versión 1.3.0 a la siguiente
-- Nueva columna bloqueado en la tabla usuarios (bloqueo de usuarios por el administrador)
ALTER TABLE public.usuarios
ADD COLUMN bloqueado boolean NOT NULL DEFAULT false;
-- 011 Tareas del equipo: una tarea puede pertenecer a un equipo (null = tarea personal)
ALTER TABLE public.tareas
ADD COLUMN equipo_id bigint;
ALTER TABLE public.tareas
ADD CONSTRAINT fk_tareas_equipo FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);
-- 012 Asignar tareas del equipo: responsable de una tarea de equipo (null = sin asignar)
ALTER TABLE public.tareas
ADD COLUMN responsable_id bigint;
ALTER TABLE public.tareas
ADD CONSTRAINT fk_tareas_responsable FOREIGN KEY (responsable_id) REFERENCES public.usuarios(id);

-- 013 Estado y progreso de las tareas del equipo: estado de cada tarea (las existentes quedan como PENDIENTE)
ALTER TABLE public.tareas
ADD COLUMN estado character varying(255) NOT NULL DEFAULT 'PENDIENTE';

-- 016 Prioridad de las tareas: ALTA, MEDIA o BAJA (las existentes quedan como MEDIA)
ALTER TABLE public.tareas
ADD COLUMN prioridad character varying(255) NOT NULL DEFAULT 'MEDIA';

-- 025 Responsable del equipo: quien lo crea (null = equipo antiguo, lo gestiona el administrador)
ALTER TABLE public.equipos
ADD COLUMN responsable_id bigint;
ALTER TABLE public.equipos
ADD CONSTRAINT fk_equipos_responsable FOREIGN KEY (responsable_id) REFERENCES public.usuarios(id);

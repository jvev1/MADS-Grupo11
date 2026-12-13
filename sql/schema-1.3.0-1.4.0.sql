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

-- 017 Destacar tareas: marca de la estrella (las existentes quedan sin destacar)
ALTER TABLE public.tareas
ADD COLUMN destacada boolean NOT NULL DEFAULT false;

-- 019 Categorías personalizadas con color: tabla de categorías de cada usuario
-- y categoría (opcional) de cada tarea. Las tareas existentes quedan sin categoría
CREATE TABLE public.categorias (
    id bigserial PRIMARY KEY,
    color character varying(255) NOT NULL,
    nombre character varying(255) NOT NULL,
    usuario_id bigint NOT NULL,
    CONSTRAINT fk_categorias_usuario FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id)
);
ALTER TABLE public.tareas
ADD COLUMN categoria_id bigint;
ALTER TABLE public.tareas
ADD CONSTRAINT fk_tareas_categoria FOREIGN KEY (categoria_id) REFERENCES public.categorias(id);
ALTER TABLE public.tareas
ADD COLUMN fecha_limite date;


-- 024 Editar el perfil de usuario: foto de perfil (opcional), guardada en la BD junto con su tipo de imagen
ALTER TABLE public.usuarios
    ADD COLUMN foto bytea;
ALTER TABLE public.usuarios
    ADD COLUMN foto_tipo character varying(50);

-- 023 Avisos de incumplimiento: el responsable del equipo puede descartar el aviso de una tarea vencida
ALTER TABLE public.tareas
    ADD COLUMN aviso_descartado boolean NOT NULL DEFAULT false;

-- 025 Responsable del equipo: quien lo crea (null = equipo antiguo, lo gestiona el administrador)
ALTER TABLE public.equipos
    ADD COLUMN responsable_id bigint;
ALTER TABLE public.equipos
    ADD CONSTRAINT fk_equipos_responsable FOREIGN KEY (responsable_id) REFERENCES public.usuarios(id);

-- 029 Pomodoro en las tareas: configuración de cada usuario y pomodoros terminados por tarea
ALTER TABLE public.usuarios
    ADD COLUMN pomodoro_trabajo integer NOT NULL DEFAULT 25;
ALTER TABLE public.usuarios
    ADD COLUMN pomodoro_descanso integer NOT NULL DEFAULT 5;
ALTER TABLE public.usuarios
    ADD COLUMN pomodoro_descanso_largo integer NOT NULL DEFAULT 15;
ALTER TABLE public.usuarios
    ADD COLUMN pomodoro_ciclos integer NOT NULL DEFAULT 4;
ALTER TABLE public.tareas
    ADD COLUMN pomodoros integer NOT NULL DEFAULT 0;

-- 026 Comentarios en las tareas del equipo: autor, fecha y texto (máximo 500 caracteres)
CREATE TABLE public.comentarios (
    id bigserial PRIMARY KEY,
    texto character varying(500) NOT NULL,
    fecha timestamp without time zone NOT NULL,
    tarea_id bigint NOT NULL,
    autor_id bigint NOT NULL,
    CONSTRAINT fk_comentarios_tarea FOREIGN KEY (tarea_id) REFERENCES public.tareas(id),
    CONSTRAINT fk_comentarios_autor FOREIGN KEY (autor_id) REFERENCES public.usuarios(id)
);

-- Editar comentarios: fecha de la última edición (null = no editado)
ALTER TABLE public.comentarios
ADD COLUMN fecha_edicion timestamp without time zone;

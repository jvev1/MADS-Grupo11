--
-- PostgreSQL database dump
--

\restrict fz1YZDzq1692wJ6X9LBhRaNoBWfSRZegziqrriI3LqUewjN0KdiURsJH3ol6J9H

-- Dumped from database version 13.23 (Debian 13.23-1.pgdg13+1)
-- Dumped by pg_dump version 13.23 (Debian 13.23-1.pgdg13+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE ONLY public.equipo_usuario DROP CONSTRAINT fksabsvjgvfuen6hmyg7gn7oq4v;
ALTER TABLE ONLY public.equipo_usuario DROP CONSTRAINT fkk4y9gec15ccnirp3r7w29o66p;
ALTER TABLE ONLY public.tareas DROP CONSTRAINT fkdmoaxl7yv4q6vkc9h32wvbddr;
ALTER TABLE ONLY public.tareas DROP CONSTRAINT fk_tareas_responsable;
ALTER TABLE ONLY public.tareas DROP CONSTRAINT fk_tareas_equipo;
ALTER TABLE ONLY public.tareas DROP CONSTRAINT fk_tareas_categoria;
ALTER TABLE ONLY public.equipos DROP CONSTRAINT fk_equipos_responsable;
ALTER TABLE ONLY public.comentarios DROP CONSTRAINT fk_comentarios_tarea;
ALTER TABLE ONLY public.comentarios DROP CONSTRAINT fk_comentarios_autor;
ALTER TABLE ONLY public.categorias DROP CONSTRAINT fk_categorias_usuario;
ALTER TABLE ONLY public.usuarios DROP CONSTRAINT usuarios_pkey;
ALTER TABLE ONLY public.tareas DROP CONSTRAINT tareas_pkey;
ALTER TABLE ONLY public.equipos DROP CONSTRAINT equipos_pkey;
ALTER TABLE ONLY public.equipo_usuario DROP CONSTRAINT equipo_usuario_pkey;
ALTER TABLE ONLY public.comentarios DROP CONSTRAINT comentarios_pkey;
ALTER TABLE ONLY public.categorias DROP CONSTRAINT categorias_pkey;
ALTER TABLE public.usuarios ALTER COLUMN id DROP DEFAULT;
ALTER TABLE public.tareas ALTER COLUMN id DROP DEFAULT;
ALTER TABLE public.equipos ALTER COLUMN id DROP DEFAULT;
ALTER TABLE public.comentarios ALTER COLUMN id DROP DEFAULT;
ALTER TABLE public.categorias ALTER COLUMN id DROP DEFAULT;
DROP SEQUENCE public.usuarios_id_seq;
DROP TABLE public.usuarios;
DROP SEQUENCE public.tareas_id_seq;
DROP TABLE public.tareas;
DROP SEQUENCE public.equipos_id_seq;
DROP TABLE public.equipos;
DROP TABLE public.equipo_usuario;
DROP SEQUENCE public.comentarios_id_seq;
DROP TABLE public.comentarios;
DROP SEQUENCE public.categorias_id_seq;
DROP TABLE public.categorias;
SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: categorias; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.categorias (
    id bigint NOT NULL,
    color character varying(255) NOT NULL,
    nombre character varying(255) NOT NULL,
    usuario_id bigint NOT NULL
);


ALTER TABLE public.categorias OWNER TO mads;

--
-- Name: categorias_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.categorias_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.categorias_id_seq OWNER TO mads;

--
-- Name: categorias_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.categorias_id_seq OWNED BY public.categorias.id;


--
-- Name: comentarios; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.comentarios (
    id bigint NOT NULL,
    texto character varying(500) NOT NULL,
    fecha timestamp without time zone NOT NULL,
    tarea_id bigint NOT NULL,
    autor_id bigint NOT NULL,
    fecha_edicion timestamp without time zone
);


ALTER TABLE public.comentarios OWNER TO mads;

--
-- Name: comentarios_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.comentarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.comentarios_id_seq OWNER TO mads;

--
-- Name: comentarios_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.comentarios_id_seq OWNED BY public.comentarios.id;


--
-- Name: equipo_usuario; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipo_usuario (
    fk_equipo bigint NOT NULL,
    fk_usuario bigint NOT NULL
);


ALTER TABLE public.equipo_usuario OWNER TO mads;

--
-- Name: equipos; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipos (
    id bigint NOT NULL,
    nombre character varying(255) NOT NULL,
    descripcion character varying(255),
    responsable_id bigint
);


ALTER TABLE public.equipos OWNER TO mads;

--
-- Name: equipos_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.equipos_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.equipos_id_seq OWNER TO mads;

--
-- Name: equipos_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.equipos_id_seq OWNED BY public.equipos.id;


--
-- Name: tareas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.tareas (
    id bigint NOT NULL,
    titulo character varying(255) NOT NULL,
    usuario_id bigint NOT NULL,
    equipo_id bigint,
    responsable_id bigint,
    estado character varying(255) DEFAULT 'PENDIENTE'::character varying NOT NULL,
    prioridad character varying(255) DEFAULT 'MEDIA'::character varying NOT NULL,
    destacada boolean DEFAULT false NOT NULL,
    categoria_id bigint,
    fecha_limite date,
    aviso_descartado boolean DEFAULT false NOT NULL,
    pomodoros integer DEFAULT 0 NOT NULL
);


ALTER TABLE public.tareas OWNER TO mads;

--
-- Name: tareas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.tareas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.tareas_id_seq OWNER TO mads;

--
-- Name: tareas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.tareas_id_seq OWNED BY public.tareas.id;


--
-- Name: usuarios; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.usuarios (
    id bigint NOT NULL,
    admin boolean NOT NULL,
    email character varying(255) NOT NULL,
    fecha_nacimiento date,
    nombre character varying(255),
    password character varying(255),
    bloqueado boolean DEFAULT false NOT NULL,
    foto bytea,
    foto_tipo character varying(50),
    pomodoro_trabajo integer DEFAULT 25 NOT NULL,
    pomodoro_descanso integer DEFAULT 5 NOT NULL,
    pomodoro_descanso_largo integer DEFAULT 15 NOT NULL,
    pomodoro_ciclos integer DEFAULT 4 NOT NULL
);


ALTER TABLE public.usuarios OWNER TO mads;

--
-- Name: usuarios_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.usuarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.usuarios_id_seq OWNER TO mads;

--
-- Name: usuarios_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.usuarios_id_seq OWNED BY public.usuarios.id;


--
-- Name: categorias id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.categorias ALTER COLUMN id SET DEFAULT nextval('public.categorias_id_seq'::regclass);


--
-- Name: comentarios id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios ALTER COLUMN id SET DEFAULT nextval('public.comentarios_id_seq'::regclass);


--
-- Name: equipos id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos ALTER COLUMN id SET DEFAULT nextval('public.equipos_id_seq'::regclass);


--
-- Name: tareas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas ALTER COLUMN id SET DEFAULT nextval('public.tareas_id_seq'::regclass);


--
-- Name: usuarios id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.usuarios ALTER COLUMN id SET DEFAULT nextval('public.usuarios_id_seq'::regclass);


--
-- Data for Name: categorias; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.categorias (id, color, nombre, usuario_id) FROM stdin;
1	AZUL	Clase	1
\.


--
-- Data for Name: comentarios; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.comentarios (id, texto, fecha, tarea_id, autor_id, fecha_edicion) FROM stdin;
1	holaaa	2026-12-13 18:40:16.148	6	1	2026-12-13 18:40:21.513
\.


--
-- Data for Name: equipo_usuario; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipo_usuario (fk_equipo, fk_usuario) FROM stdin;
3	2
3	1
2	1
4	1
\.


--
-- Data for Name: equipos; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipos (id, nombre, descripcion, responsable_id) FROM stdin;
2	Equipo2	\N	\N
4	11		1
3	Elche	equipazo	1
\.


--
-- Data for Name: tareas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.tareas (id, titulo, usuario_id, equipo_id, responsable_id, estado, prioridad, destacada, categoria_id, fecha_limite, aviso_descartado, pomodoros) FROM stdin;
1	comer	3	\N	\N	PENDIENTE	MEDIA	f	\N	\N	f	0
2	beber	3	\N	\N	PENDIENTE	MEDIA	f	\N	\N	f	0
4	hola	2	\N	\N	PENDIENTE	MEDIA	f	\N	\N	f	0
5	hola	1	3	\N	PENDIENTE	MEDIA	f	\N	\N	f	0
6	tarea	1	3	\N	PENDIENTE	MEDIA	f	\N	2026-12-18	f	0
7	Preparar demo	1	\N	\N	PENDIENTE	ALTA	f	1	\N	f	0
\.


--
-- Data for Name: usuarios; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.usuarios (id, admin, email, fecha_nacimiento, nombre, password, bloqueado, foto, foto_tipo, pomodoro_trabajo, pomodoro_descanso, pomodoro_descanso_largo, pomodoro_ciclos) FROM stdin;
1	f	eva@ua	2004-09-02	eva	eva	f	\N	\N	25	5	15	4
2	t	admi@ua	2004-09-02	admi	admi	f	\N	\N	25	5	15	4
3	f	seva@ua	2004-09-02	seva	seva	f	\N	\N	25	5	15	4
4	f	juan@ua.es	2001-12-01	juan	123	f	\N	\N	25	5	15	4
\.


--
-- Name: categorias_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.categorias_id_seq', 1, true);


--
-- Name: comentarios_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.comentarios_id_seq', 1, true);


--
-- Name: equipos_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.equipos_id_seq', 4, true);


--
-- Name: tareas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.tareas_id_seq', 7, true);


--
-- Name: usuarios_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.usuarios_id_seq', 4, true);


--
-- Name: categorias categorias_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT categorias_pkey PRIMARY KEY (id);


--
-- Name: comentarios comentarios_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_pkey PRIMARY KEY (id);


--
-- Name: equipo_usuario equipo_usuario_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT equipo_usuario_pkey PRIMARY KEY (fk_equipo, fk_usuario);


--
-- Name: equipos equipos_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT equipos_pkey PRIMARY KEY (id);


--
-- Name: tareas tareas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT tareas_pkey PRIMARY KEY (id);


--
-- Name: usuarios usuarios_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_pkey PRIMARY KEY (id);


--
-- Name: categorias fk_categorias_usuario; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT fk_categorias_usuario FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: comentarios fk_comentarios_autor; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT fk_comentarios_autor FOREIGN KEY (autor_id) REFERENCES public.usuarios(id);


--
-- Name: comentarios fk_comentarios_tarea; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT fk_comentarios_tarea FOREIGN KEY (tarea_id) REFERENCES public.tareas(id);


--
-- Name: equipos fk_equipos_responsable; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT fk_equipos_responsable FOREIGN KEY (responsable_id) REFERENCES public.usuarios(id);


--
-- Name: tareas fk_tareas_categoria; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fk_tareas_categoria FOREIGN KEY (categoria_id) REFERENCES public.categorias(id);


--
-- Name: tareas fk_tareas_equipo; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fk_tareas_equipo FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);


--
-- Name: tareas fk_tareas_responsable; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fk_tareas_responsable FOREIGN KEY (responsable_id) REFERENCES public.usuarios(id);


--
-- Name: tareas fkdmoaxl7yv4q6vkc9h32wvbddr; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fkdmoaxl7yv4q6vkc9h32wvbddr FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: equipo_usuario fkk4y9gec15ccnirp3r7w29o66p; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT fkk4y9gec15ccnirp3r7w29o66p FOREIGN KEY (fk_equipo) REFERENCES public.equipos(id);


--
-- Name: equipo_usuario fksabsvjgvfuen6hmyg7gn7oq4v; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT fksabsvjgvfuen6hmyg7gn7oq4v FOREIGN KEY (fk_usuario) REFERENCES public.usuarios(id);


--
-- PostgreSQL database dump complete
--

\unrestrict fz1YZDzq1692wJ6X9LBhRaNoBWfSRZegziqrriI3LqUewjN0KdiURsJH3ol6J9H


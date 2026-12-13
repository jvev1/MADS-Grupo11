# Práctica 5 – Sprint Scrum y release 1.4.0

**Equipo 11** · Repositorio: [jvev1/MADS-Grupo11](https://github.com/jvev1/MADS-Grupo11) · Versión: **1.4.0**
· Tablero Trello: [MADS-Grupo11](https://trello.com/b/YmyPGOol/mads-grupo11)
· Tablero GitHub: [Grupo11](https://github.com/users/jvev1/projects/3)

| Miembro | Usuario GitHub | Historias de las que es responsable |
|---|---|---|
| Juan Carlos Ponce de León | `jcpd4` | 011, 012, 013, 014, 015, 029 |
| Vsevolod Nakonechnikov | `vn23-ua` | 016, 017, 018, 019, 020, 027, 028 |
| David Mateo Iglesias | `dmi15-ua` | 021, 022, 023, 024 |
| Juan Vicente Esclapez | `jvev1` | 025, 026, 030, 031 |

---

## 1. Historias de usuario del sprint

Las historias continúan la numeración de la práctica 4. El tamaño se estimó con *planning poker* usando solo 1 y 2 puntos; las que salían más grandes se partieron en varias.

| Historia | Puntos | Responsable | Issue | Pull request | Estado |
|---|---|---|---|---|---|
| 011 Tareas del equipo | 2 | Juan Carlos | #21 | #22 | Terminada |
| 012 Asignar tareas del equipo | 2 | Juan Carlos | #23 | #25 | Terminada |
| 013 Estado y progreso de las tareas del equipo | 1 | Juan Carlos | #24 | #26 | Terminada |
| 014 Tablero Kanban del equipo | 2 | Juan Carlos | #27 | #28 | Terminada |
| 015 Mejora técnica: rediseño visual de la aplicación | 1 | Juan Carlos | #29 | #30 | Terminada |
| 016 Prioridad de las tareas | 1 | Seva | #32 | #37 | Terminada |
| 017 Destacar tareas | 1 | Seva | #33 | #38 | Terminada |
| 018 Filtrar y ordenar el listado de tareas | 2 | Seva | #34 | #39 | Terminada |
| 019 Categorías personalizadas con color | 2 | Seva | #35 | #43 | Terminada |
| 020 Marcar tareas como hechas y barra de progreso | 1 | Seva | #36 | #44 | Terminada |
| 021 Captcha en el inicio de sesión | 1 | David | #31 | #42 | Terminada |
| 022 Fecha límite y calendario de tareas | 2 | David | #45 | #59 | Terminada |
| 023 Expulsión de equipo por incumplimiento de fecha | 2 | David | #60 | #63 | Terminada |
| 024 Editar perfil de usuario y foto | 1 | David | #65 | #65 | Backlog |
| 025 Responsable del equipo | 2 | Juan Vicente | #40 | #47 | Terminada |
| 026 Comentarios en las tareas del equipo | 2 | Juan Vicente | #41 | #54 | Terminada |
| 027 Creación rápida de tareas escribiendo | 2 | Seva | #48 | #50 | Terminada |
| 028 Panel Mi resumen con gráficos | 2 | Seva | #49 | #51 | Terminada |
| 029 Pomodoro en las tareas | 2 | Juan Carlos | #52 | #53 | Terminada |
| 030 Editar mis comentarios en las tareas del equipo | 1 | Juan Vicente | #55 | #66 | Terminada |
| 031 Traspasar la responsabilidad del equipo | 1 | Juan Vicente | #56 | #57 | Terminada |
| Mejora técnica: mantener la posición de la página en Mis tareas | 1 | Seva | #61 | #58 | Terminada |

---

## 2. Metodología del sprint

### 2.1 Artefactos

- **Trello (backlog del producto).** Columnas *Backlog*, *Seleccionadas*, *En marcha*, *En prueba* y *Terminadas*. Cada tarjeta tiene título, descripción, detalles, condiciones de satisfacción, etiqueta de tamaño (1 o 2) y el responsable como miembro de la tarjeta. Por indicación del profesor, este curso no se han usado páginas de Google Docs: los detalles y las condiciones de satisfacción están en la propia tarjeta y en el issue.
- **GitHub (backlog del sprint).** Tablero Kanban con *Todo*, *In Progress*, *In Pull Request* y *Done*. Los issues llevan la etiqueta de su tipo (*Código de historia de usuario*, *Mejora técnica*…) y el milestone `1.4.0`.

### 2.2 Flujo de cada historia

1. La historia pasa a *Seleccionadas* y su responsable abre el issue en GitHub.
2. Se crea la rama del issue desde `develop` y la tarjeta pasa a *En marcha*. Se desarrolla con TDD: primero los tests a partir de las condiciones de satisfacción y después el código.
3. Se abre un pull request hacia `develop`. GitHub Actions ejecuta toda la batería de tests y otro miembro del equipo revisa y aprueba el código.
4. Cuando todos los PR de la historia están mezclados, la tarjeta pasa a *En prueba* con el enlace al commit de `develop` donde se puede probar.
5. Otro miembro del equipo hace las pruebas manuales de las condiciones de satisfacción con la base de datos PostgreSQL. Si pasan, la historia pasa a *Terminadas*; si falla algo, vuelve a *En marcha* y se abre un issue de tipo bug.

---

## 3. Evolución de los tableros

### 3.1 Trello

**1 de diciembre de 2026 (Sprint Planning)**

![Trello, 1 de diciembre](images/practica5/trello-1.jpg)

**3 de diciembre de 2026**

![Trello, 3 de diciembre](images/practica5/trello-2.jpg)

**7 de diciembre de 2026**

![Trello, 7 de diciembre](images/practica5/trello-3.jpg)

**9 de diciembre de 2026 (final del sprint)**

![Trello, 9 de diciembre](images/practica5/trello-4.jpg)

### 3.2 GitHub (issues)

**1 de diciembre de 2026 (Sprint Planning)**

![GitHub, 1 de diciembre](images/practica5/github-1.png)

**3 de diciembre de 2026**

![GitHub, 3 de diciembre](images/practica5/github-2.png)

**7 de diciembre de 2026**

![GitHub, 7 de diciembre](images/practica5/github-3.png)

**9 de diciembre de 2026 (final del sprint)**

![GitHub, 9 de diciembre](images/practica5/github-4.png)

---

## 4. Pair programming

Hemos hecho las sesiones con turnos de unos 20 minutos, cambiando de *driver* (quien escribe) y *navigator* (quien revisa y piensa el siguiente paso) en cada turno. Cada miembro del equipo ha participado en dos sesiones.

| Sesión | Fecha | Pareja | Historia |
|---|---|---|---|
| 1 | 6 de diciembre de 2026 | Juan Vicente y David | 026 Comentarios en las tareas del equipo |
| 2 | 9 de diciembre de 2026 | Juan Vicente y David | 030 Editar mis comentarios en las tareas del equipo |
| 3 | 2 de diciembre de 2026 | Juan Carlos y Seva | 014 Tablero Kanban del equipo |
| 4 | 6 de diciembre de 2026 | Seva y Juan Carlos | 027 Creación rápida de tareas escribiendo |

### Sesión 1 · Comentarios en las tareas del equipo

| | |
|---|---|
| **Fecha** | Domingo, 6 de diciembre de 2026 |
| **Hora** | 16:15 – 18:05 |
| **Duración** | 1 h 50 min (4 turnos de unos 25 min, con un descanso de 5 min a mitad) |
| **Pareja** | Juan Vicente y David |
| **Historia / issue / rama** | 026 "Comentarios en las tareas del equipo", issue #41, rama `026-comentarios-tareas` |
| **Objetivo** | Implementar la capa de servicio de los comentarios (`ComentarioService`: añadir, listar y borrar) con TDD, cubriendo las condiciones de satisfacción. El modelo y la migración ya estaban hechos (commit `933bba1`). |
| **Modalidad** | Presencial, un portátil con monitor externo. Ping-pong: uno escribe el test que falla y el otro lo hace pasar; cambio de rol en cada turno. |

| Turno | Hora | Driver / Navigator | Qué se hizo | Problemas / decisiones |
|---|---|---|---|---|
| 1 | 16:15 – 16:40 | D: Juan Vicente · N: David | Tests `miembroAñadeComentario` y `comentariosDeLaTareaOrdenadosDelMasAntiguoAlMasReciente`. Esqueleto de `ComentarioService` y `ComentarioServiceException`. | El test de orden fallaba a veces: dos comentarios creados seguidos tienen la misma fecha. Se ordena por fecha y, en empate, por id (`findByTareaIdOrderByFechaAscIdAsc`). |
| 2 | 16:40 – 17:05 | D: David · N: Juan Vicente | `nuevoComentario` con validaciones: tarea personal, no miembro, texto vacío o de más de 500 caracteres. Tests `comentarioVacioODemasiadoLargoNoSeGuarda`, `comentarioDe500CaracteresSeGuarda`, `tareaPersonalNoTieneComentarios` y `quienNoEsMiembroNoPuedeComentar`. | Un texto de solo espacios se guardaba. Se hace `trim()` antes de validar y la longitud se comprueba sobre el texto limpio. Se añade el caso límite de 500 caracteres exactos. |
| 3 | 17:10 – 17:35 | D: Juan Vicente · N: David | `borrarComentario` (solo el autor). Tests `autorBorraSuComentarioPeroNoElDeOtro`, `borrarTareaBorraSusComentarios` y `borrarEquipoBorraLosComentariosDeSusTareas`. | El comentario no se borraba: seguía en `tarea.getComentarios()` y se volvía a guardar en cascada. Se quita primero de la colección y después se llama a `delete`. |
| 4 | 17:35 – 18:05 | D: David · N: Juan Vicente | Tests `comentariosSeConservanAlCambiarEstadoYResponsable` y `miembroExpulsadoNoPuedeComentarPeroSusComentariosSeQuedan`. Batería completa en verde y commit. | Si expulsan a un miembro, sus comentarios se mantienen (son historial del equipo), pero ya no puede escribir más. Se usa el DTO `ComentarioData` para no exponer entidades. |

- **Resultado:** commit `e134741` "Servicio de comentarios de las tareas del equipo" (+328 líneas). 12 tests nuevos en `ComentarioServiceTest`, todos en verde junto al resto de la batería. La historia se cerró con el PR #54 (`026-comentarios-tareas` → `develop`, "closes #41").
- **Qué ha ido bien:** el ping-pong con TDD obligó a pensar los casos límite antes de programar (texto vacío, 500 caracteres, no miembro). El navigator detectó a tiempo los fallos de orden y de borrado. Al terminar, los dos entendían el servicio igual de bien.
- **Qué ha costado / mejoraríamos:** se perdieron unos 15 minutos con el borrado en cascada de JPA, y los primeros turnos se alargaron discutiendo el nombre de los tests. La próxima vez acordaríamos antes la lista de tests a partir de las condiciones de satisfacción y usaríamos un temporizador para cambiar de rol.


### Sesión 2 · Editar comentarios de las tareas del equipo

| | |
|---|---|
| **Fecha** | Miércoles, 9 de diciembre de 2026 |
| **Hora** | 13:00 – 14:30 |
| **Duración** | 1 h 30 min (4 turnos de unos 25 min, con un descanso de 5 min a mitad) |
| **Pareja** | Juan Vicente y David |
| **Historia / issue / rama** | 030 "Editar mis comentarios en las tareas del equipo", issue #55, rama `030-editar-comentarios` |
| **Objetivo** | Preparar la base de la edición de comentarios: guardar la fecha de la última edición y implementar en `ComentarioService` la edición del comentario propio con sus tests. Reglas: solo el autor, las mismas validaciones que al escribirlo (no vacío, máximo 500 caracteres), se conserva la fecha original y la posición en la lista, y no se marca como editado si el texto no cambia. |
| **Modalidad** |Presencial, un portátil con monitor externo. Ping-pong: uno escribe el test que falla y el otro lo hace pasar; cambio de rol en cada turno.|

### Sesión 2 · Editar comentarios de las tareas del equipo

| | |
|---|---|
| **Fecha** | Miércoles, 9 de diciembre de 2026 |
| **Hora** | 13:00 – 14:30 |
| **Duración** | 1 h 30 min (4 turnos de 25 min, el último de 15 min, sin descanso) |
| **Pareja** | Juan Vicente y David |
| **Historia / issue / rama** | 030 "Editar mis comentarios en las tareas del equipo", issue #55, rama `030-editar-comentarios` |
| **Objetivo** | Preparar la base de la edición de comentarios: guardar la fecha de la última edición y implementar en `ComentarioService` la edición del comentario propio con sus tests. Reglas: solo el autor, las mismas validaciones que al escribirlo (no vacío, máximo 500 caracteres), se conserva la fecha original y la posición en la lista, y no se marca como editado si el texto no cambia. |
| **Modalidad** | Presencial, un portátil con monitor externo. Ping-pong: uno escribe el test que falla y el otro lo hace pasar; cambio de rol en cada turno.|

| Turno | Hora | Driver / Navigator | Qué se hizo | Problemas / decisiones |
|---|---|---|---|---|
| 1 | 13:00 – 13:25 | D: Juan Vicente · N: David | Nueva columna `fecha_edicion` en `comentarios` (modelo `Comentario`, `ComentarioData` y migración en `sql/schema-1.3.0-1.4.0.sql`). Tests de repositorio `comentarioNuevoNoEstaEditado`, `grabarYRecuperarFechaEdicion` y `mapearFechaEdicionAComentarioData`. Commit `d063837`. | La columna admite `null`: sin fecha de edición, el comentario no está editado. |
| 2 | 13:25 – 13:50 | D: David · N: Juan Vicente | `ComentarioService.modificarComentario`: busca el comentario, comprueba que quien edita es el autor y guarda el texto nuevo con la fecha de edición. Tests `autorEditaSuComentario`, `otroUsuarioNoPuedeEditarComentarioAjeno` y `editarComentarioInexistenteLanzaExcepcion`. | Solo el autor puede editar su comentario. |
| 3 | 13:50 – 14:15 | D: Juan Vicente · N: David | Validaciones del texto al editar, con las mismas reglas que al escribirlo. Tests `editarQuitaEspaciosDeLosExtremos`, `editarConTextoVacioODemasiadoLargoLanzaExcepcion` y `editarConTextoDe500CaracteresFunciona`. | Se reutiliza la misma comprobación del texto que al crear el comentario (`comprobarTexto`), en vez de repetir las reglas. |
| 4 | 14:15 – 14:30 | D: David · N: Juan Vicente | Si el texto no cambia, no se marca como editado. La edición no toca la fecha original ni el orden de la lista. Tests `editarConElMismoTextoNoLoMarcaComoEditado` y `editarMantieneElOrdenDeLosComentarios`. Batería completa y commit `9ce2f29`. | Si el texto no cambia, el comentario no se marca como editado y conserva su fecha original. |

- **Resultado:** commits `d063837` (modelo y migración) y `9ce2f29` (servicio) en la rama `030-editar-comentarios`. 11 tests nuevos (3 de repositorio y 8 de servicio), todos en verde junto al resto de la batería (346 tests). El resto de la historia (rutas del controller y vistas con la marca "(editado)") se terminó el 12 de diciembre y se mezcla en el PR #66 (`030-editar-comentarios` → `develop`, "closes #55"), pendiente de revisión.
- **Qué ha ido bien:** dividir la historia en piezas pequeñas (columna, permisos, validaciones y caso "mismo texto") y escribir los tests de cada una hizo que cada turno terminase con algo comprobado. Reutilizar la comprobación de texto que ya usaba `nuevoComentario` evitó repetir las reglas de vacío y 500 caracteres. Con el cambio de rol en cada turno, los dos acabamos conociendo la edición igual de bien.
- **Qué ha costado / mejoraríamos:** en la sesión solo se llegó a la capa de servicio, y las rutas y las vistas hubo que hacerlas después, en otro día, fuera de la pareja. La próxima vez acordaríamos al empezar qué parte de la historia se hace en pareja y planificaríamos turnos para cubrirla entera, o dejaríamos claro que el resto va por separado.
### Sesión 3 · Tablero Kanban del equipo

| | |
|---|---|
| **Fecha** | Miércoles, 2 de diciembre de 2026 |
| **Hora** | 07:55 – 09:25 |
| **Duración** | 1 h 30 min (4 turnos de unos 20 min) |
| **Pareja** | Juan Carlos y Seva |
| **Historia / issue / rama** | 014 "Tablero Kanban del equipo", issue #27, rama `014-kanban-equipo` |
| **Objetivo** | Terminar el tablero: la página `tableroEquipo.html` con 3 columnas, arrastrar y soltar con `tablero.js` (sin librerías) y los tests web. El servicio `tareasEquipoPorEstado` y el endpoint `PATCH` ya estaban hechos de la tarde anterior. |
| **Modalidad** | Presencial en el laboratorio, un portátil y un teclado. Driver/navigator clásico con cambio de rol cada 20 minutos. |

| Turno | Hora | Driver / Navigator | Qué se hizo | Problemas / decisiones |
|---|---|---|---|---|
| 1 | 07:55 – 08:15 | D: Seva · N: Juan Carlos | Repaso del endpoint `PATCH /api/equipos/{idEquipo}/tareas/{idTarea}/estado`. Vista `tableroEquipo.html` con las 3 columnas, contadores y barra de progreso, y botón "Ver tablero" en la página del equipo. | Un estado que no existe en el enum ya daba 400 al leer el JSON, pero un cuerpo sin estado llegaba como `null`. Se añade un 400 explícito ("Falta el estado"). |
| 2 | 08:15 – 08:35 | D: Juan Carlos · N: Seva | `tablero.js`: `dragstart`, `dragover` y `drop` con la API HTML5, y llamada `fetch` que devuelve el progreso para repintar la barra sin recargar. | En Firefox no se podía arrastrar: hace falta `dataTransfer.setData`. Además, sin `preventDefault()` en `dragover` la columna no acepta la tarjeta. |
| 3 | 08:35 – 08:55 | D: Seva · N: Juan Carlos | Si el servidor falla, la tarjeta vuelve a su columna y sale un aviso. Botones ◀ ▶ para mover tarjetas con el teclado. Commit de la página. | Se mueve la tarjeta en cuanto se suelta y se deshace si falla, para que la interfaz responda rápido. Los botones son la alternativa accesible al arrastre. |
| 4 | 08:55 – 09:25 | D: Juan Carlos · N: Seva | 6 tests en `TableroEquipoWebTest`: el miembro ve el tablero, el no miembro no, el `PATCH` correcto, 401, 404 y 400. Batería completa y commit. | La tarea de otro equipo devolvía 401 en vez de 404. Se reutiliza `comprobarMiembroYTareaDelEquipo` para que el orden de las comprobaciones sea el mismo que en el resto del controlador. |

- **Resultado:** commits `65dcbde` (página del tablero con arrastrar y soltar) y `0b7e6fd` (tests web), más el merge de `develop`. 6 tests web nuevos, todos en verde. PR #28 `014-kanban-equipo` → `develop`, mezclado el mismo día.
- **Qué ha ido bien:** tener el endpoint ya probado permitió centrarse en el JavaScript. El navigator probaba en otro navegador mientras el driver escribía, y así salió enseguida el fallo de Firefox.
- **Qué ha costado / mejoraríamos:** el JavaScript no tiene tests automáticos y se probó a mano en dos navegadores. Los turnos de 20 minutos se quedaron cortos para la parte de arrastrar y soltar. La próxima vez haríamos turnos de 25 minutos y apuntaríamos una lista de pruebas manuales.

### Sesión 4 · Creación rápida de tareas escribiendo

| | |
|---|---|
| **Fecha** | Domingo, 6 de diciembre de 2026 |
| **Hora** | 21:35 – 23:00 |
| **Duración** | 1 h 25 min (4 turnos de unos 20 min) |
| **Pareja** | Seva y Juan Carlos |
| **Historia / issue / rama** | 027 "Creación rápida de tareas escribiendo", issue #48, rama `027-creacion-rapida` |
| **Objetivo** | Crear una tarea escribiendo una sola línea ("Preparar informe !alta #Trabajo"): `CreacionRapidaService`, campo en "Mis tareas" y vista previa en directo, con TDD (tests primero). |
| **Modalidad** | En remoto con Live Share de VS Code y llamada de voz. Ping-pong: primero se escribieron todos los tests en rojo y luego se fueron poniendo en verde. |

| Turno | Hora | Driver / Navigator | Qué se hizo | Problemas / decisiones |
|---|---|---|---|---|
| 1 | 21:35 – 21:55 | D: Seva · N: Juan Carlos | 8 tests en `CreacionRapidaServiceTest` a partir de las condiciones de satisfacción: línea completa, sin prioridad ni categoría, mayúsculas, categoría nueva, `_` como espacio, prioridad en medio, `!urgente` y línea sin título. | Lo que no sea una prioridad reconocida (`!urgente`) forma parte del título en vez de dar error, para no perder lo que escribe el usuario. |
| 2 | 21:55 – 22:10 | D: Juan Carlos · N: Seva | 4 tests en `CreacionRapidaWebTest`: el campo aparece con ayuda y vista previa, se crea la tarea, error si no hay título y otro usuario no puede crear en mi lista. Commit de los tests (en rojo). | Se suben los tests antes que el código para que quede claro en el historial que se trabajó con TDD. |
| 3 | 22:10 – 22:30 | D: Seva · N: Juan Carlos | `CreacionRapidaService.crearTareaRapida`: recorre la línea palabra a palabra y clasifica prioridad, categoría y título. Endpoint `POST /usuarios/{id}/tareas/rapida`. Los 12 tests en verde. Commit. | "#trabajo" creaba una categoría repetida si ya existía "Trabajo": se busca sin distinguir mayúsculas. Todo va en una transacción y el título se comprueba antes de tocar la base de datos, para no dejar nada a medias. |
| 4 | 22:30 – 23:00 | D: Juan Carlos · N: Seva | Vista previa en `creacion-rapida.js` con las etiquetas detectadas y sus colores. Ajuste de márgenes entre el campo y las cifras de "Mis tareas". Commit y PR. | La vista previa repite las reglas del servicio en JavaScript, así que se deja comentado en los dos sitios. Cada categoría nueva toma el siguiente color de la paleta. Con el campo vacío la vista previa ocupaba espacio; se arregla con `:empty`. |

- **Resultado:** commits `62f3e2d` (tests), `a135808` (creación rápida con vista previa) y `9599417` (separación en Mis tareas). 12 tests nuevos (8 de servicio y 4 web), todos en verde. PR #50 `027-creacion-rapida` → `develop`, mezclado esa misma noche.
- **Qué ha ido bien:** escribir todos los tests primero desde las condiciones de satisfacción hizo que la implementación fuera directa. Los casos raros (`!urgente`, mayúsculas, línea sin título) salieron al escribir los tests, no al probar a mano.
- **Qué ha costado / mejoraríamos:** duplicar las reglas en Java y en JavaScript puede hacer que dejen de coincidir con el tiempo. Además, era tarde y el último turno fue más lento. La próxima vez buscaríamos un horario mejor y añadiríamos un test que compare la vista previa con el resultado del servidor.

### Valoración personal

**Juan Carlos.** Lo que más me llevo es haber hecho el arrastrar y soltar del tablero sin librerías: con Seva probando en Firefox mientras yo escribía, el fallo de `setData` salió en minutos. De navigator vi cosas que programando no habría visto, como el 400 cuando falta el estado o lo de "#trabajo" y "Trabajo". Lo malo: la sesión de la creación rápida fue de noche y el último turno se nos hizo largo. Lo volvería a usar para juntar frontend y backend desde cero.

**David.** Con el ping-pong entendí de verdad el ciclo de TDD: Juan escribía el test en rojo y yo solo tenía que hacerlo pasar. Como navigator pillé el empate de fechas al ordenar y el comentario que no se borraba por la cascada de JPA. Me costó aguantar la concentración casi dos horas, y al principio perdimos tiempo discutiendo nombres de tests. Lo usaría en servicios con muchas validaciones.

**Juan Vicente.** Programando solo no me habría planteado qué pasa con los comentarios de alguien a quien expulsan del equipo; salió hablando con David. De navigator me gustó proponer casos límite, como el de 500 caracteres exactos, y de driver agradecí tener otra cabeza cuando el test de orden fallaba a veces. Sin temporizador los turnos se alargan sin darte cuenta. Lo usaría para las partes delicadas de la base de datos.

**Seva.** Hice una sesión presencial y otra en remoto con Live Share, y las dos funcionaron porque teníamos claras las condiciones de satisfacción antes de empezar. Escribir entre los dos los 12 tests en rojo antes de tocar el código me dio mucha seguridad, y de navigator me tocó probar el tablero en otro navegador mientras Juan Carlos programaba. Lo que no me convence es haber repetido en JavaScript las reglas de la creación rápida: a la larga pueden dejar de coincidir. Lo repetiría para empezar historias nuevas.

---

## 5. Retrospectiva del sprint

| | |
|---|---|
| **Fecha** | Miércoles, 9 de diciembre de 2026 (al cierre del sprint) |
| **Duración** | 45 minutos |
| **Participantes** | Juan Carlos Ponce de León, Vsevolod Nakonechnikov, David Mateo Iglesias y Juan Vicente Esclapez |

### Qué ha funcionado bien

- **Estimación y división de historias.** Partir las historias grandes en historias de 1 y 2 puntos con planning poker ha permitido mantener un flujo constante de pull requests pequeños y fáciles de revisar.
- **TDD y calidad del código.** Escribir los tests a partir de las condiciones de satisfacción antes de implementar ha reducido los fallos al integrar en `develop` y ha mantenido la batería de GitHub Actions siempre fiable.
- **Revisión cruzada y pruebas manuales.** Pasar las tarjetas por *En prueba* para que otro compañero verificase las condiciones en PostgreSQL ha ayudado a detectar detalles visuales y de permisos antes de darlas por terminadas.
- **Pair programming.** La modalidad ping-pong ha sido muy efectiva para cubrir casos límite desde el principio y repartir el conocimiento del código entre los miembros del equipo.

### Qué hay que mejorar

- **Gestión de las historias al final del sprint.** Algunas historias (023, 024 y 030) se quedaron en marcha o en el backlog demasiado cerca de la fecha de cierre, acumulando trabajo pendiente para el último día.
- **Tests del frontend.** La lógica en JavaScript (el tablero Kanban o la vista previa de la creación rápida) se probó solo a mano y duplica reglas que ya existían en el servidor.
- **Planificación de las sesiones en pareja.** Algunas sesiones se hicieron por la noche, con menos energía y sin un temporizador estricto para los cambios de rol.

### Lecciones aprendidas

- Limitar el trabajo en curso: no empezar una historia nueva hasta tener la anterior en *En prueba*, para no acumular historias al final.
- Listar los tests a partir de las condiciones de satisfacción antes de empezar cada sesión de pair programming, y cambiar de rol con temporizador.
- No duplicar en JavaScript reglas que ya están en el servidor y, si no queda otra, apuntar una lista de pruebas manuales en varios navegadores.

---

## 6. Release 1.4.0 y migración de la base de datos

### 6.1 Rama de release

Con todas las historias integradas en `develop`, se creó la rama `release-1.4.0`. En ella:

- se cambió la versión a `1.4.0` en `pom.xml` y se puso la fecha de publicación en la página *Acerca de*;
- se generó el esquema de datos de la nueva versión ([`sql/schema-1.4.0.sql`](../sql/schema-1.4.0.sql)), lanzando la aplicación con el perfil `postgres` sobre una base de datos vacía y volcándola con `pg_dump -s`;
- se pasó toda la batería de tests con H2 y con PostgreSQL: 478 tests, sin fallos;
- se añadieron las copias de seguridad de producción.

Siguiendo GitFlow, la rama se integra mediante pull request en `main`, donde se publica la release `v1.4.0`, y también en `develop`.

### 6.2 Script de migración

El script [`sql/schema-1.3.0-1.4.0.sql`](../sql/schema-1.3.0-1.4.0.sql) se fue completando con cada historia que cambiaba el modelo:

| Tabla | Cambios |
|---|---|
| `usuarios` | Bloqueo (`bloqueado`), foto de perfil (`foto`, `foto_tipo`) y configuración del pomodoro (`pomodoro_trabajo`, `pomodoro_descanso`, `pomodoro_descanso_largo`, `pomodoro_ciclos`) |
| `tareas` | Equipo, responsable, estado, prioridad, destacada, categoría, fecha límite, aviso descartado y número de pomodoros |
| `equipos` | Responsable del equipo (`responsable_id`) |
| `categorias` | Tabla nueva |
| `comentarios` | Tabla nueva, con la fecha de edición (`fecha_edicion`) |

Las columnas obligatorias llevan un valor por defecto para que los datos existentes sigan siendo válidos: por ejemplo, las tareas antiguas quedan como pendientes y con prioridad media.

Se comparó el esquema de la 1.4.0 con el que resulta de aplicar el script a una copia de producción. Coinciden en tablas, columnas, tipos y claves; solo se diferencian en esos valores por defecto.

### 6.3 Actualización de producción

Se hizo el 13 de diciembre de 2026 sobre el contenedor `db-equipo`:

1. **Copia de seguridad antes de migrar:** [`sql/backup13122026-antes.sql`](../sql/backup13122026-antes.sql).
2. **Ensayo:** se restauró esa copia en un contenedor temporal, se aplicó el script y se arrancó la aplicación 1.4.0 con el perfil `postgres-prod`.
3. **Migración de producción**, en una sola transacción para que no quedara a medias si algo fallaba:

   ```
   psql -1 -v ON_ERROR_STOP=1 -U mads -d mads < sql/schema-1.3.0-1.4.0.sql
   ```

4. **Despliegue** de la imagen [`david2179/mads-todolist-equipo11:1.4.0`](https://hub.docker.com/r/david2179/mads-todolist-equipo11):

   ```
   docker run -d --name app-equipo --network network-equipo -p 8080:8080 david2179/mads-todolist-equipo11:1.4.0 --spring.profiles.active=postgres-prod --POSTGRES_HOST=postgres
   ```

   La aplicación arrancó con `ddl-auto=validate`, lo que confirma que la base de datos migrada coincide con las entidades.

5. **Prueba con datos nuevos:** se asignó un responsable a un equipo que no lo tenía, se creó otro equipo, una tarea de equipo con fecha límite, un comentario que después se editó, y una tarea con prioridad y categoría mediante la creación rápida.
6. **Copia de seguridad después de las pruebas:** [`sql/backup13122026-despues.sql`](../sql/backup13122026-despues.sql). Se comprobó que se restaura correctamente.

| Registros | Antes | Después |
|---|---|---|
| Usuarios | 4 | 4 |
| Equipos | 2 | 3 |
| Miembros de equipos | 2 | 4 |
| Tareas | 3 | 6 |
| Categorías | – | 1 |
| Comentarios | – | 1 |

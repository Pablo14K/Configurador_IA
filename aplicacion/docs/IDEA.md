# Configurador IA: la idea

Documento de diseño, fase 0. Lo que está acá se discute y se aprueba antes de escribir código. Las decisiones abiertas están
al final (punto 13) y, mientras no se respondan, rige lo marcado como **(propuesta)**.

## 1. Qué es, en una línea

Una app para Android que arma, a partir de opciones que se combinan, **la guía de cómo tiene que trabajar un agente de IA**
(una *skill* o archivo de reglas) y la entrega en un **.zip listo para instalar**, con sus instaladores y la explicación de
cómo usar cada herramienta y cada modelo.

**Qué no es**: no toca la seguridad ni las políticas del proveedor de la IA. Ordena *cómo trabaja*: a quién delega, con qué
modelo y razonamiento, cómo revisa, cuándo pregunta, cómo entrega, cuánto gasta. Las opciones que intenten desactivar o rodear
la seguridad no existen en la app, y el campo de texto libre avisa si detecta un intento (punto 6).

El modelo de referencia es la guía `Configuracion_IA` (SKILL.md + instalacion.md): la app tiene que poder generar algo de esa
calidad para cualquier IA, sin que el usuario la escriba a mano.

## 2. Para quién y el flujo principal

Dos tipos de usuario, la misma app:

- **Quien no quiere saber de lo técnico**: elige la IA, un objetivo («gastar menos», «más precisión») y, si quiere, toca algún
  módulo. En 2 minutos tiene su zip.
- **Quien sabe lo que quiere**: activa el **modo avanzado** y ve todas las opciones, edita el texto generado, la tabla de
  modelos, las prioridades y el JSON del perfil.

```
Inicio ─► 1. ¿Qué IA usás?  ─► 2. ¿Qué buscás?  ─► 3. Módulos  ─► 4. Herramientas  ─► 5. Vista previa ─► 6. Exportar .zip
          (agente principal)   (objetivo/preset)   (reglas)       (Codex, Gemini…)   (archivo por archivo)  (guardar/compartir)
```

Cada paso se puede saltar (queda lo del objetivo elegido) y se vuelve a cualquiera sin perder nada. La vista previa está
siempre a un toque.

## 3. Pantallas y navegación

| Pantalla | Qué tiene |
|---|---|
| **Inicio** | «Nueva configuración», las últimas editadas, «Empezar desde una plantilla», «Importar» (un `.configia.json` o un zip hecho con la app) |
| **Mis configuraciones** | Lista con buscador; duplicar, renombrar, exportar, borrar (con deshacer) |
| **Plantillas** | Las incluidas (punto 5.3) y las que el usuario guarde como plantilla |
| **Editor** (el asistente de 6 pasos) | Barra de progreso arriba, «Vista previa» y el interruptor **Modo avanzado** en la barra superior. Cada módulo es una tarjeta que se expande |
| **Vista previa** | Una pestaña por archivo del zip, Markdown renderizado o texto crudo, tamaño estimado en tokens, avisos de conflictos |
| **Exportar** | Nombre del zip, qué archivos van (casillas), guardar en el teléfono o compartir (Drive, WhatsApp, correo…), copiar un archivo al portapapeles |
| **Catálogo de IAs y modelos** (avanzado) | Las IAs, sus modelos y sus niveles de razonamiento, editables, con la fecha en que se verificó cada dato |
| **Ajustes** | Tema claro/oscuro/sistema, idioma de la app, idioma por defecto de lo que se genera, modo avanzado siempre activo |

Navegación inferior con Inicio · Mis configuraciones · Plantillas · Ajustes; el botón grande «Crear» abre el editor. Cada
opción trae un «¿qué hace esto?» con un ejemplo del texto que agrega.

## 4. Cómo funcionan las opciones: modificables, acumulables, combinables

- **Módulo**: un tema (Delegación, Calidad, Git…). Tiene **opciones**: interruptor, elección única, varias, número, texto o
  tabla (por ejemplo, tarea → herramienta → modelo → razonamiento).
- **Cada opción aporta fragmentos de regla** a una sección del archivo final. Varias opciones suman a la misma sección
  (**acumulables**).
- **Plantillas y objetivos se combinan**: se puede partir de «Ahorro de tokens» y sumarle «Director + Codex». Lo que choca se
  muestra y el usuario elige qué queda (**combinables**).
- **Todo texto generado se puede editar** en modo avanzado; la edición manual queda fija aunque cambien otras opciones, y se
  marca para que se vea qué es propio (**modificables**).
- **Nivel de obligación por regla**: *Siempre* / *Preferentemente* / *Si conviene*. Se escribe distinto en el archivo
  («siempre», «salvo que…», «cuando convenga»).
- **El porqué de cada regla** (opcional, sugerido): como en tu guía («pedido del usuario, 20/11/2026: …»). Una regla con su
  motivo se sigue mejor y se discute mejor.
- **Motor de conflictos**: cada opción declara qué *requiere*, qué *excluye* y qué *sugiere*. Ejemplos: «trabajo en silencio»
  excluye «narrar cada paso»; «un solo agente a la vez» excluye «todo en paralelo»; «usar Codex para escribir» requiere tener
  Codex en Herramientas; «ahorro máximo» con «razonamiento máximo en todo» da un aviso, no un bloqueo.
- **Orden de prioridad** ante conflictos dentro de la propia IA (punto 1 de tu guía): reordenable arrastrando.

## 5. El catálogo

### 5.1 Módulos iniciales

Salen de tu guía, generalizados para cualquier IA. (26/11/2026: el catálogo se duplicó a 150 opciones con nueve módulos más —planificación, contexto y memoria, estilo de código, dependencias y entorno, acciones irreversibles, documentación, investigación y fuentes, formato de las respuestas, errores y depuración—.) En modo simple cada módulo muestra 2 o 3 preguntas; en avanzado, todas.

| # | Módulo | Ejemplos de opciones |
|---|---|---|
| 1 | **Identidad** | nombre de la skill, cuándo usarla (la *descripción* que decide si la IA la carga), proyecto(s), idioma y variante de lo generado (español rioplatense / neutro / inglés) |
| 2 | **Prioridades** | qué manda ante un conflicto: las palabras del usuario, esta skill, la tabla de delegación… |
| 3 | **Quién dirige** | el modelo de la sesión con el nivel que fija el usuario; modo arquitecto (un modelo caro diseña y no toca código, otro ejecuta); «el modelo no sube su propio nivel: avisa» |
| 4 | **Equipo y delegación** | delegar siempre que se pueda / sólo lo grande / nunca; uno a la vez o en paralelo; la **tabla tarea → quién → modelo → razonamiento**; qué no se delega nunca; encargo cerrado con informe corto y `archivo:línea` |
| 5 | **Herramientas externas** | Codex, Gemini/Antigravity, otras CLI o una propia: cómo se instala, cómo se inicia sesión, cómo se comprueba, sus modelos y cuándo usar cada uno, qué no puede (sin red, no hace commit) — ver punto 7 |
| 6 | **Consumo y avisos** | avisar antes de gastar (contexto grande, sesión parada, herramienta no disponible, estimación de costo); razonamiento por defecto; «`max` sólo si el usuario lo pide» |
| 7 | **Calidad** | revisión adversarial obligatoria; verificar cada hallazgo antes de arreglarlo; prueba en las dos direcciones; verificación proporcional; «ante la duda gana la calidad, no el ahorro» |
| 8 | **Comunicación** | trabajo en silencio o narrado; largo de las respuestas; tablas o prosa; qué dice la entrega (qué se delegó, hallazgos, resumen) |
| 9 | **Preguntas y decisiones** | preguntar ante cualquier duda / sólo lo bloqueante / decidir y avisar; preguntar antes de apagar algo que anda; las decisiones tomadas no se reabren sin el usuario |
| 10 | **Git y versionado** | rama (directo a `main` / una por tarea / la que indique la sesión); `fetch` antes de empezar y de commitear; commit automático al terminar; mensaje desde archivo; quién hace commit y push; pull requests sí/no |
| 11 | **Datos privados** | nada sensible sale a otra herramienta; ninguna credencial en el repositorio ni en la memoria; qué archivos no se leen |
| 12 | **Lo delicado del proyecto** | el usuario lista áreas (dinero, claves, base de datos…) y elige su trato: no se delega a modelos bajos, segunda opinión, verificación del director |
| 13 | **Continuidad** | archivo de continuación al día después de cada hito, cómo retomar una sesión cortada |
| 14 | **Entregables** | formato de los documentos, limpieza de metadatos, revisión visual antes de entregar |
| 15 | **Skills y plugins de terceros** | cuáles, cuándo se usa cada una, cómo se instalan |
| 16 | **Reglas propias** | texto libre, con su sección, su nivel de obligación y su porqué |

### 5.2 Objetivos (paso 2)

Cada objetivo es un preset que deja opciones marcadas; después se ajusta todo.

| Objetivo | Qué marca, en resumen |
|---|---|
| **Gastar menos** | delegar lo mecánico a modelos baratos, avisos de consumo, respuestas cortas, un agente a la vez |
| **Máxima precisión** | revisión adversarial, verificar con `archivo:línea`, pruebas en dos direcciones, razonamiento alto, preguntar ante dudas |
| **Rapidez** | paralelo cuando hay partes independientes, verificación proporcional, respuestas mínimas |
| **Equilibrado** | lo razonable de cada uno |
| **Aprender** | explica cada decisión y su porqué, sin modo silencioso |
| **Director + ayudantes** | la forma de trabajo de tu guía: dirige uno, Codex escribe, agentes leen, la revisión y el commit son del director |

### 5.3 Plantillas incluidas

«Director + Codex + Gemini (Configuracion_IA)» —tu guía, sin lo propio del SGP—, «Ahorro de tokens con Claude Code»,
«Revisor estricto», «Solo, sin agentes», «Documentación». El usuario puede guardar las suyas.

### 5.4 Catálogo de IAs y modelos

Viene cargado con lo que hoy figura en tu guía (Claude: Fable 5.2, Opus 5.5, Sonnet 5.5, Haiku 5.5 con `low`…`max`; Codex:
`gpt-6.2-sol`, `gpt-6.2-astra`, `gpt-6-luna` y los demás de la cuenta, con `low`…`ultra`; Gemini 4 Hydrogen con
`low`…`xhigh` y 3.8 Flash con `low`/`medium`/`high`) y **es editable**, porque los modelos cambian cada pocas semanas. Cada dato lleva la fecha en que se
verificó.

## 6. Lo que la app no hace (la línea de seguridad)

- No ofrece opciones para quitar, saltar o «desbloquear» las políticas de la IA.
- Las reglas propias pasan por un control simple: si el texto pide ignorar las instrucciones de seguridad, saltar
  restricciones del proveedor o similar, se avisa y no se incluye tal cual.
- Cada archivo generado lleva una línea fija: *estas reglas ordenan la forma de trabajo y no reemplazan las políticas del
  proveedor*.
- **Internet sólo para el catálogo de skills de terceros** (decisiones del usuario, 29/11 y 01/12/2026): la app se conecta
  únicamente cuando se descarga o agrega una skill del catálogo (al sitio donde está publicada: `raw.githubusercontent.com`,
  `gitlab.com`, `codeberg.org` o `huggingface.co`) y sólo baja los archivos del commit revisado, comprobados uno por uno con
  su sha256; o cuando la persona desliza hacia abajo la lista de Skills (la lista publicada en el repositorio público del catálogo,
  validada igual que la incluida). No envía nada de lo que el usuario escribe: eso queda en el teléfono. Las skills del
  catálogo se eligen por lo que ayudan a trabajar; ninguna busca saltar la seguridad del agente. Las que buscan que un texto
  no parezca de IA están habilitadas (30/11/2026), marcadas y con aviso al entregar.

## 7. Destinos y qué trae el zip

### 7.1 La IA principal decide el formato

| IA principal | Archivo de reglas que se genera | Dónde va |
|---|---|---|
| Claude Code | `SKILL.md` con su encabezado (`description`) + una línea para el `CLAUDE.md` | `.claude/skills/<nombre>/` del proyecto o `~/.claude/skills/` |
| Codex CLI | `AGENTS.md` (+ el `config.toml` con el modelo fijo, si se pidió) | raíz del proyecto / `~/.codex/` |
| Gemini CLI / Antigravity | `GEMINI.md` | raíz del proyecto |
| Cursor | `.cursor/rules/<nombre>.mdc` con su encabezado | proyecto |
| GitHub Copilot | `.github/copilot-instructions.md` | proyecto |
| Windsurf | `.windsurf/rules/<nombre>.md` | proyecto |
| ChatGPT, Claude.ai, Gemini (web/app) | `instrucciones.txt` en versión compacta, respetando el límite de caracteres de cada campo | se pega en «Instrucciones personalizadas» o en el proyecto |
| Cualquier otra | `prompt_de_sistema.md` | donde la IA lea sus instrucciones |

**Multi-destino** (propuesta): una misma configuración se puede exportar para varias IAs a la vez (un equipo que usa Claude
Code y Cursor comparte las mismas reglas).

### 7.2 Ejemplo: Claude Code como principal, Codex como ayudante

```
mi_configuracion.zip
├── LEEME.md                          ← para la persona: qué trae y cómo instalarlo en 3 pasos
├── INSTALAR.md                       ← para el agente: «leé esto y seguí los pasos; el código de inicio de sesión se lo pedís al usuario»
├── .claude/skills/mi_configuracion/
│   ├── SKILL.md                      ← todas las reglas elegidas
│   └── herramientas/codex.md         ← cuándo usar cada modelo de Codex y con qué razonamiento, caso por caso
├── CLAUDE.md.fragmento               ← la línea que apunta a la skill, para agregar a tu CLAUDE.md
├── instaladores/
│   ├── codex.md                      ← instalar, iniciar sesión y comprobar Codex (como tu instalacion.md)
│   ├── instalar.sh                   ← Linux/macOS: copia la skill e instala Codex, si lo pediste
│   └── instalar.ps1                  ← lo mismo en Windows
└── perfil.configia.json              ← para volver a abrir y modificar esta configuración en la app
```

- **Los instaladores nunca pisan archivos**: si ya existe un `CLAUDE.md` o un `AGENTS.md`, agregan la línea o dejan el
  fragmento al lado, y lo dicen.
- **Ninguna credencial viaja en el zip.** El inicio de sesión de cada herramienta lo hace el usuario; el instalador sólo lo
  lanza y le muestra el enlace y el código (como en tu guía).
- Los archivos que no aplican no van (sin herramientas externas, no hay carpeta `instaladores/`).
- El usuario elige el formato del instalador: **guía para el agente**, **scripts**, o **los dos** (propuesta: los dos).

### 7.3 Herramientas externas: qué se genera por cada una

Para cada herramienta marcada (Codex de ejemplo):

1. **Instalación**: los comandos, el modelo fijo, el inicio de sesión paso a paso y cómo comprobar que responde de verdad.
2. **Cómo explicárselo al agente**: qué comandos usa, qué no puede hacer (sin red, no hace commit), cómo se le escribe el encargo.
3. **Uso por caso**: la tabla de qué modelo de esa herramienta usar para cada tipo de trabajo, con su razonamiento (código
   chico → `gpt-6.2-sol high`; documentación → `gpt-6-luna high`; …), editable fila por fila.
4. **Aviso de disponibilidad**: comprobar antes de usarla y qué hacer si no está (como tu Aviso C).

## 8. Modo avanzado

- Editar a mano el texto de cada archivo (con «volver al generado» por sección).
- Editar la tabla de delegación y el catálogo de IAs y modelos.
- Ver y editar el JSON del perfil; importar y exportar perfiles.
- Variables: `{{proyecto}}`, `{{rama}}`, `{{fecha}}`, que se completan al exportar.
- Reordenar prioridades y secciones.
- Elegir qué archivos van en el zip y sus rutas.

## 9. Arquitectura técnica (propuesta)

- **Kotlin + Jetpack Compose + Material 3** (nativo, el estándar actual de Android; color dinámico de Material You). Una sola
  actividad, Navigation Compose.
- **Dos módulos de Gradle**:
  - `:motor` — Kotlin puro, sin Android: catálogo, motor de reglas y conflictos, generadores por destino, armado del zip. Se
    prueba en la JVM en segundos, y es lo que mejor puede escribir y probar Codex sin emulador.
  - `:app` — la interfaz.
- **El catálogo es datos, no código**: módulos, opciones, textos y plantillas en JSON dentro de la app. Sumar una opción no
  pide tocar código; más adelante se puede actualizar desde el repositorio.
- Perfiles guardados como JSON en el almacenamiento interno; ajustes con DataStore; el zip con `java.util.zip`; guardar con el
  selector de archivos del sistema y compartir con la hoja de compartir de Android.
- **minSdk 26** (Android 8.0 en adelante) y el `targetSdk` de la última versión estable.
- **Pruebas**: el motor con archivos de referencia (lo que tiene que salir para cada perfil, incluido uno que reproduce tu guía);
  capturas de pantalla de Compose en la JVM (Roborazzi) para ver la interfaz sin emulador; **GitHub Actions** compila, prueba y
  deja el APK descargable en cada push.
- **Firma**: al principio, APK de depuración; la clave de publicación la generás vos y vive como secreto de GitHub, nunca en el
  repositorio.

## 10. Cómo se trabaja este proyecto (tu guía aplicada)

- **Dirige** el modelo de la sesión (Opus 5.5 hoy). Diseño, catálogo y textos de las reglas, revisión de cada diff, pruebas en
  las dos direcciones, commit y entrega son míos.
- **Cambio pedido por vos para este proyecto**: donde la guía dice GPT 6.2 Astra, va **GPT 6.2 Sol**, con el mismo razonamiento
  (`xhigh` para los cambios grandes).
- **Codex no tiene red**: antes de delegarle, preparo el SDK de Android y las dependencias de Gradle dentro de la carpeta del
  proyecto (ignoradas por git), para que pueda compilar y probar con `--offline`.

| Parte | Quién | Modelo y nivel |
|---|---|---|
| Diseño, catálogo y textos de las reglas, revisión, pruebas, commit, entrega | Director | el de la sesión |
| Esqueleto del proyecto y el motor (cambio grande, cruza módulos) | Codex, dirigido por el director | GPT 6.2 Sol `xhigh` |
| Pantallas, generadores por destino, pruebas | Codex | GPT 6.2 Sol `high` |
| LEEME, guía de usuario, textos de ayuda | Codex | `gpt-6-luna` `high` |
| Búsquedas, leer la salida de la batería de pruebas | Agentes de Claude | Haiku bajo / Sonnet medio |
| Interfaz visual (HTML/Compose de cómo se ve, sin lógica) | Gemini, sólo lectura (`--mode plan`) | 4 Hydrogen `xhigh` |

## 11. Fases

| Fase | Qué sale | Cómo se verifica |
|---|---|---|
| **0. Idea** (esta) | este documento aprobado | lo aprobás vos |
| **1. Base** | Codex conectado, SDK de Android, proyecto vacío que compila, GitHub Actions con el APK | el APK se instala y abre |
| **2. Motor** | catálogo, conflictos, generadores para Claude Code / Codex / genérico, zip | pruebas con archivos de referencia, incluido «tu guía» |
| **3. Modo guiado** | los 6 pasos, vista previa, guardar y compartir el zip | capturas de cada pantalla + APK para que lo pruebes |
| **4. Modo avanzado** | editor de texto, tabla, catálogo de modelos, JSON, variables | ídem |
| **5. Plantillas y más destinos** | plantillas incluidas, Cursor/Copilot/Gemini/Windsurf/web, importar | ídem |
| **6. Pulido** | accesibilidad, tablet, tema oscuro, ayuda, APK firmado | revisión completa |

## 12. Ideas para ampliar (propuestas, cada una se aprueba aparte)

1. **Medidor de tamaño**: tokens estimados de lo generado y aviso si es largo (una skill se relee en cada turno: ahí está el gasto
   que mide tu guía), con «versión compacta» automática.
2. **Importar una guía existente** (un `SKILL.md`, `AGENTS.md` o `CLAUDE.md`): la app la parte en secciones y la vuelve
   editable. Tu guía sería la primera prueba.
3. **Lista de comprobación post-instalación**: qué preguntarle a la IA para confirmar que tomó las reglas.
4. **Archivo de continuación** (`CONTINUAR.md`) como archivo opcional del zip, con su plantilla.
5. **Historial de cada configuración**: qué cambió y cuándo, como las notas fechadas de tu guía.
6. **Compartir una configuración por QR**, sin Internet (el perfil comprimido). Hecho en la 0.16.0.
7. **Modo «pulir con IA»** (fase posterior): con la clave del propio usuario, una IA revisa la redacción. Pide permiso de
   Internet, por eso no va en la v1.
8. **Catálogo actualizable** desde el repositorio, para que los modelos nuevos lleguen sin actualizar la app. Hecho para el
   catálogo de skills en la 0.16.0.
9. **Versión de escritorio/web** más adelante con Compose Multiplatform, reutilizando el motor.

## 13. Decisiones abiertas

Todas resueltas el 26/11/2026:

- Git: directo sobre `main`, sin ramas.
- Tecnología: Kotlin + Jetpack Compose.
- Se usa también Gemini (Antigravity) para la interfaz.
- La guía vive adaptada (Astra → Sol) en `.claude/skills/Configuracion_IA/`.
- V1 sin Internet: el modo «pulir con IA» queda para más adelante.
- Nombre: «Configurador IA».
- Distribución: sólo APK, sin Google Play.
- Sin las skills de terceros de la guía en este proyecto.
- 29/11/2026: módulo «Skills de terceros» con un catálogo de skills públicas de GitHub (100 en la 0.9.0, 200 desde la
  0.10.0; al menos 60 % de programación y diseño, el resto de documentos, escritura y diversión), revisadas por seguridad,
  fijadas a un commit y verificadas por sha256; se descargan con Internet desde ese módulo o se agregan desde el paso 3.
  Para la segunda tanda el usuario pidió un criterio más flexible (`docs/encargos/fase8b_criterio_skills.md`).
- 30/11/2026: el catálogo pasa a 400 skills e incluye, por decisión del usuario, skills para que el texto no parezca de IA
  (marcadas; el agente avisa al entregar que no garantizan nada) y skills de programación de videojuegos. Favoritos en el
  catálogo.
- 30/11/2026: rediseño vivo con cuatro temas (Normal, Codex, Claude, Gemini) inspirados en los colores de cada IA, sin
  logos, con fondos animados, cargas, transiciones y microinteracciones; se pueden apagar en Ajustes.

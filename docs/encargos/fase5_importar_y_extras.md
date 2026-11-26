# Encargo: importar una guía existente y extras del zip (fase 5)

Leé antes: `docs/IDEA.md` (puntos 7 y 12), `CLAUDE.md`, el motor (`Motor.kt`, `modelo/`, `reglas/Avisos.kt`,
`reglas/RevisionPerfil.kt`, `seguridad/ControlSeguridad.kt`, `generadores/*`), el catálogo
(`motor/src/main/resources/catalogo/catalogo.json`) y en la app `ui/PantallaInicio.kt`, `ui/PantallaBiblioteca.kt`,
`estado/BibliotecaViewModel.kt`, `datos/ArchivosPerfil.kt`, `datos/RepositorioPerfiles.kt`.

## Qué podés tocar y qué no

- **Podés**: `motor/src/main/kotlin/ia/configurador/motor/importacion/**` (nuevo), `Motor.kt` (sólo para agregar
  `importarGuia`), `generadores/**`, en el catálogo **sólo** `plantillas`, `motor/src/test/**`; en la app **sólo**
  `ui/PantallaInicio.kt`, `ui/PantallaBiblioteca.kt`, `estado/BibliotecaViewModel.kt`, `datos/ArchivosPerfil.kt`,
  `datos/RepositorioPerfiles.kt` y pruebas nuevas en `app/src/test/` (no modifiques `CapturasTest.kt` ni
  `EditorViewModelTest.kt`: si querés capturas, en un archivo nuevo `CapturasImportacionTest.kt`).
- **No toques**: `modelo/`, el resto de la app (otro escribe en paralelo el editor, Ajustes y `ConfiguradorApp`),
  `docs/`, `gradle/`, los `build.gradle.kts`. **No hagas commit.**

## 1. Importar una guía existente (motor)

`importacion/ImportadorGuia.kt` y `Motor.importarGuia(c: Catalogo, texto: String, nombreArchivo: String, id: String,
fecha: String): ResultadoImportacion(perfil: Perfil, avisos: List<Aviso>, resumen: ResumenImportacion)`.

- Acepta Markdown de `SKILL.md`, `AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `.mdc` de Cursor, `copilot-instructions.md`, reglas
  de Windsurf y texto plano. El destino principal se deduce del nombre (`SKILL.md` → `claude-code`, `AGENTS.md` → `codex`,
  `GEMINI.md` → `gemini`, `.mdc` → `cursor`, `copilot-instructions.md` → `copilot`, carpeta `.windsurf` → `windsurf`, el
  resto → `generico`).
- Encabezado YAML (`---`): `name` → nombre, `description` → descripción; el resto se ignora. Si no hay `name`, el primer
  `# Título`.
- Cada `##`/`###` es una sección: se asocia a la sección del catálogo de título más parecido (normalizando tildes,
  mayúsculas y números de la numeración «1.»), o por palabras clave (git, commit → `git`; prueba, revisión → `calidad`;
  delegar, agente → `delegacion`; token, consumo → `consumo`; …); si no hay ninguna, `propias`.
- Cada viñeta, o cada párrafo si no hay viñetas, es una `ReglaPropia` de esa sección. Obligación por el prefijo
  («Siempre:», «Nunca», «Preferentemente:», «Cuando convenga:», «MUST/SHOULD/MAY», «debe/conviene/puede»; sin prefijo →
  SIEMPRE). «*Por qué: …*» al final → `porque`. Se quitan los prefijos y el Markdown sobrante (negritas del prefijo).
- Una tabla con encabezados parecidos a «Situación | Quién | Modelo | Razonamiento» → filas de `delegacion`. Otras tablas
  y bloques de código no se convierten: aviso INFORMACION que dice cuántos y en qué sección quedaron afuera y por qué
  («la app guarda reglas, no tablas ni código; si los necesitas, edita la sección a mano»).
- **Toda regla pasa por el control de seguridad**: las marcadas no se importan y dejan su aviso estructurado (SEGURIDAD,
  con el fragmento). Límite de 400 reglas (aviso si se recorta).
- `ResumenImportacion`: cuántas reglas por sección, cuántas filas de delegación, qué quedó afuera.
- Prueba con la guía real del usuario, leyéndola desde el repositorio (`../.claude/skills/Configuracion_IA/SKILL.md`
  relativo a `motor/`): importa sin fallar, asocia varias secciones del catálogo (no todo a `propias`), trae la tabla de
  delegación, y lista lo que no pasó el control (si algo de la guía real se marca, es un falso positivo: informalo en la
  respuesta, no cambies `ControlSeguridad`). Pruebas chicas con textos sintéticos para cada regla de arriba.

## 2. Extras del zip (generadores)

- **Plantilla de `CONTINUAR.md`**: si la opción `continuidad.archivo_continuacion` está activa, el zip trae en la ruta que
  eligió la persona (su `{{valor}}`, por defecto `CONTINUAR.md`) una plantilla con las secciones «Qué es y dónde se
  trabaja», «Cómo retomar», «Decisiones tomadas (no se reabren sin el usuario)», «Estado de cada tanda», «Lo que falta,
  en orden», «Qué no hacer». Se copia como el resto (los scripts nunca pisan) y `LEEME.md` la lista.
- **Comprobar que la IA tomó las reglas**: en `LEEME.md`, además de la pregunta general, entre 3 y 6 preguntas concretas
  según los módulos que tengan reglas activas (por ejemplo, git → «¿En qué rama trabajas y cuándo haces commit?»;
  delegación → «¿Qué tareas delegas y a quién?»; una herramienta → «¿Qué modelo de Codex usas para un cambio grande?»;
  irreversibles → «¿Qué haces antes de borrar un archivo?»), con lo que debería responder si tomó las reglas.

## 3. Tres plantillas más (catálogo, sólo `plantillas`)

`aprender_con_ia` (explica cada decisión, didáctico, preguntas ante dudas, respuestas detalladas), `investigacion_con_fuentes`
(módulo de investigación, fuentes oficiales con enlace y fecha, separar hechos de supuestos; Gemini opcional como
herramienta de investigación) y `codigo_prolijo` (estilo de código, errores y depuración, acciones irreversibles, revisión
y pruebas). Cada una **sin conflictos** y con su archivo de reglas principal **por debajo de 6.000 tokens** (hay una
prueba, `MuestrasTest`).

## 4. App

- **Inicio → Importar** acepta también `.md`, `.mdc` y `.txt` (además de `.configia.json` y zip): llama a
  `Motor.importarGuia`, muestra un resumen antes de guardar (cuántas reglas y a qué secciones, la tabla de delegación,
  y qué se dejó afuera con su porqué y cómo arreglarlo) y, al confirmar, guarda el perfil nuevo y lo abre en el editor.
- **Copia de todas las configuraciones** (resuelve la copia de seguridad sin que nada salga del teléfono): en
  Guardadas, un menú con «Exportar todas» (un zip con `configuraciones/<nombre>.configia.json` y un `LEEME.txt` de una
  línea, por el selector del sistema) e «Importar copia» (lee ese zip con los mismos límites que la importación actual;
  ids repetidos → nuevos; al final un resumen: cuántas se importaron y cuáles no, con su motivo).

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` como antes y releé cada archivo. Las
  pruebas las corre el director.
- Todo en español; textos para la persona de tú; avisos estructurados (`Aviso` con qué, por qué y cómo). Nada sensible en
  `Log`.

## Qué responder

Los archivos que cambiaste, el resultado de importar la guía real (secciones asociadas, reglas, lo que quedó afuera) y
los tokens estimados de las plantillas nuevas.

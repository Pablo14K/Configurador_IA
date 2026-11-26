# Encargo: subir skills de terceros como archivo (pedido del usuario)

Pedido del usuario, con captura del módulo «Skills y plugins de terceros»: «En ese apartado de skills de terceros puedes
permitir que la persona suba archivos (por si tenía sus skills en un zip o en algún tipo de archivo), pero seguirá
disponible la colocación en txt». Hoy sólo existe el campo de texto `terceros.lista` (opción avanzada).

Leé antes: `modelo/Perfil.kt` (**`Perfil.skillsTerceros` y `SkillTercero`, escritos por el director para esto**),
`Motor.kt`, `importacion/*`, `seguridad/ControlSeguridad.kt`, `reglas/Avisos.kt`, `reglas/Resolutor.kt`,
`generadores/*` (`Archivos.kt`, `Exportador.kt`, `Guias.kt`, `ScriptsInstalacion.kt`, `ExtrasZip.kt`),
`empaquetado/Empaquetador.kt`; en la app `datos/*` (`ArchivosPerfil.kt`, `RepositorioPerfiles.kt`), `estado/*`
(`EditorViewModel.kt`, `BibliotecaViewModel.kt`), `ui/editor/PasoModulos.kt`, `ui/PantallaBiblioteca.kt`,
`ui/PantallaInicio.kt`, `ConfiguradorApp.kt` y `ui/componentes/*`.

## Qué podés tocar

`motor/src/main/kotlin/**` salvo `modelo/`; `motor/src/test/**`; `app/src/main/**`; `app/src/test/**`. **No toques**
`modelo/`, el catálogo, `docs/`, `gradle/` ni los `build.gradle.kts`. **No hagas commit.**

## 1. Motor: leer el archivo subido

`importacion/LectorSkills.kt` y `Motor.leerSkills(nombreArchivo: String, bytes: ByteArray): LecturaSkills` con
`LecturaSkills(skills: List<SkillLeida>, nombresTexto: List<String>, avisos: List<Aviso>)` y
`SkillLeida(skill: SkillTercero, archivos: Map<String, ByteArray>)`.

- **.zip**: cada carpeta que tenga un `SKILL.md` (sin importar mayúsculas, hasta 4 niveles de profundidad, por ejemplo
  `skills/<x>/SKILL.md` de un plugin) es una skill con todos sus archivos. Si sólo hay un `SKILL.md` en la raíz, es una sola
  skill. Si no hay ningún `SKILL.md` pero hay `.md`, cada `.md` es una skill de un archivo. Se ignoran `__MACOSX/`,
  `.DS_Store` y carpetas vacías.
- **.md**: una skill de un archivo (se guarda como `SKILL.md`).
- **.txt**: no trae skills; cada línea no vacía va a `nombresTexto` (la app la suma al campo de texto).
- Nombre: el `name` del encabezado YAML del `SKILL.md`, o el de la carpeta, o el del archivo; pasado por `Slug.de`, único
  (sufijo `_2`, `_3` si se repite). Descripción: su `description`.
- **Límites** (con avisos claros, nunca una excepción sin explicar): 10 MB descomprimidos en total, 300 archivos, 2 MB por
  archivo, 2.000 entradas en el zip, 20 skills. Rutas: se normalizan `\` a `/`; se rechazan las absolutas, las que tienen
  `..` y las vacías (aviso ARCHIVO).
- **Seguridad**: cada archivo de texto de la skill (`.md`, `.txt`, `.json`, `.yaml`/`.yml`) pasa por
  `ControlSeguridad`; si algo se marca, **esa skill entera no se incluye** y queda un aviso SEGURIDAD con la skill, el
  archivo y el fragmento. `traeScripts = true` si trae `.sh`, `.bash`, `.zsh`, `.ps1`, `.bat`, `.cmd`, `.py`, `.js`,
  `.mjs`, `.ts`, `.rb`, `.pl`, ejecutables o una carpeta `hooks`; aviso INFORMACION: «"x" trae N scripts o hooks:
  revísalos antes de activarla».
- Pruebas con zips armados en la prueba: carpetas con SKILL.md, plugin con `skills/`, un solo SKILL.md, sólo `.md`,
  `.txt`, nombres repetidos, ruta con `..`, límites, texto peligroso (se excluye esa skill y las demás pasan), scripts.

## 2. Motor: exportarlas

- `ArchivoGenerado` suma `bytes: ByteArray? = null` (para archivos que no son texto; si son UTF-8 válido pueden ir como
  `contenido`), y el `Empaquetador` escribe `bytes` cuando existen. `TipoArchivo.SKILL_TERCERO`.
- `Motor.exportar(c, p, fecha, archivosTerceros: Map<String, Map<String, ByteArray>> = emptyMap())` (nombre de la skill →
  ruta → bytes). Para cada `SkillTercero` con `incluirEnZip`: en Claude Code van a `.claude/skills/<nombre>/<ruta>`; en
  los demás destinos, a `skills_terceros/<nombre>/<ruta>`. Si el nombre choca con el de la skill principal, se renombra
  con sufijo y se avisa. Si faltan sus archivos, aviso ADVERTENCIA («No se encontraron los archivos de "x": vuelve a
  subirla») y no se incluye.
- Los scripts de instalación las copian como el resto (**nunca pisan, nunca ejecutan nada**); `INSTALAR.md` tiene una
  sección «Skills de terceros incluidas» que pide revisar sus scripts y hooks antes de activarlas (siempre, esté o no la
  opción `terceros.revisar_antes_de_instalar`); `LEEME.md` las lista; y en la sección `terceros` del archivo de reglas va
  una regla: las skills de terceros incluidas en este paquete, con su descripción, se usan según la tarea.
- Al **importar un zip hecho con la app** (`ArchivosPerfil`), si el perfil trae `skillsTerceros`, se recuperan sus
  archivos del zip (de las dos ubicaciones posibles) con los mismos límites.
- Pruebas: exportación con una skill de texto y una con un archivo binario, choque de nombre, archivos faltantes,
  `incluirEnZip = false`, el script copia las rutas de las skills, ida y vuelta por el zip.

## 3. App

- `datos/ArchivosTerceros.kt`: guarda los archivos en `filesDir/terceros/<perfilId>/<nombre>/<ruta>` (escritura atómica,
  nunca fuera de esa carpeta), los lee para exportar y los borra con la skill o con el perfil; duplicar un perfil copia
  sus archivos. «Exportar todas» e «Importar copia» los incluyen (`configuraciones/<id>_terceros/…`).
- En el paso Módulos, en la fila de `terceros.lista` (dentro de su desplegable avanzado), debajo del campo de texto (que
  sigue igual): botón **«Subir skills (.zip, .md o .txt)»** (selector del sistema, varios archivos). Debajo, la lista de
  skills subidas: nombre, descripción, cantidad de archivos, una marca «Trae scripts: revísalos» si corresponde, un
  interruptor «Incluir en el zip» y «Quitar» (con Deshacer). Los avisos de la lectura se muestran ahí mismo (qué, por qué
  y cómo) y en la hoja de avisos. Un `.txt` suma sus líneas al campo de texto (sin repetir).
- El editor pasa los archivos al exportar (`archivosTerceros`) y el autoguardado guarda los metadatos en el perfil.
- Pruebas: `ArchivosTerceros` en una carpeta temporal (guardar, leer, borrar, duplicar, ruta que intenta salir);
  `EditorViewModel` (subir, quitar y deshacer, incluir/excluir, exportación con los archivos); captura
  `terceros_subidas` con dos skills, una con scripts.

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` y releé cada archivo. Las pruebas las
  corre el director.
- **Expresiones regulares**: en Android las interpreta ICU, más estricto que Java (`{`/`}` escapadas fuera de los
  cuantificadores, sin `(?U)` ni `\p{java…}`). `ExpresionesAndroidTest` lo revisa.
- Nada de red; nada sensible en `Log`; textos en español neutro, de tú para la persona.

## Qué responder

Los archivos que cambiaste y cómo quedó cada caso de lectura y de exportación.

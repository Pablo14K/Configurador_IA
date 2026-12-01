# Encargo: módulo «Skills de terceros» con catálogo descargable (pedido del usuario)

Pedido del usuario (resumen fiel): un módulo nuevo en la pantalla inicial, **entre Guardadas y Plantillas**, llamado
«Skills de terceros» (en la barra puede llevar un nombre más corto y legible). Muestra un catálogo de unas 100 skills
públicas de GitHub (el director lo está curando y revisando por seguridad en paralelo; hoy el catálogo trae 3 de muestra).
Cada skill se presenta con **Título, Repositorio, Descripción y Categoría**. Se descargan desde ese módulo (**con Internet,
decisión del usuario**) y también se pueden **agregar desde «Skills y plugins de terceros»** del paso 3, **con buscador en
ambos lugares**.

Leé antes: **`motor/src/main/kotlin/ia/configurador/motor/modelo/SkillsCatalogo.kt`** (el contrato, escrito por el
director; explica cómo se arma la URL de cada archivo), el catálogo de muestra
`motor/src/main/resources/catalogo/skills_terceros.json`, `importacion/LectorSkills.kt`, `generadores/SkillsTerceros.kt`,
`Motor.kt`, `seguridad/ControlSeguridad.kt`; en la app `datos/ArchivosTerceros.kt`, `ui/DescargasZip.kt`,
`ui/DescargarZip.kt`, `ui/Aplicacion.kt`, `ui/editor/PasoModulos.kt`, `estado/EditorViewModel.kt`,
`ui/componentes/*` (incluida `Bienvenida.kt`), `ui/PantallaAjustes.kt`, `AndroidManifest.xml`.

## Qué podés tocar

`motor/src/main/kotlin/**` salvo `modelo/`; `motor/src/test/**`; `app/src/main/**` (incluidos el manifiesto y `res/`);
`app/src/test/**`. **No toques** los JSON del catálogo, `modelo/`, `docs/`, `gradle/` ni los `build.gradle.kts` (no hay
dependencias nuevas: la red va con `HttpURLConnection`). **No hagas commit.**

## 1. Motor

- `catalogo/CargadorSkills.kt`: `incluido(): CatalogoSkills` (recurso `/catalogo/skills_terceros.json`) y
  `ValidadorSkills.validar(c): List<ProblemaCatalogo>`: ids únicos y en slug; categorías existentes y `grupo` en
  {programacion, documentos}; `repositorio` como `dueño/nombre`; `commit` de 40 hexadecimales; `sha256` de 64; rutas de
  archivos relativas válidas (las mismas reglas que las skills subidas); `enlace` que empiece con
  `https://github.com/<repositorio>/`; textos no vacíos; límites de las skills subidas (archivos, tamaños); y, con 50 o más
  skills, que el grupo `programacion` sea al menos el 60 %.
- `importacion/UrlsSkills.kt`: arma la URL `https://raw.githubusercontent.com/<repositorio>/<commit>/<ruta>/<archivo>` con
  cada segmento codificado; sólo ese host.
- `Motor.skillDesdeDescarga(skill: SkillCatalogada, archivos: Map<String, ByteArray>): LecturaSkills`: comprueba que estén
  todos los archivos y que **cada uno coincida en tamaño y sha256** con el catálogo (si no: aviso ERROR «El archivo cambió
  desde la revisión: no se instala», sin skill); después aplica lo mismo que una skill subida (`ControlSeguridad` sobre los
  textos, marca de scripts, límites) y devuelve la `SkillLeida` con `SkillTercero(nombre = Slug del id, descripcion,
  origen = "Catálogo · <repositorio>", traeScripts)`.
- Pruebas: validador (catálogo incluido sin problemas y un caso por regla rota), URLs (rutas con espacios y tildes),
  descarga correcta, hash distinto, archivo faltante, texto peligroso.

## 2. App

- **Permiso de Internet** en el manifiesto y `networkSecurityConfig` sin tráfico en claro. La red **sólo** se usa en este
  módulo y sólo contra `raw.githubusercontent.com`: `datos/RedSkills.kt` con una interfaz (`suspend fun bajar(url,
  limiteBytes): ByteArray`) y su implementación con `HttpURLConnection` (HTTPS, tiempos de espera de 15 s, sin seguir
  redirecciones a otros hosts, límite de tamaño), y una falsa para las pruebas. Errores explicados (qué, por qué, cómo):
  sin conexión, el servidor no responde, el archivo cambió desde la revisión, demasiado grande.
- **Pestaña nueva** en la barra inferior, entre «Guardadas» y «Plantillas»: ícono de extensión y etiqueta corta
  «Skills»; la pantalla se titula «Skills de terceros».
  - Arriba, una línea: «Skills públicas de GitHub, revisadas por seguridad. Ver la lista no usa Internet; descargar sí.»
  - **Buscador** (título, repositorio, descripción y categoría; sin importar tildes ni mayúsculas) y **chips de categoría**
    con su cantidad («Todas», «Programación», «Diseño»…).
  - Una tarjeta por skill (componente nuevo `TarjetaSkill` con el estilo de los demás) con: **Título**; «Repositorio:
    <nombreRepositorio>» y el dueño en gris; **Descripción**; la **Categoría** como chip; la licencia; «Trae scripts:
    revísalos» si corresponde; y la IA si no es «general». Acciones: **«Descargar»** (baja los archivos del commit
    revisado, los verifica y guarda un .zip con la carpeta de la skill y un `ORIGEN.txt` —repositorio, commit, licencia,
    enlace— en Descargas, con la misma lógica de `DescargasZip`), **«Agregar a una configuración»** (elige una de
    Guardadas; la baja, verifica y suma como skill de terceros con sus archivos vía `ArchivosTerceros`) y **«Ver en
    GitHub»** (abre el enlace).
  - Progreso mientras descarga (con cancelar) y el resultado en un mensaje.
- **Paso 3, «Skills y plugins de terceros»**: junto a «Subir skills», un botón **«Buscar en el catálogo»** que abre una
  hoja con el mismo buscador, chips y tarjetas compactas con **«Agregar»** (baja, verifica y suma a la configuración que se
  está editando). Las que ya están en la configuración se ven como «Agregada».
- Textos que hoy dicen que la app no usa Internet: la bienvenida (página de privacidad) y «Acerca de» en Ajustes pasan a
  decir que **sólo se conecta a GitHub cuando descargas una skill del catálogo** y que lo que escribes queda en el teléfono.
- Pruebas: búsqueda y filtros; descarga con la red falsa (ok, hash distinto, sin conexión); agregar a una configuración;
  capturas `skills_terceros` (lista con buscador y chips), `skills_terceros_busqueda` (filtrada) y `skills_catalogo_paso3`
  (la hoja del paso 3).

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` y releé cada archivo. Las pruebas las
  corre el director (también `lintDebug`, que falla con APIs que no existen en Android 8).
- Expresiones regulares compatibles con ICU (`ExpresionesAndroidTest`).
- Nada sensible en `Log`. Textos en español neutro, de tú. Accesible.

## Qué responder

Los archivos que cambiaste y cómo quedó cada pantalla y cada error de descarga.

# Encargo: la app de Configurador IA, modo guiado (fase 3)

Escribís la app de Android que usa el motor ya hecho. Antes de escribir, leé enteros: `docs/IDEA.md` (puntos 2, 3, 4, 6,
7 y 8), `CLAUDE.md`, la fachada `motor/src/main/kotlin/ia/configurador/motor/Motor.kt` y lo que devuelve
(`modelo/`, `reglas/Resolutor.kt`, `reglas/Combinador.kt`, `generadores/Archivos.kt`), los componentes visuales de
`app/src/main/kotlin/ia/configurador/app/ui/componentes/` (los escribió otro; **usalos**, no los rehagas) y el tema
`app/src/main/kotlin/ia/configurador/app/ui/tema/Tema.kt`. El catálogo real está en
`motor/src/main/resources/catalogo/catalogo.json`.

## Qué podés tocar y qué no

- **Podés crear o modificar**: `app/src/main/**` (código, `AndroidManifest.xml`, `res/`) y `app/src/test/**`. En
  `ui/componentes/` sólo cambios chicos si hacen falta para usarlos (un parámetro nuevo con valor por defecto); el aspecto
  no se cambia.
- **No toques**: `motor/`, `docs/`, `.github/`, los `build.gradle.kts`, `gradle/`. Las dependencias que hay alcanzan
  (Compose + Material 3 + íconos extendidos, Navigation Compose 2.10 con rutas `@Serializable`, Lifecycle ViewModel
  Compose, DataStore Preferences, kotlinx.serialization, `androidx.core` con `FileProvider`; en pruebas: JUnit 4,
  Robolectric, Roborazzi, `ui-test-junit4`, `kotlinx-coroutines-test`). Si algo te falta de verdad, decilo en la
  respuesta.
- **Sin permiso de Internet** (decisión del usuario). **No hagas commit.**

## Arquitectura

- `ConfiguradorApp : Application` (declarada en el manifiesto) con un contenedor manual: el repositorio de perfiles, los
  ajustes y el catálogo (cargado una vez, fuera del hilo principal).
- `datos/RepositorioPerfiles(carpeta: File)`: un `<id>.configia.json` por perfil (con `Motor.perfilAJson` /
  `perfilDesdeJson`); `listar()` (por `modificadoEl` descendente, ignorando archivos rotos), `obtener(id)`, `guardar(p)`
  (escritura atómica: archivo temporal y renombre), `borrar(id)`, `duplicar(id)`. Todo `suspend` en `Dispatchers.IO`.
  Recibe la carpeta, no un `Context`, para probarlo en la JVM.
- `datos/Ajustes`: DataStore con `tema` (sistema / claro / oscuro), `colorDinamico` (por defecto `true`) y
  `modoAvanzado` (por defecto `false`).
- `estado/EditorViewModel`: un `StateFlow<EstadoEditor>` con el catálogo, el perfil, el paso actual (0 a 5), el modo
  avanzado, la `ConfiguracionResuelta` del destino principal y la `Exportacion` (recalculada en `Dispatchers.Default` con
  un retardo corto tras cada cambio, sin bloquear la interfaz). **Deshacer y rehacer** (pila de perfiles, hasta 30).
  Autoguardado con retardo (~600 ms) y al salir. Las acciones, una función cada una: nombre y descripción; elegir IA
  principal; destinos extra; alternar objetivo (`Motor.aplicarObjetivo`; los choques se muestran con «Deshacer»); cambiar
  la selección de una opción (`JsonElement`); cambiar la obligación; resolver un conflicto quedándose con A o con B
  (desactiva la otra referencia: interruptor a `false`, única a sin valor, múltiple sin ese valor, herramienta fuera);
  activar una sugerencia o un faltante (activa la referencia); descartar una sugerencia; agregar, editar y borrar reglas
  propias; alternar herramienta y editar su instalación, modo, modelo y razonamiento fijos y sus usos; opciones de
  exportación (formato del instalador, incluir perfil, incluir porqués, excluidos, nombre del zip).
  Se crea con un perfil existente, con una plantilla (`Motor.aplicarPlantilla` sobre un perfil nuevo) o vacío.
- `estado/BibliotecaViewModel`: la lista de perfiles y sus acciones (duplicar, renombrar, borrar con «Deshacer»).
- **Cada pantalla en dos partes**: `PantallaX(viewModel)` lee el estado y pasa todo a `ContenidoX(estado, acciones)`, que
  no conoce al ViewModel. Así las capturas renderizan `ContenidoX` con datos de ejemplo.
- Fechas `LocalDate.now().toString()`; ids `UUID.randomUUID().toString()`.

## Navegación y pantallas

Navigation Compose con rutas `@Serializable`: `Inicio`, `Biblioteca`, `Plantillas`, `Ajustes` (barra inferior con esas
cuatro) y `Editor(perfilId: String? = null, plantillaId: String? = null)` a pantalla completa.

- **Inicio**: título, una línea de qué hace, botón grande «Nueva configuración», «Empezar desde una plantilla», las 3
  últimas configuraciones (`TarjetaPerfil`) y «Importar» (selector del sistema para un `.configia.json` o un `.zip` hecho
  con la app: del zip se lee `perfil.configia.json`; se valida con `Motor.validarPerfil` y, si hay problemas, se
  muestran antes de importar; si el id ya existe, se importa con uno nuevo).
- **Mis configuraciones**: lista con buscador, `TarjetaPerfil` con su menú, `EstadoVacio` si no hay ninguna.
- **Plantillas**: las del catálogo, cada una con su descripción, su IA principal y «Usar».
- **Ajustes**: tema, color dinámico, modo avanzado por defecto y «Acerca de» (versión, «la app no usa Internet: lo que
  escribes queda en el teléfono»).
- **Editor**: barra superior con el nombre, deshacer, rehacer, el interruptor **Modo avanzado**, el
  `ChipContadorAvisos` (abre una hoja inferior con conflictos, faltantes, sugerencias y avisos) y «Vista previa». Debajo,
  `BarraPasos`. Botones «Atrás» / «Siguiente» abajo. Los seis pasos:
  1. **IA**: nombre (obligatorio) y descripción («cuándo tiene que usar la IA estas reglas»), y una
     `TarjetaSeleccionable` por IA del catálogo. En modo avanzado, los destinos extra.
  2. **Objetivo**: los objetivos como tarjetas de selección múltiple. Aviso fijo: quitar un objetivo no deshace sus
     cambios; para eso está «Deshacer».
  3. **Módulos**: arriba los conflictos (`BannerConflicto`) y faltantes; después una `TarjetaModulo` por módulo, en su
     orden, con sus opciones (`FilaInterruptor`/`FilaUnica`/`FilaMultiple`/`FilaNumero`/`FilaTexto` según el tipo; las
     avanzadas sólo en modo avanzado; en modo avanzado, `mostrarObligacion = true`); la insignia de conflictos de cada
     módulo; las sugerencias (`BannerSugerencia`) debajo de su módulo. Al final, una tarjeta **«Reglas propias»** para
     agregar reglas (texto, sección, obligación); si el control de seguridad del motor la rechaza, se muestra el motivo
     y no se agrega.
  4. **Herramientas**: una tarjeta por herramienta del catálogo (selección múltiple). Para las elegidas: «Incluir cómo
     instalarla», modo (sólo lectura / escribe), modelo y razonamiento fijos (desplegables con los del catálogo) y la
     tabla de usos por caso (en modo avanzado, cada fila con su modelo y razonamiento editables).
  5. **Vista previa**: `VistaPreviaArchivo` con los archivos de la exportación y sus tokens; «Copiar» al portapapeles.
  6. **Exportar**: nombre del zip, formato del instalador (guía / scripts / los dos), incluir perfil, incluir porqués, la
     lista de archivos con casillas, y dos botones: **«Guardar .zip»** (`ActivityResultContracts.CreateDocument
     ("application/zip")` y `Motor.empaquetar` sobre el `OutputStream` del `ContentResolver`) y **«Compartir»** (el zip
     en `cacheDir/compartir/`, `FileProvider` con autoridad `${applicationId}.archivos` y `Intent.ACTION_SEND`
     `application/zip`). El resultado, en un snackbar.
- Textos de la interfaz en **español neutro, de tú**. Todo ícono que comunique algo, con `contentDescription`.
- El tema respeta los ajustes (tema y color dinámico).

## Pruebas (las corre el director: vos no podés correr Gradle)

- `RepositorioPerfilesTest` (carpeta temporal): guardar, listar ordenado, archivo roto ignorado, borrar, duplicar.
- `EditorViewModelTest` (`kotlinx-coroutines-test`, `Dispatchers.setMain`, repositorio en una carpeta temporal y el
  catálogo real con `Motor.catalogoIncluido()`): elegir IA; aplicar un objetivo y deshacer; cambiar una opción y que la
  resolución cambie; resolver un conflicto quedándose con A; activar una sugerencia; agregar una herramienta; regla
  propia rechazada; exportar produce archivos; el autoguardado guarda.
- `CapturasTest` (Robolectric + Roborazzi, como el que existe en `app/src/test/kotlin/ia/configurador/app/`): una
  captura de cada paso del editor con datos del catálogo real (incluido el paso 3 con un conflicto visible y uno en modo
  avanzado), Inicio, Mis configuraciones (con y sin perfiles), Plantillas y Ajustes; y Inicio y el paso 3 en oscuro.
  Nombres: `build/outputs/roborazzi/<nombre>.png`. Conservá las dos capturas que ya existen o reemplazalas por las
  nuevas de Inicio.

## Reglas que no pueden fallar

- **No podés correr Gradle** (tu sandbox no tiene sockets). Escribí para que compile al primer intento: imports
  completos, APIs estables de Compose Material 3 (BOM 2026.11.01), Navigation 2.10 con `composable<Ruta>` y
  `toRoute<Ruta>()`, `@OptIn` donde la API sea experimental, `when` exhaustivos, nulabilidad. Releé cada archivo.
- Nada de lógica de reglas en la app: todo lo decide el motor (`Motor.*`). La app sólo guarda, muestra y llama.
- Nada sensible en registros (`Log`): ni el contenido de los perfiles.
- Todo en español (nombres del dominio, comentarios, textos).

## Qué responder

Los archivos que creaste o cambiaste; las decisiones donde el encargo no decía; lo que quedó afuera; y lo que haría
falta del motor o de las dependencias (sin cambiarlo).

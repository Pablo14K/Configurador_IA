# Encargo a Gemini: presentación con elección de tema y pantallas de QR (fase 9f)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta. No hagas preguntas: si algo no está claro, decidí lo más razonable y seguí.

Configurador IA (Android, Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) tiene cuatro temas vivos
(Normal, Codex, Claude, Gemini). Leé antes (rutas relativas a `app/src/main/kotlin/ia/configurador/app/`):
`ui/componentes/Bienvenida.kt` (la presentación actual, que no muestra el rediseño), `ui/tema/EstiloVisual.kt`,
`ui/tema/Tema.kt`, `ui/tema/SelectorTemaVisual.kt` (con `estiloDe`), `ui/efectos/FondoVivo.kt`, `ui/efectos/Movimiento.kt`,
`ui/efectos/TransicionesTema.kt` y `datos/Ajustes.kt` (`TemaVisual`). No cambies esos archivos salvo `Bienvenida.kt`.

## 1. `ui/componentes/Bienvenida.kt` (reescribilo)

Nueva firma (el director la conecta):

```kotlin
@Composable
fun Bienvenida(
    temaActual: TemaVisual,
    alElegirTema: (TemaVisual) -> Unit,
    onTerminar: () -> Unit,
    modifier: Modifier = Modifier,
)
```

- Que luzca el rediseño desde el primer minuto: **fondo transparente** (detrás ya está `FondoVivo`), títulos con
  `TextoVivo`, entradas con `entradaTema`, botones con `rebote` y `PulsoVivo` en el principal, indicador de páginas animado
  con los acentos del modo.
- Páginas (deslizables y con botones; «Saltar» arriba; abajo «Siguiente» y, en la última, «Empezar»):
  1. **Qué es**: «Arma cómo trabaja tu IA»: eliges opciones, las combinas y te llevas un .zip para Claude Code, Codex,
     Gemini, Cursor y más. Con una ilustración animada de piezas que encajan y se empaquetan.
  2. **Cómo funciona**: los 6 pasos (IA · Objetivo · Módulos · Herramientas · Vista previa · Exportar) con su ícono y media
     línea, apareciendo en cascada; lo técnico queda en «Opciones avanzadas».
  3. **Elige tu estilo** (nueva): `SelectorTemaVisual(actual = temaActual, oscuro = …, alElegir = alElegirTema)`; al elegir,
     toda la pantalla cambia de tema en vivo (el director guarda el ajuste y el tema se aplica solo). Una línea: «Puedes
     cambiarlo cuando quieras en Ajustes › Apariencia».
  4. **Tu privacidad**: lo que escribes queda en el teléfono; la app sólo se conecta a Internet **cuando tú lo pides**, para
     descargar skills o buscar un catálogo nuevo; el .zip no lleva credenciales; las reglas ordenan la forma de trabajo y no
     tocan la seguridad de la IA.
- Las pruebas buscan «Saltar», «Siguiente» y «Empezar»: conservá esos textos.

## 2. `ui/componentes/QrPerfilUi.kt` (nuevo)

```kotlin
// Muestra el QR de una configuración para que otro teléfono lo lea.
@Composable fun DialogoCompartirQr(
    nombre: String,
    imagen: ImageBitmap?,          // null mientras se genera
    demasiadoGrande: Boolean,      // la configuración no entra en un QR
    alCompartirArchivo: () -> Unit,  // alternativa: compartir el .configia.json
    alCerrar: () -> Unit,
)
// Opciones para leer un QR sin pedir el permiso de cámara.
@Composable fun HojaLeerQr(
    leyendo: Boolean,
    error: String?,
    alTomarFoto: () -> Unit,       // abre la app de cámara del sistema (sin permiso de cámara en esta app)
    alElegirImagen: () -> Unit,    // elige una captura o foto del QR
    alCerrar: () -> Unit,
)
```

- `DialogoCompartirQr`: el QR grande sobre fondo blanco (siempre blanco con módulos negros, para que se lea en cualquier
  tema), con un marco animado del modo (`bordeVivo`), el nombre, y debajo: «Abre Configurador IA en el otro teléfono ›
  Importar › Desde un QR». Aviso: «El QR contiene tu configuración: muéstralo sólo a quien quieras. Las skills de terceros no
  viajan en el QR.» Si `demasiadoGrande`: explicarlo y ofrecer «Compartir como archivo». Mientras `imagen` es null,
  `IndicadorCarga`.
- `HojaLeerQr` (hoja inferior o diálogo): dos opciones grandes con ícono, «Tomar una foto del QR» y «Elegir una imagen», una
  línea que explique que no hace falta dar permiso de cámara, `IndicadorCarga` mientras `leyendo`, y el `error` (si hay) con
  qué hacer.

## Reglas

- Sólo APIs estables (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer intento.
- Respetan `LocalEstiloVisual.current.animaciones`. Nada de colores sueltos salvo el blanco y negro del QR. Sin logos ni
  formas de las marcas. Textos en español neutro, de tú. Toques ≥ 48 dp, `contentDescription` donde comunique algo.
- Un `@Preview` por archivo.

## Formato de la respuesta

Sólo los archivos completos, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/Bienvenida.kt ===
<contenido completo>
=== FIN ===
=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/QrPerfilUi.kt ===
<contenido completo>
=== FIN ===

# Encargo a Gemini: diseño para tablet y horizontal (fase 9g)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta. No hagas preguntas: si algo no está claro, decidí lo más razonable y seguí.

Configurador IA (Android, Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) hoy está pensada sólo para
teléfono en vertical. El usuario pidió aplicar el diseño para **tablet y horizontal**. Leé antes (rutas relativas a
`app/src/main/kotlin/ia/configurador/app/`): `ui/Aplicacion.kt` (`SeccionPrincipal`, la navegación y dónde va la barra
inferior), `ui/componentes/BarraPrincipalViva.kt`, `ui/componentes/BarraPasos.kt`, `ui/editor/PantallaEditor.kt`,
`ui/tema/EstiloVisual.kt`, `ui/efectos/Movimiento.kt`, `ui/efectos/TransicionesTema.kt` y `ui/componentes/Espaciado.kt`. **No
cambies esos archivos**: devolvé componentes nuevos; el director los conecta.

## Qué te toca: `ui/componentes/DisenoAdaptable.kt` (nuevo, paquete `ia.configurador.app.ui.componentes`)

```kotlin
enum class TamanoVentana { COMPACTO, MEDIANO, EXPANDIDO }   // < 600 dp, < 840 dp, ≥ 840 dp de ancho

@Composable fun rememberTamanoVentana(): TamanoVentana      // a partir del ancho disponible (LocalConfiguration o el de la ventana)

fun Modifier.anchoLegible(maximo: Dp = 840.dp): Modifier     // ocupa el ancho hasta `maximo` y queda centrado

// Riel de navegación lateral para pantallas medianas y grandes, con el mismo estilo vivo que BarraPrincipalViva:
// indicador que se desliza con resorte (vertical), rebote del ícono elegido, acentos del modo, fondo translúcido.
@Composable internal fun RielPrincipalVivo(
    elegida: SeccionPrincipal,
    onSeleccionar: (SeccionPrincipal) -> Unit,
    modifier: Modifier = Modifier,
)

// Los pasos del editor en vertical, para la columna izquierda del editor en pantallas grandes:
// misma lógica y datos que BarraPasos (mirá su firma y sus tipos y usá exactamente los mismos), tramo hecho con el
// degradado de los acentos, paso actual con halo, etiqueta de cada paso al lado del número.
@Composable fun BarraPasosVertical(/* mismos parámetros que BarraPasos */, modifier: Modifier = Modifier)
```

- `RielPrincipalVivo`: `NavigationRail` (o equivalente propio) con las mismas secciones, íconos y etiquetas que la barra
  inferior, `Role.Tab`, toques ≥ 48 dp; un encabezado pequeño arriba con el nombre de la app en `TextoVivo`.
- `BarraPasosVertical`: entra en una columna de 220–280 dp; accesible igual que `BarraPasos` (descripciones y estado de cada
  paso).
- Todo respeta `LocalEstiloVisual.current.animaciones` y usa `MaterialTheme.colorScheme`/`LocalEstiloVisual` (sin colores
  sueltos, sin logos ni formas de las marcas).
- `@Preview` en ancho de tablet (por ejemplo `widthDp = 1024, heightDp = 700`) y en horizontal de teléfono
  (`widthDp = 800, heightDp = 360`), con los cuatro modos.

## Reglas

Sólo APIs estables (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer intento. Textos en
español neutro.

## Formato de la respuesta

Sólo el archivo completo, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/DisenoAdaptable.kt ===
<contenido completo>
=== FIN ===

# Encargo a Gemini: encabezado inmersivo y barra lateral de desplazamiento rápido (fase 9e)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta. No hagas preguntas: si algo no está claro, decidí lo más razonable y seguí.

Configurador IA (Android, Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) tiene cuatro temas (Normal,
Codex, Claude, Gemini) con un fondo vivo detrás de todas las pantallas. El usuario probó la 0.14.0 y dijo:

1. «La barra de arriba, al ser fija, quita la inmersión.» En el editor, el encabezado (barra con el nombre, deshacer y
   rehacer; la fila «Avanzado» con el contador de avisos y «Vista previa»; y la barra de pasos 1–6) ocupa mucho y tapa el
   fondo vivo.
2. «Agrega una barra lateral para navegar arriba y abajo más rápido.»

Leé antes (rutas relativas a `app/src/main/kotlin/ia/configurador/app/`): `ui/tema/EstiloVisual.kt`, `ui/tema/Tema.kt`,
`ui/efectos/Movimiento.kt` (no los cambies), `ui/editor/PantallaEditor.kt` (sobre todo el `Scaffold` y su `topBar`, y la
columna con `verticalScroll` de cada paso) y `ui/CatalogoSkillsUi.kt` (una `LazyColumn` de 400 skills).

## Qué te toca (paquete `ia.configurador.app.ui.componentes`, dos archivos nuevos y completos)

### 1. `ui/componentes/EncabezadoInmersivo.kt`

```kotlin
@Stable class EstadoEncabezadoInmersivo {
    val alturaPx: Float            // altura medida del encabezado
    val desplazamientoPx: Float    // 0 (visible) .. -alturaPx (escondido)
    val conexion: NestedScrollConnection  // se pone con Modifier.nestedScroll(estado.conexion) en el contenedor
    fun mostrar()                  // lo vuelve a mostrar (por ejemplo, al cambiar de paso)
}
@Composable fun rememberEstadoEncabezadoInmersivo(): EstadoEncabezadoInmersivo
@Composable fun EncabezadoInmersivo(
    estado: EstadoEncabezadoInmersivo,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit,
)
@Composable fun EspacioEncabezado(estado: EstadoEncabezadoInmersivo)  // Spacer con la altura del encabezado
```

- Comportamiento «enterAlways»: al bajar el contenido, el encabezado se desliza hacia arriba hasta esconderse; al subir
  (aunque sea un poco), vuelve a bajar. Al soltar a mitad de camino, termina de mostrarse o de esconderse con una animación
  corta (lo que esté más cerca). No consume el desplazamiento: el contenido se mueve igual.
- Se dibuja **encima** del contenido (que pasa por debajo): fondo translúcido con un degradado que va del color de
  `surface` con alfa ~0,85 arriba a transparente abajo, para que se vea el fondo vivo; una línea de acento del modo muy
  fina abajo cuando hay contenido debajo. Respeta la barra de estado (`statusBarsPadding` o `WindowInsets.statusBars`).
- `EspacioEncabezado` va como primer elemento del contenido desplazable, para que al empezar nada quede tapado.
- Si `LocalEstiloVisual.current.animaciones` es falso, se esconde y aparece sin animar (sigue el dedo igual).
- Guarda su estado en la rotación (`rememberSaveable` con un `Saver`).

### 2. `ui/componentes/BarraDesplazamientoRapido.kt`

```kotlin
@Composable fun BarraDesplazamientoRapido(estado: ScrollState, modifier: Modifier = Modifier)
@Composable fun BarraDesplazamientoRapido(
    estado: LazyListState,
    modifier: Modifier = Modifier,
    etiqueta: ((indice: Int) -> String?)? = null,   // por ejemplo, la categoría del elemento visible
)
```

- Una barra vertical en el borde derecho (se pone en un `Box` encima de la lista, alineada a `CenterEnd`, con
  `fillMaxHeight()`), con un pulgar proporcional al contenido (mínimo 40 dp de alto) y un área táctil de ≥ 48 dp de ancho.
- Aparece mientras se desplaza o se toca, y se desvanece tras ~1,5 s sin uso. Sólo se muestra si hay contenido para
  desplazar (`estado.maxValue > 0` o `canScrollForward || canScrollBackward`).
- **Arrastrar el pulgar** salta proporcionalmente por todo el contenido (en la `LazyColumn`, a un índice aproximado con
  `scrollToItem`); **tocar la pista** salta a esa altura. Mientras se arrastra, el pulgar crece un poco y, si hay
  `etiqueta`, muestra una burbuja con el texto al lado del pulgar.
- Estilo del modo: Normal, pulgar redondeado con el acento; Codex, pulgar rectangular tipo bloque con el verde y un brillo;
  Claude, pulgar cálido con borde suave; Gemini, pulgar con el degradado azul-violeta-rosa.
- Accesible: semántica con `contentDescription = "Barra de desplazamiento rápido"` y acciones personalizadas «Ir al
  principio» e «Ir al final».
- Sin animaciones (`LocalEstiloVisual.current.animaciones` falso): aparece y desaparece sin fundido.

## Reglas

- Sólo APIs estables (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer intento.
- Nada de colores sueltos: `LocalEstiloVisual.current.acentos`, `fondoBase` y `MaterialTheme.colorScheme`. Textos en español
  neutro. Un `@Preview` por archivo.
- No toques otros archivos: la integración en el editor y en las listas la hace el director.

## Formato de la respuesta

Sólo los archivos completos, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/EncabezadoInmersivo.kt ===
<contenido completo>
=== FIN ===
=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/BarraDesplazamientoRapido.kt ===
<contenido completo>
=== FIN ===

# Encargo a Gemini: efectos animados para que la app se sienta viva (fase 9b, rediseño)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta.

Configurador IA es una app de Android (Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) que arma, con
opciones combinables, la guía de cómo tiene que trabajar un agente de IA (Claude Code, Codex, Gemini, Cursor…) y la entrega
en un .zip. El usuario pidió un **rediseño** con **animaciones en todo momento** («partículas, cargas, etc.»; «que vuele la
imaginación») y cuatro **temas**: Normal, Codex, Claude y Gemini, cada uno con sus colores representativos. Otro encargo
(en paralelo) hace las paletas y el selector; a vos te toca **la biblioteca de efectos animados**, que después se usa en
todas las pantallas.

Leé antes: `docs/IDEA.md` (puntos 1 y 2), `app/src/main/kotlin/ia/configurador/app/ui/tema/EstiloVisual.kt` (**el
contrato: `LocalEstiloVisual` con `visual`, `oscuro`, `animaciones`, `acentos`, `fondoBase`, `tipografiaTitulos`; no lo
cambies**), `datos/Ajustes.kt` (`TemaVisual`), `ui/componentes/Espaciado.kt` y un par de componentes
(`ui/componentes/TarjetaModulo.kt`, `ui/componentes/BarraPasos.kt`) para seguir el estilo. Rutas relativas a
`app/src/main/kotlin/ia/configurador/app/`.

## La línea que no se cruza

**Inspiración, no imitación**: nada de logos ni formas que copien la marca de cada empresa (ni el destello de cuatro puntas
de Gemini ni el asterisco de Claude): usá estrellitas en cruz, puntos, brasas, glifos de código, nodos.

## Qué te toca (paquete `ia.configurador.app.ui.efectos`, archivos completos)

### 1. `ui/efectos/FondoVivo.kt`

`@Composable fun FondoVivo(modifier: Modifier = Modifier)`: una capa de fondo a pantalla completa que se dibuja **detrás**
del contenido, según `LocalEstiloVisual.current.visual`, con una escena distinta por modo y relacionada con lo que hace la
app (armar piezas que encajan y empaquetarlas):

- **Normal · «Constelación modular»**: nodos suaves que flotan y se unen con líneas finas cuando se acercan (las piezas
  combinables); de vez en cuando un nodo «encaja» con un pulso.
- **Codex · «Terminal»**: columnas tenues de glifos de código que caen (`{ } [ ] < > / = ; 0 1 λ`), un cursor de bloque que
  parpadea y un barrido de línea de escaneo muy sutil.
- **Claude · «Brasas y papel»**: partículas cálidas que suben despacio con un vaivén, como brasas o polvo en la luz, un
  resplandor radial que respira y un grano de papel quieto y muy leve.
- **Gemini · «Aurora estelar»**: manchas de aurora que se desplazan y mezclan azul, violeta y rosa, y estrellitas en cruz
  de distintos tamaños que titilan.

Reglas del fondo: `Canvas` con un solo bucle de animación (`withFrameNanos` en un `LaunchedEffect`, o
`rememberInfiniteTransition`); **60 partículas como mucho**; posiciones precalculadas con un `Random` con semilla fija;
**sin crear objetos en cada cuadro** (arreglos y `Paint`/`Path` reutilizados); opacidad baja para que el texto encima se lea
siempre (el contenido va sobre `surface` con algo de transparencia o sobre tarjetas); **se pausa cuando la pantalla no está
visible** (`LifecycleResumeEffect` o `repeatOnLifecycle(RESUMED)` con `LocalLifecycleOwner`); si
`animaciones` es falso, dibuja un cuadro quieto y no corre ningún bucle.

### 2. `ui/efectos/Carga.kt`

- `@Composable fun IndicadorCarga(modifier: Modifier = Modifier, tamano: Dp = 48.dp)`: carga indeterminada con la
  personalidad del modo: Normal, tres piezas que orbitan y encajan; Codex, un `>_` con cursor que escribe puntos; Claude,
  un orbe cálido que respira con un punto en órbita; Gemini, un anillo con degradado que gira y una estrellita que lo
  recorre. Semántica accesible (`contentDescription = "Cargando"` o `progressBarRangeInfo` indeterminado).
- `@Composable fun BarraCargaViva(progreso: Float?, modifier: Modifier = Modifier)`: barra lineal con el degradado de los
  acentos y un brillo que la recorre; `null` = indeterminada. Accesible (`progressBarRangeInfo`).
- Sin animaciones: el indicador queda como un ícono/estado fijo legible y la barra muestra el progreso sin brillo.

### 3. `ui/efectos/Movimiento.kt`

- `fun Modifier.rebote(interaccion: InteractionSource): Modifier`: escala a 0,97 mientras se presiona, con resorte.
- `fun Modifier.aparecer(indice: Int = 0): Modifier`: entrada escalonada (fundido + subida de 12 dp) la primera vez que se
  compone; demora `indice × 40 ms`, con tope en 8 elementos.
- `fun Modifier.bordeVivo(forma: Shape, ancho: Dp = 2.dp, activo: Boolean = true): Modifier`: borde con un degradado de los
  acentos que gira despacio (para lo elegido o destacado).
- `fun Modifier.brilloCarga(activo: Boolean = true): Modifier`: brillo que recorre un elemento mientras carga.
- `@Composable fun TextoVivo(texto: String, estilo: TextStyle, modifier: Modifier = Modifier)`: texto con un degradado de
  los acentos que se desplaza (para títulos grandes).
- `@Composable fun Celebracion(disparo: Int, modifier: Modifier = Modifier)`: estallido de partículas con los acentos del
  modo cada vez que `disparo` cambia a un valor mayor que 0 (por ejemplo, al terminar de descargar el .zip); dura ~1,2 s y
  no bloquea los toques (no consume eventos).
- `@Composable fun PulsoVivo(modifier: Modifier = Modifier, contenido: @Composable () -> Unit)`: un halo suave que respira
  alrededor de un ícono o botón principal.

Todos respetan `LocalEstiloVisual.current.animaciones`: si es falso, no animan (quedan en su estado final) y no corren
bucles. Usá `Modifier.composed { … }` o `Modifier.Node` donde haga falta estado.

## Reglas

- Sólo APIs estables de Compose (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer
  intento.
- Nada de colores sueltos: tomalos de `LocalEstiloVisual.current.acentos`, `fondoBase` y `MaterialTheme.colorScheme`.
- Textos visibles (si hay) en **español neutro**. Un `@Preview` por archivo, envuelto en
  `CompositionLocalProvider(LocalEstiloVisual provides EstiloVisual(visual = …))` con los cuatro modos.

## Formato de la respuesta

Sólo los archivos, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/efectos/FondoVivo.kt ===
<contenido completo>
=== FIN ===
=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/efectos/Carga.kt ===
<contenido completo>
=== FIN ===
=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/efectos/Movimiento.kt ===
<contenido completo>
=== FIN ===

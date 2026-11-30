# Encargo a Gemini: transiciones y animaciones propias de cada tema (fase 9d)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta. No hagas preguntas: si algo no está claro, decidí lo más razonable y seguí.

Configurador IA (Android, Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) ya tiene cuatro temas (Normal,
Codex, Claude, Gemini) con fondo vivo. El usuario probó la 0.14.0 y pide **más animaciones y transiciones características
de cada tema**: que cambiar de pantalla, de paso, aparecer, tocar y elegir se sienta distinto y propio en cada modo. «Que
vuele la imaginación.»

Leé antes (rutas relativas a `app/src/main/kotlin/ia/configurador/app/`): `ui/tema/EstiloVisual.kt`, `ui/tema/Tema.kt`,
`ui/efectos/Movimiento.kt`, `ui/efectos/FondoVivo.kt`, `ui/efectos/Carga.kt` (lo que ya existe; **no los cambies**), y las
tarjetas `ui/componentes/TarjetaSeleccionable.kt`, `ui/componentes/TarjetaModulo.kt` y `ui/componentes/TarjetaPerfil.kt`.

## La personalidad de cada modo (inspiración, sin logos ni formas de las marcas)

- **Normal · piezas que encajan**: deslizamientos cortos con resorte, como módulos que se acoplan; un pulso de anillo al
  tocar; la marca de elegido «encaja» con un pequeño rebote.
- **Codex · terminal**: aparición por barrido de escaneo (una línea brillante que revela de arriba abajo), un leve
  «glitch» horizontal de 1–2 px al entrar, cursor que parpadea en lo elegido, destello verde al tocar; la marca de elegido
  se «escribe» como un `✓` tipeado.
- **Claude · papel y tinta**: fundidos cálidos y lentos, elevación suave como una hoja que se levanta, un resplandor
  radial cálido al tocar, la marca de elegido se dibuja como un trazo de tinta.
- **Gemini · destellos**: escala desde 0,96 con un brillo diagonal que recorre el elemento, estrellitas en cruz que saltan
  del punto de toque, la marca de elegido aparece con un destello y un anillo de degradado.

## Qué te toca

### 1. `ui/efectos/TransicionesTema.kt` (nuevo, paquete `ia.configurador.app.ui.efectos`)

```kotlin
// Transiciones entre pantallas (para el NavHost), según el modo:
fun AnimatedContentTransitionScope<*>.entradaPantalla(visual: TemaVisual): EnterTransition
fun AnimatedContentTransitionScope<*>.salidaPantalla(visual: TemaVisual): ExitTransition
fun AnimatedContentTransitionScope<*>.entradaAlVolver(visual: TemaVisual): EnterTransition
fun AnimatedContentTransitionScope<*>.salidaAlVolver(visual: TemaVisual): ExitTransition

// Cambio de paso del editor (0..5): avanza o retrocede con la animación del modo.
@Composable fun CambioDePaso(paso: Int, modifier: Modifier = Modifier, contenido: @Composable (paso: Int) -> Unit)

// Entrada de un elemento de lista con el estilo del modo (reemplaza a `aparecer` en las tarjetas).
fun Modifier.entradaTema(indice: Int = 0): Modifier

// Reacción al toque con el estilo del modo (anillo, destello verde, resplandor cálido, estrellitas desde el punto tocado).
fun Modifier.toqueTema(interaccion: InteractionSource): Modifier

// Marca de elegido animada con el estilo del modo (≥ 24 dp, accesible como decorativa: el estado lo dice la tarjeta).
@Composable fun MarcaSeleccionTema(seleccionada: Boolean, modifier: Modifier = Modifier)
```

- Si `LocalEstiloVisual.current.animaciones` es falso: transiciones `EnterTransition.None`/`ExitTransition.None` (o un
  fundido de 0 ms), `CambioDePaso` cambia sin animar, `entradaTema` y `toqueTema` no hacen nada y la marca aparece fija.
- Duraciones cortas (150–420 ms) para que la app se sienta ágil; nada de bucles infinitos acá salvo el cursor de Codex en
  la marca elegida, con `rememberInfiniteTransition`.
- `toqueTema` dibuja en `drawWithContent` (o `Modifier.Node`) sin consumir eventos ni romper el `clickable`/`selectable`
  existente; usa el último punto presionado de la `InteractionSource` (`PressInteraction.Press.pressPosition`).

### 2. Las tarjetas (reescribilas completas, conservando firmas públicas, textos, semántica y comportamiento)

- `ui/componentes/TarjetaSeleccionable.kt`: `toqueTema`, `MarcaSeleccionTema` en lugar del check actual, `entradaTema`.
- `ui/componentes/TarjetaModulo.kt`: `toqueTema` y `entradaTema`; la expansión del contenido con la animación del modo
  (Codex: barrido; Claude: despliegue suave; Gemini: escala y brillo; Normal: resorte).
- `ui/componentes/TarjetaPerfil.kt`: `toqueTema` y `entradaTema`.

Hay pruebas que buscan textos y `contentDescription` en esas tarjetas: no los cambies.

## Reglas

- Sólo APIs estables (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer intento.
- Nada de colores sueltos: `LocalEstiloVisual.current.acentos`, `fondoBase` y `MaterialTheme.colorScheme`.
- Nada de logos ni formas que copien la marca de cada empresa.
- Un `@Preview` en `TransicionesTema.kt` con los cuatro modos.

## Formato de la respuesta

Sólo los archivos completos, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/efectos/TransicionesTema.kt ===
<contenido completo>
=== FIN ===
(y lo mismo para cada tarjeta)

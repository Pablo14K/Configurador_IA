# Encargo a Gemini: temas visuales Normal, Codex, Claude y Gemini (fase 9a, rediseño)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta.

Configurador IA es una app de Android (Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) que arma, con
opciones combinables, la guía de cómo tiene que trabajar un agente de IA (Claude Code, Codex, Gemini, Cursor…) y la entrega
en un .zip. El usuario pidió un **rediseño** «más acorde a lo que se ofrece», con **animaciones para que la app se sienta
viva en todo momento**, y **temas dinámicos**: Normal, Codex, Claude y Gemini, cada uno con los colores representativos de
esa IA. «Que vuele la imaginación.» Otro encargo (en paralelo) hace los efectos animados (fondos con partículas, cargas,
microinteracciones); a vos te toca **el sistema de temas y el selector**.

Leé antes: `docs/IDEA.md` (puntos 1 y 2), `app/src/main/kotlin/ia/configurador/app/ui/tema/Tema.kt` (el tema actual),
`ui/tema/EstiloVisual.kt` (el contrato, ya escrito: **no lo cambies**), `datos/Ajustes.kt` (`TemaVisual` y
`ValoresAjustes`), `ui/componentes/Espaciado.kt` (tokens `Espacio`, `Radios`, `Formas`), `ui/PantallaAjustes.kt` y
`ui/Aplicacion.kt` (dónde se aplica el tema). Todas las rutas son relativas a `app/src/main/kotlin/ia/configurador/app/`.

## La línea que no se cruza

**Inspiración, no imitación**: sólo paletas y estilo. Nada de logos, isotipos ni formas que copien la marca de cada
empresa (por ejemplo, ni el destello de cuatro puntas de Gemini ni el asterisco de Claude). Los nombres de los modos son
descriptivos.

## Qué te toca (dos archivos completos)

### 1. `ui/tema/Tema.kt` (reescribilo)

```kotlin
@Composable
fun TemaConfigurador(
    oscuro: Boolean = isSystemInDarkTheme(),
    colorDinamico: Boolean = true,
    visual: TemaVisual = TemaVisual.NORMAL,
    animaciones: Boolean = true,
    contenido: @Composable () -> Unit,
)
```

- Esquemas de color completos (`lightColorScheme` / `darkColorScheme` con primary, onPrimary, primaryContainer,
  onPrimaryContainer, secondary…, tertiary…, background, surface, surfaceVariant, surfaceContainer* , outline,
  outlineVariant, error) para **cada modo en claro y oscuro**, con contraste AA (≥ 4,5:1 en texto normal):
  - **Normal**: el índigo actual, y **sólo este modo** usa el color dinámico de Material You cuando `colorDinamico` es
    verdadero y el sistema lo ofrece (Android 12+). Los otros tres usan siempre su paleta.
  - **Codex**: terminal. Oscuro: grafito casi negro, texto gris claro, acento verde menta (tipo #10A37F) y un cian frío
    secundario. Claro: blanco y grises fríos con el mismo verde más oscuro. Esquinas más rectas.
  - **Claude**: cálido y literario. Claro: marfil/crema (tipo #F5F0E8) con terracota/coral (tipo #D97757) y marrón
    profundo para el texto. Oscuro: carbón cálido (tipo #262624) con coral. Esquinas suaves.
  - **Gemini**: cósmico. Acentos azul (tipo #4285F4), violeta (tipo #9B72CB) y rosa (tipo #D96570). Oscuro: azul noche
    profundo (tipo #0B0F1A). Claro: blanco con un velo azul lavanda. Esquinas bien redondeadas.
- `Shapes` de Material por modo (Codex 4–8 dp, Normal el actual, Claude 16–24 dp, Gemini 20–32 dp).
- Tipografía: `Typography` de Material con la familia de **títulos** propia de cada modo (Codex `FontFamily.Monospace`,
  Claude `FontFamily.Serif`, Normal y Gemini `FontFamily.Default`; sin fuentes descargables ni archivos nuevos). El cuerpo
  de texto queda en `FontFamily.Default` para que se lea bien.
- Provee `LocalEstiloVisual` con un `EstiloVisual` lleno: `visual`, `oscuro`, `acentos` (2 a 4 colores del modo, pensados
  para degradados y partículas en ese fondo), `fondoBase` (el color más profundo del modo) y `tipografiaTitulos`.
- `animaciones` efectivo = el parámetro **y** que Android no tenga las animaciones quitadas: leé
  `Settings.Global.ANIMATOR_DURATION_SCALE` (si vale 0, no hay animaciones) con `LocalContext.current.contentResolver`, de
  forma segura (si falla, asumí 1).
- Que el cambio de modo se vea suave: animá los colores del esquema al cambiar (`animateColorAsState` sobre los campos
  principales, o un `Crossfade`), salvo que `animaciones` sea falso.
- Mantené la firma compatible: hoy se llama con `TemaConfigurador(oscuro = …, colorDinamico = …) { … }` y
  `TemaConfigurador(colorDinamico = false) { … }` en pruebas y previews.

### 2. `ui/tema/SelectorTemaVisual.kt` (nuevo)

```kotlin
@Composable
fun SelectorTemaVisual(
    actual: TemaVisual,
    oscuro: Boolean,
    alElegir: (TemaVisual) -> Unit,
    modifier: Modifier = Modifier,
)
```

- Una tarjeta por modo (grilla de 2 columnas que entre en 360 dp de ancho), cada una con **una miniatura animada en la
  paleta de ESE modo** (no la actual): un degradado con sus acentos y unas pocas partículas o formas que se mueven con el
  estilo del modo (Codex: caracteres que caen y un cursor; Claude: brasas que suben; Gemini: estrellitas que titilan sobre
  una aurora; Normal: nodos que se conectan). Si las animaciones están apagadas (`LocalEstiloVisual.current.animaciones`),
  la miniatura queda quieta.
- Debajo: el nombre (`TemaVisual.etiqueta`) y una línea: Normal «Índigo sereno, con los colores de tu teléfono», Codex
  «Terminal: verde menta sobre grafito», Claude «Cálido: terracota sobre marfil», Gemini «Cósmico: azul, violeta y rosa».
- La elegida, con borde de 2 dp en su acento, un ícono de check y `Role.RadioButton` (`selectableGroup` en el
  contenedor); toque ≥ 48 dp; animación corta de escala al elegir.
- Expone también `fun estiloDe(visual: TemaVisual, oscuro: Boolean): EstiloVisual` (en `Tema.kt` o acá) para que la
  miniatura y otros puedan pedir la paleta de un modo que no es el actual.

## Reglas

- Sólo APIs estables de Compose (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer
  intento. Nada de colores sueltos fuera de las paletas y de `MaterialTheme.colorScheme`/`LocalEstiloVisual`.
- Textos en **español neutro, de tú**. `contentDescription` donde comunique algo. Un `@Preview` por archivo.
- Rendimiento: las miniaturas dibujan con `Canvas` y una sola animación infinita por tarjeta; sin asignar objetos en
  cada cuadro.

## Formato de la respuesta

Sólo los archivos, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/tema/Tema.kt ===
<contenido completo>
=== FIN ===
=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/tema/SelectorTemaVisual.kt ===
<contenido completo>
=== FIN ===

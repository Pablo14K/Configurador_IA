# Encargo a Gemini: la bienvenida de Configurador IA (fase 6)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta.

Configurador IA es una app de Android (Kotlin + Jetpack Compose + Material 3) que arma, con opciones combinables, la guía
de cómo tiene que trabajar un agente de IA y la entrega en un .zip. Leé `docs/IDEA.md` (puntos 1, 2 y 6), el tema
`app/src/main/kotlin/ia/configurador/app/ui/tema/Tema.kt` y los componentes de
`app/src/main/kotlin/ia/configurador/app/ui/componentes/` (sobre todo `Espaciado.kt`, `TarjetaSeleccionable.kt` y
`EstadoVacio.kt`), para seguir el mismo estilo.

## Qué te toca

Un solo archivo, `app/src/main/kotlin/ia/configurador/app/ui/componentes/Bienvenida.kt` (paquete
`ia.configurador.app.ui.componentes`), con la pantalla que se ve **la primera vez** que se abre la app:

- `@Composable fun Bienvenida(onTerminar: () -> Unit, modifier: Modifier = Modifier)`: tres páginas que se pasan
  deslizando (`HorizontalPager` de `androidx.compose.foundation.pager`) o con los botones; indicador de puntos; «Saltar»
  arriba a la derecha; abajo «Siguiente» y, en la última, «Empezar». El estado del pager es puramente visual
  (`rememberPagerState`); al terminar o saltar llama a `onTerminar`.
- **Página 1 · Qué es**: «Arma cómo trabaja tu IA». Una línea: elige opciones, combínalas y llévate un .zip listo para
  instalar en Claude Code, Codex, Gemini, Cursor y más.
- **Página 2 · Cómo funciona**: los 6 pasos en una lista visual compacta (IA · Objetivo · Módulos · Herramientas · Vista
  previa · Exportar), cada uno con su ícono y media línea; y que lo técnico queda en desplegables «Opciones avanzadas».
- **Página 3 · Tu privacidad**: la app no usa Internet; lo que escribes queda en el teléfono; el zip no lleva
  credenciales; las reglas ordenan la forma de trabajo y **no tocan la seguridad de la IA**.
- Cada página con una ilustración hecha con íconos de `androidx.compose.material.icons` (`Icons.Outlined`,
  `Icons.AutoMirrored`; está `material-icons-extended`) dentro de formas con los colores del tema — nada de imágenes.
- Material 3, sólo `MaterialTheme.colorScheme` (nada de colores sueltos), tokens de `Espacio`, toques ≥ 48 dp,
  `contentDescription` en español donde comunique algo, que entre bien en 360 dp de ancho y en modo oscuro, animaciones
  cortas. Textos en **español neutro, de tú**.
- Un `@Preview` envuelto en `TemaConfigurador(colorDinamico = false) { … }`.

APIs estables de Compose (BOM 2026.11.01); si alguna es experimental, el `@OptIn` correspondiente. Imports completos.
Que compile al primer intento.

## Formato de la respuesta

Sólo el archivo, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/Bienvenida.kt ===
<contenido completo>
=== FIN ===

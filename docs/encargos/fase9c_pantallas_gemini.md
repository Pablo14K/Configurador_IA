# Encargo a Gemini: rediseño de las pantallas con los temas y efectos vivos (fase 9c)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta.

Configurador IA (Android, Kotlin + Jetpack Compose + Material 3, BOM 2026.11.01, minSdk 26) arma, con opciones
combinables, la guía de trabajo de un agente de IA y la entrega en un .zip. El usuario pidió un **rediseño más acorde a lo
que la app ofrece** (piezas que se combinan, se arman en pasos y se empaquetan), **vivo en todo momento** y con los temas
Normal, Codex, Claude y Gemini. «Que vuele la imaginación.» Ya están hechos (leelos, **no los cambies**):

- `ui/tema/Tema.kt`, `ui/tema/EstiloVisual.kt` (`LocalEstiloVisual`: `visual`, `oscuro`, `animaciones`, `acentos`,
  `fondoBase`, `tipografiaTitulos`) y `ui/tema/SelectorTemaVisual.kt`.
- `ui/efectos/FondoVivo.kt` (`FondoVivo`), `ui/efectos/Carga.kt` (`IndicadorCarga`, `BarraCargaViva`) y
  `ui/efectos/Movimiento.kt` (`rebote`, `aparecer`, `bordeVivo`, `brilloCarga`, `TextoVivo`, `Celebracion`, `PulsoVivo`).

El director conecta en paralelo lo estructural: `FondoVivo` detrás de todas las pantallas (los `Scaffold` quedan con fondo
transparente), las transiciones entre pantallas, el selector de tema en Ajustes y los indicadores de carga. **A vos te toca
el rediseño visual de estos archivos** (rutas relativas a `app/src/main/kotlin/ia/configurador/app/`); leé cada uno
entero antes, porque **su comportamiento, sus firmas públicas, sus textos funcionales y su accesibilidad se conservan**
(hay pruebas que buscan textos y descripciones):

1. **`ui/PantallaInicio.kt`** (`PantallaInicio`, `ContenidoInicio`): un encabezado que cuente qué hace la app, con
   `TextoVivo` en el título y una ilustración animada hecha con formas y los acentos del modo: piezas o tarjetas que
   encajan y se empaquetan en un .zip (con `Canvas` o composables; sin imágenes). Las acciones principales con `rebote` y
   `PulsoVivo` en la principal; las configuraciones recientes y las plantillas con `aparecer(indice)`.
2. **`ui/componentes/TarjetaPerfil.kt`**, **`ui/componentes/TarjetaModulo.kt`** y
   **`ui/componentes/TarjetaSeleccionable.kt`**: `rebote` al tocar, `bordeVivo` cuando está elegida o activa, una franja o
   un brillo sutil con los acentos, y superficies con algo de transparencia (`surfaceContainer` con alfa ~0,9) para que se
   intuya el fondo vivo sin perder legibilidad.
3. **`ui/componentes/BarraPasos.kt`**: los pasos del editor como una «línea de montaje»: el tramo hecho se llena con el
   degradado de los acentos, el paso actual pulsa y el avance se anima.
4. **`ui/editor/PantallaCierre.kt`**: al terminar, `Celebracion` y una animación de «empaquetado» del .zip;
   «Descargar .zip» con `PulsoVivo`.
5. **`ui/componentes/EstadoVacio.kt`**: el ícono flota suavemente y el texto entra con `aparecer`.
6. **`ui/componentes/BarraPrincipalViva.kt`** (nuevo): `@Composable internal fun BarraPrincipalViva(elegida:
   SeccionPrincipal, onSeleccionar: (SeccionPrincipal) -> Unit)` para reemplazar `BarraPrincipal` de `ui/Aplicacion.kt`
   (miralo: `SeccionPrincipal` tiene `ruta`, `titulo` e `icono`): una barra inferior con un indicador que se desliza con
   resorte hasta la sección elegida, el ícono elegido con un pequeño rebote y los acentos del modo; mismas etiquetas,
   `Role.Tab` y toques ≥ 48 dp.

## Reglas

- Todo respeta `LocalEstiloVisual.current.animaciones` (los efectos de la biblioteca ya lo hacen; lo que animes vos,
  también).
- Inspiración, no imitación: nada de logos ni formas que copien la marca de cada empresa.
- Nada de colores sueltos: `MaterialTheme.colorScheme` y `LocalEstiloVisual`. Tokens de `Espacio`, `Formas`.
- Que entre en 360 dp de ancho, en claro y oscuro, en los cuatro modos. Textos en español neutro, de tú.
- Sólo APIs estables (si alguna es experimental, su `@OptIn`). Imports completos. Que compile al primer intento.
- Rendimiento: nada de bucles extra por cada tarjeta de una lista larga (usá los modificadores de la biblioteca, que ya
  están pensados para eso); las animaciones infinitas sólo en lo que se ve una vez (encabezado, cierre, barra).

## Formato de la respuesta

Sólo los archivos completos, así (sin texto antes ni después, sin bloques de Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/PantallaInicio.kt ===
<contenido completo>
=== FIN ===
(y lo mismo para cada archivo de la lista)

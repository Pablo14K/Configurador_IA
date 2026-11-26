# Encargo a Gemini: componentes visuales de Configurador IA (fase 3)

No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos. No escribas en el disco:
devolvé todo en la respuesta.

## Contexto

Configurador IA es una app de Android (Kotlin + Jetpack Compose + Material 3) que arma, con opciones combinables, la guía
de cómo tiene que trabajar un agente de IA y la entrega en un .zip. Leé `docs/IDEA.md` (puntos 2, 3, 4 y 8) y
`app/src/main/kotlin/ia/configurador/app/ui/tema/Tema.kt`. La interfaz tiene que ser **clara, navegable y muy intuitiva**,
con un **modo avanzado** para quien quiere tocar lo técnico.

## Qué te toca

**Sólo cómo se ve**: componentes de Compose **sin estado de negocio**. Todo dato entra por parámetros (tipos simples:
`String`, `Boolean`, `Int`, `List<...>`, clases de datos chicas que definas en el mismo archivo) y todo evento sale por
callbacks (`onCambio`, `onClick`…). Nada de ViewModel, navegación, archivos, ni imports de `ia.configurador.motor`. Sólo
`remember` para lo puramente visual (expandir, animar). La lógica la escribe otro después.

## Archivos (paquete `ia.configurador.app.ui.componentes`, carpeta `app/src/main/kotlin/ia/configurador/app/ui/componentes/`)

1. `Espaciado.kt` — tokens de espaciado y formas (`Espacio.xs` … `Espacio.xl`, radios de tarjetas).
2. `BarraPasos.kt` — la barra de los 6 pasos del asistente (IA · Objetivo · Módulos · Herramientas · Vista previa ·
   Exportar): paso actual, pasos completos, tocar un paso para ir; que entre en un teléfono de 360 dp de ancho (en
   angosto, sólo números o íconos y el título del paso actual).
3. `TarjetaSeleccionable.kt` — tarjeta grande con ícono, título, descripción y estado elegido (borde y check), para
   elegir la IA principal y los objetivos; con variante de selección única y múltiple.
4. `TarjetaModulo.kt` — tarjeta de módulo que se expande: ícono, título, descripción, cuántas opciones activas tiene, una
   insignia si tiene conflictos, y un `content` para las filas de opciones.
5. `FilasOpcion.kt` — una fila por tipo de opción, todas con título, un ícono «¿qué hace esto?» que despliega la ayuda,
   una marca «Avanzada» cuando corresponde y, si `mostrarObligacion` es `true`, un selector compacto de obligación
   (Siempre / Preferentemente / Si conviene):
   - `FilaInterruptor` (Switch).
   - `FilaUnica` (lista de valores con radio; si son 2 o 3 y cortos, botones segmentados).
   - `FilaMultiple` (FilterChips que bajan de renglón).
   - `FilaNumero` (− valor + con mínimo, máximo y unidad).
   - `FilaTexto` (campo de texto con el ejemplo como placeholder).
6. `Avisos.kt` — `BannerConflicto` (dos opciones que chocan, con acciones «Quedarme con A» / «Quedarme con B»),
   `BannerSugerencia` (con «Activar» y «Descartar»), `BannerAviso` (informativo), y un chip contador de avisos para la
   barra superior.
7. `VistaPreviaArchivo.kt` — pestañas desplazables con el nombre de cada archivo del zip, el contenido en letra
   monoespaciada seleccionable y con scroll, los tokens estimados del archivo y un botón «Copiar» (callback).
8. `EstadoVacio.kt` — ícono, título, texto y una acción.
9. `TarjetaPerfil.kt` — elemento de «Mis configuraciones»: nombre, IA principal, fecha de modificación, cantidad de
   reglas, y un menú (Duplicar, Exportar, Renombrar, Borrar).

## Cómo tiene que verse

- Material 3 con el esquema de color del tema (color dinámico en Android 12+, índigo `#3D4FD6` si no). Nada de colores
  sueltos: siempre `MaterialTheme.colorScheme`.
- Tarjetas con esquinas de 16 a 24 dp, aire generoso, jerarquía clara (título, descripción en `onSurfaceVariant`).
- Toques de al menos 48 dp; `contentDescription` en español en cada ícono que comunique algo; legible en modo oscuro.
- Animaciones suaves y cortas al expandir (`animateContentSize`, `AnimatedVisibility`).
- Íconos de `androidx.compose.material.icons` (`Icons.Filled`, `Icons.Outlined`, `Icons.AutoMirrored` para los que
  tienen dirección); está `material-icons-extended`.
- Textos de la interfaz en **español neutro, de tú** («Elige la IA que vas a usar»), sin voseo.
- Un `@Preview` por componente con datos de ejemplo realistas (módulos «Calidad», «Delegación»; opciones como «Revisión
  adversarial obligatoria»), envuelto en `TemaConfigurador(colorDinamico = false) { … }`.

## Restricciones técnicas

Kotlin 2.4, Compose BOM 2026.11.01 (Material 3 estable). Usá sólo APIs estables de `androidx.compose.material3`,
`androidx.compose.foundation`, `androidx.compose.animation` y `androidx.compose.ui`; si una API es experimental, marcá la
función con el `@OptIn` que corresponde. Imports completos y explícitos. Que compile al primer intento: revisá cada
import y cada firma antes de responder.

## Formato de la respuesta

Sólo los archivos, uno detrás del otro, así (sin texto antes ni después, sin bloques de código Markdown):

=== ARCHIVO: app/src/main/kotlin/ia/configurador/app/ui/componentes/Espaciado.kt ===
<contenido completo del archivo>
=== FIN ===

# Encargo: lo avanzado como desplegable (fase 3, pedido del usuario)

Pedido del usuario: «Las partes avanzadas deberían ser opciones desplegables; en ellas estarían el número de tokens de
umbral y los archivos específicos que no se leen, porque son más técnicas y hace falta saber qué son». Hoy las opciones
avanzadas quedan **escondidas** hasta prender el interruptor general «Avanzado» del editor. Tienen que estar **siempre
disponibles**, pero **plegadas** en un desplegable dentro de cada módulo, debajo de las opciones básicas.

Leé antes: `app/src/main/kotlin/ia/configurador/app/ui/editor/` (`PasoModulos.kt`, `PasoHerramientas.kt`,
`PasosIniciales.kt`, `PasosExportacion.kt`, `PantallaEditor.kt`), los componentes de `ui/componentes/` (sobre todo
`TarjetaModulo.kt`, `FilasOpcion.kt` y `Espaciado.kt`, para seguir su estilo) y `app/src/test/kotlin/ia/configurador/app/CapturasTest.kt`.
El catálogo (`motor/src/main/resources/catalogo/catalogo.json`) ya está reclasificado: `avanzada` marca sólo lo técnico.

## Qué podés tocar

- `app/src/main/**` y `app/src/test/**`. **No toques** `motor/` (ni el catálogo), `docs/`, `gradle/`, los
  `build.gradle.kts`. **No hagas commit.**

## Qué se hace

1. **Componente nuevo** `ui/componentes/SeccionAvanzada.kt`: `SeccionAvanzada(titulo: String = "Opciones avanzadas",
   descripcion: String, cantidad: Int, activas: Int, expandida: Boolean, onCambioExpandida: (Boolean) -> Unit,
   modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit)`. Una fila tocable de al menos 48 dp
   con un ícono (`Icons.Outlined.Tune`), el título, «N opciones · M activas» y un chevron que gira; debajo, en una línea,
   la descripción (por ejemplo «Para quien conoce lo técnico: umbrales, archivos y comandos.»). El contenido se despliega
   con `AnimatedVisibility`. Accesible: rol de botón y `stateDescription` «desplegado» / «plegado». Mismo estilo que
   `TarjetaModulo` (colores del tema, `Espacio`, nada de colores sueltos). Con su `@Preview`.
2. **Paso Módulos**: cada `TarjetaModulo` muestra primero las opciones **no** avanzadas y, si el módulo tiene avanzadas,
   al final una `SeccionAvanzada` con ellas (dentro del desplegable, las filas van **sin** la marca «Avanzada», porque ya
   están en su sección). El estado plegado/desplegado se recuerda por módulo (`rememberSaveable` con el id del módulo).
   Empieza **desplegado** si el interruptor general «Avanzado» está prendido, o si alguna opción avanzada del módulo
   aparece en un conflicto, un faltante o una sugerencia; si no, plegado. El conteo de opciones activas de la tarjeta
   incluye las avanzadas.
3. **Paso Herramientas**: por cada herramienta elegida, básico: «Incluir cómo instalarla» y «Modo». En una
   `SeccionAvanzada` titulada «Modelo y razonamiento»: el modelo fijo, el razonamiento fijo y la tabla de usos por caso,
   **editable siempre** (cada fila con su modelo y su razonamiento), no sólo con el interruptor general.
4. **Paso IA**: los destinos extra en una `SeccionAvanzada` titulada «Exportar también para otras IAs», siempre
   disponible.
5. **Paso Exportar**: básico: el nombre del zip y los botones «Guardar .zip» y «Compartir». En una `SeccionAvanzada`: el
   formato del instalador, incluir perfil, incluir porqués y la lista de archivos con casillas.
6. El interruptor general «Avanzado» sigue mostrando el selector de obligación de cada opción y hace que todos los
   desplegables empiecen abiertos.

## Capturas (las corre el director)

En `CapturasTest`: `editor_3_modulos` con un módulo que tenga avanzadas y su desplegable **plegado**;
`editor_3_modulos_desplegado` con el módulo «Consumo y avisos» desplegado mostrando el umbral de tokens (y otro con los
archivos que no se leen, del módulo de datos, si entra en la misma captura o en una aparte `editor_3_datos_desplegado`);
`editor_4_herramientas` con «Modelo y razonamiento» desplegado; `editor_6_exportar` con lo básico y el desplegable
plegado. Las demás capturas se conservan. Si alguna prueba de `EditorViewModelTest` depende de lo que cambia, ajustala.

## Reglas

- No podés correr Gradle (tu sandbox no tiene sockets). Escribí para que compile al primer intento: imports completos,
  APIs estables de Material 3 (BOM 2026.11.01), `@OptIn` donde haga falta. Releé cada archivo.
- Textos en español neutro, de tú. Nada de lógica de reglas en la app.

## Qué responder

Los archivos que cambiaste y cualquier decisión que tomaste donde el encargo no decía.

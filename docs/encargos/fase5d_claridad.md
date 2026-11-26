# Encargo: que cada pantalla diga qué pide y para qué (pedidos del usuario, con capturas)

Tres pedidos del usuario tras probar la app en su teléfono:

1. Sobre el desplegable «Ajustes del perfil» (Variables con «Nombre de la variable / Valor / Agregar variable»,
   Prioridades, «Qué se delega y a quién»): «Este apartado no se entiende, es confuso».
2. Sobre el diálogo «Áreas delicadas» con un campo «Valor»: «¿Qué se supone que coloque ahí?».
3. Sobre «Usos por caso» de una herramienta (cada caso con dos desplegables y una nota, todo abierto): «Cada caso puedes
   ponerlo como desplegable, así el usuario podrá ver mejor a qué corresponde y la lista no será larga».

Leé antes: `modelo/Catalogo.kt` (**campo nuevo `Opcion.sugerencias`**), `modelo/Perfil.kt`, `Motor.kt`, `reglas/*`,
`catalogo/ValidadorCatalogo.kt`, y en la app `ui/editor/*` (sobre todo `CamposAvanzadosPerfil.kt`, `PasoModulos.kt`,
`PasosIniciales.kt`, `PasoHerramientas.kt`, `AvisosEditor.kt`, `PantallaEditor.kt`), `estado/EditorViewModel.kt` y
`ui/componentes/*` (`SeccionAvanzada`, `FilasOpcion`, `TarjetaModulo`).

## Qué podés tocar

`motor/src/main/kotlin/**` salvo `modelo/` y el catálogo; `motor/src/test/**`; `app/src/main/**`; `app/src/test/**`.
**No hagas commit.**

## 1. Se desarma «Ajustes del perfil»: cada cosa a su lugar, explicada

`CamposAvanzadosPerfil` deja de existir como bolsa; sus partes van donde tienen sentido, cada una con **una línea que
explica para qué sirve y qué pasa si se deja vacía**:

- **Paso 1 → tarjeta «Datos de tu proyecto»** (opcional): «Nombre del proyecto» (`{{proyecto}}`; de ejemplo, el nombre de
  la configuración) y «Rama principal» (`{{rama}}`; de ejemplo, `main`), cada una diciendo qué reglas activas la usan
  («La usan: Rama de trabajo, Commit al terminar») o «Ninguna regla activa la usa todavía». Debajo, un desplegable
  «Otros datos» que explica «Si una regla tuya usa {{dato}}, aquí le das valor», muestra ya creados los campos de las
  variables que las reglas usan y no tienen valor (de los avisos VARIABLE) y permite agregar otra.
- **Módulo «Qué manda ante un conflicto»** (paso 3): un desplegable «Ordenar a mano» dentro de su tarjeta: «Si dos
  instrucciones chocan, la IA sigue este orden de arriba hacia abajo. Si lo dejas vacío, se usa el orden elegido arriba.»
  Con «Empezar con el orden sugerido» y la lista reordenable que ya existe.
- **Paso 4 → tarjeta «Qué se delega y a quién»**: «Le dice a la IA qué trabajo hace ella y cuál pasa a cada herramienta o
  agente, con qué modelo y nivel.» Botón **«Armar la tabla con mis herramientas»**, que usa una función nueva del motor
  `Motor.delegacionSugerida(c, p): List<FilaDelegacion>` (en `reglas/`): una fila por cada uso de cada herramienta elegida
  (`HerramientaPerfil.usos`, o los `usosSugeridos` del catálogo), más, si la IA principal tiene modelos en el catálogo,
  «Buscar y leer archivos» → agente de lectura con su modelo más chico y nivel bajo, y siempre «Diseño, decisiones,
  revisión, commit y entrega» → director. Sin duplicar filas que ya estén. Si el perfil viene de una plantilla, sigue
  «Cargar la tabla de la plantilla». **Cada fila es un desplegable**: cerrada muestra «Situación → Quién · Modelo ·
  Nivel»; abierta, los campos y desplegables que ya existen, subir, bajar y quitar.

## 2. Ningún campo dice «Valor»

- `FilaTexto` y cualquier campo de una opción de texto: la etiqueta es **el título de la opción**; el texto de ejemplo
  dentro del campo es su `ejemplo`; debajo, su `ayuda`; y debajo, **las `sugerencias` como chips** que se tocan para
  sumarlas al texto separadas por coma (y se tocan otra vez para quitarlas; un chip se ve elegido si ya está en el texto).
- El diálogo que pide un texto para activar una opción (faltantes y sugerencias): título = título de la opción; una línea
  que diga por qué se pide (por ejemplo «"Tratamiento de las áreas delicadas" necesita saber cuáles son tus áreas
  delicadas»), el campo con su etiqueta, ejemplo y chips, y «Activar» habilitado sólo con texto.
- `ValidadorCatalogo`: las `sugerencias` sólo en opciones de texto, no vacías, sin repetir y de 60 caracteres o menos;
  la prueba que recorre los textos del catálogo con `ControlSeguridad` incluye las sugerencias.

## 3. Usos por caso plegados

En «Modelo y razonamiento» de cada herramienta, **cada caso es un desplegable**: cerrado, el nombre del caso y el resumen
«GPT 6.2 Sol · high»; abierto, el modelo, el razonamiento y la nota. «Notas de la herramienta» suma su explicación debajo:
«Algo que la IA tiene que saber de esta herramienta en tu equipo, por ejemplo: "sólo para el backend".»

## 4. Al terminar: «Descargar» y «Hacerlo más tarde»

Pedido del usuario: «Al finalizar la configuración de la skill debe mostrar la opción de descargar y debajo otra que diga
Hacerlo más tarde».

- El botón final del paso 6 («Listo») abre una pantalla de cierre «Tu configuración está lista» con un resumen (nombre, IA
  principal, cantidad de reglas y de archivos, tamaño estimado) y dos botones: **«Descargar .zip»** (principal, grande) y
  debajo **«Hacerlo más tarde»** (guarda, vuelve a Inicio y la configuración queda en Guardadas). Un enlace chico
  «Compartir» queda debajo.
- **Descargar** guarda el zip en la carpeta **Descargas** del teléfono sin pedir permisos: en Android 10 o más con
  `MediaStore.Downloads` (nombre sugerido `<nombre>.zip`; si existe, Android le agrega un número), y en Android 8 y 9,
  donde eso no existe, con el selector del sistema (`CreateDocument`). Al terminar, un mensaje «Se guardó en
  Descargas/<nombre>.zip» con «Abrir» (abre la carpeta o el archivo con un `Intent.ACTION_VIEW` si hay una app que lo
  abra) y, si falla, el motivo y qué hacer.
- En el menú de cada configuración (Inicio y Guardadas), «Exportar» pasa a llamarse **«Descargar»** y hace lo mismo.
- Sin permisos nuevos en el manifiesto (sin `WRITE_EXTERNAL_STORAGE`, sin Internet).

## Pruebas y capturas

`delegacionSugerida` (con Codex y Gemini, sin herramientas, sin filas repetidas); `EditorViewModel` (armar la tabla,
chips que suman y quitan, variables en el paso 1); capturas `editor_1_datos_proyecto`, `editor_3_prioridades`,
`editor_4_delegacion` (filas plegadas y una abierta), `editor_4_usos_plegados`, `texto_sugerencias`,
`dialogo_area_delicada`, `cierre_descargar`. Ajustá las capturas existentes que dependan de lo que se mueve.

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` y releé cada archivo. Las pruebas las
  corre el director.
- Expresiones regulares compatibles con ICU (`ExpresionesAndroidTest`).
- Textos en español neutro, de tú, cortos y concretos. Accesible (≥ 48 dp, `contentDescription`, `stateDescription` en
  los desplegables).

## Qué responder

Los archivos que cambiaste y dónde quedó cada parte de lo que antes estaba en «Ajustes del perfil».

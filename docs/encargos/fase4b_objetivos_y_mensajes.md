# Encargo: objetivos que se deshacen solos y menos mensajes (pedido del usuario, con capturas del teléfono)

El usuario probó la app en su teléfono y marcó esto (citas textuales):

- «Debajo sale un mensaje y encima otro donde da opción de ver (ESTO YA ES SOBRECARGA VISUAL MASIVA); elimina el mensaje de
  abajo del todo». En la captura se veían a la vez: un banner arriba, un snackbar «"Director + ayudantes" cambió 18
  opciones · Ver · Deshacer» y debajo otro snackbar «No se pudieron leer las configuraciones guardadas. Vuelve a abrir la
  app o importa una copia desde Inicio.».
- «Al presionar Ver sale una serie de mensajes que me avisa que se cambió cosas: ¿cómo se van a cambiar esas cosas si
  todavía no las seleccioné? Si habla de futuros pasos, déjalo más claro, porque ahora se entiende que desactivé casillas
  de la pantalla actual. Si son para futuras pantallas, puedes dejar un pequeño botón que diga Detalles, que aparece si el
  objetivo fue seleccionado. Esto es para quitar ese mensaje de Ver y Deshacer, que es visualmente feo.»
- «El mensaje de que QUITAR UN OBJETIVO NO DESHACE SUS CAMBIOS: debería poder deshacerse con sólo quitarle la selección; no
  hace falta obligar al usuario a buscar el botón Deshacer.»

Leé antes: `motor/.../reglas/Combinador.kt`, `reglas/Avisos.kt`, `modelo/Perfil.kt` (**campo nuevo `aportesObjetivos` y
clase `AporteObjetivo`**, escritos por el director para esto), `Motor.kt`, y en la app `estado/EditorViewModel.kt`,
`estado/BibliotecaViewModel.kt`, `ui/Aplicacion.kt`, `ui/editor/PasosIniciales.kt` (paso Objetivo),
`ui/editor/AvisosEditor.kt`, `ui/editor/PantallaEditor.kt`, `ui/PantallaBiblioteca.kt`, `ui/componentes/*`.

## Qué podés tocar

`motor/src/main/kotlin/**` salvo `modelo/` y el catálogo; `motor/src/test/**`; `app/src/main/**`; `app/src/test/**`.
**No hagas commit.**

## 1. Motor: quitar un objetivo deshace lo suyo

- `Combinador.aplicarObjetivo` registra en `perfil.aportesObjetivos[objetivoId]` la selección explícita que había antes de
  cada opción que toca (`JsonNull` si no había) y las herramientas que sumó porque no estaban. Si el objetivo ya estaba
  aplicado, no se vuelve a registrar.
- `Combinador.quitarObjetivo(c, p, objetivoId): ResultadoCombinacion` (y `Motor.quitarObjetivo`): saca el objetivo de
  `p.objetivos` y, por cada opción que el objetivo fija:
  - si el valor actual **ya no es** el que puso el objetivo, la persona lo cambió a mano: se respeta;
  - si otro objetivo que sigue elegido fija esa opción, queda el valor del último de ellos (en el orden de
    `p.objetivos`);
  - si no, vuelve al valor de `anteriores` (`JsonNull` → se borra la selección explícita y vuelve al valor por defecto);
  - múltiple: se quitan sólo los valores que sumó este objetivo y que no estaban antes ni los fija otro objetivo elegido.
  Herramientas de `herramientasAgregadas`: se quitan si ningún otro objetivo elegido las pide y la persona no les cambió
  nada (siguen como `HerramientaPerfil(id)`). Se borra su entrada de `aportesObjetivos`. Perfiles viejos sin aporte
  registrado: se revierten sólo las opciones que siguen con el valor del objetivo y que ningún otro objetivo fija (vuelven
  al valor por defecto).
- `Motor.detalleObjetivo(c, objetivoId): List<DetalleObjetivo>` con `DetalleObjetivo(moduloTitulo, opcionTitulo,
  valorLegible, paso: Int)` (interruptor → «Activada»/«Desactivada»; única → título del valor; múltiple → títulos unidos;
  número y texto → el valor; herramientas → «Herramienta» y su nombre, paso 4), en el orden del catálogo.
- Pruebas: aplicar y quitar devuelve el perfil original; con un cambio a mano en medio, ese cambio se conserva; dos
  objetivos que fijan la misma opción; múltiple; herramienta sumada y quitada; herramienta modificada que se conserva;
  perfil viejo sin aporte.

## 2. App: un solo mensaje por vez y sin «Ver / Deshacer» para objetivos

- Paso Objetivo: tocar un objetivo elegido lo **quita** con `Motor.quitarObjetivo` (sin snackbar). Se borra el banner
  «Quitar un objetivo no deshace sus cambios…».
- **Nada de snackbar** al aplicar un objetivo o una plantilla. En cambio, cada `TarjetaSeleccionable` de un objetivo
  **elegido** muestra un botón chico «Detalles» (sólo cuando está elegido) que abre una hoja compacta con el título
  «Qué prepara "<objetivo>"», una línea clara arriba: «Deja listas estas opciones para los próximos pasos. Las vas a ver
  marcadas en Módulos y Herramientas, y ahí puedes cambiarlas.», y la lista **agrupada por módulo**, una línea por opción
  («Cuándo delegar: Siempre que se pueda»), sin tarjetas grandes ni botones por línea; al pie, «Ver en Módulos» (va al
  paso 3). Para eso `TarjetaSeleccionable` puede recibir un parámetro opcional `accionSecundaria` (texto + callback) con
  valor por defecto nulo, sin cambiar su aspecto cuando no se usa.
- Los choques de objetivos y plantillas **no** van a la hoja de avisos (no son problemas).
- **Un solo mensaje a la vez**: los avisos al momento (resolver un conflicto, sacar un archivo del zip) usan un único
  `SnackbarHost` del editor; uno nuevo reemplaza al anterior. El mensaje de error de la biblioteca **nunca** se muestra
  encima del editor: los errores de Guardadas se muestran dentro de esa pantalla (en el lugar de la lista, con su porqué y
  qué hacer), y el editor no recibe snackbars de otras pantallas.
- El banner de error de la exportación sólo aparece cuando la exportación falló de verdad, una sola vez arriba del paso,
  con el motivo real (el mensaje estructurado del motor si lo hay) y no en los pasos 1 y 2, donde no se exporta nada.
- Pruebas: en `EditorViewModelTest`, elegir y quitar un objetivo deja el perfil como estaba y no emite aviso al momento;
  capturas `objetivo_detalles` (la hoja) y `editor_2_objetivo` con un objetivo elegido y su botón «Detalles».

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` y releé cada archivo. Las pruebas las
  corre el director.
- **Expresiones regulares**: en Android las interpreta ICU, más estricto que Java. Escapá `{` y `}` fuera de los
  cuantificadores; nada de `(?U)` ni `\p{java…}`. `ExpresionesAndroidTest` lo revisa.
- Todo en español neutro, de tú en los textos para la persona.

## Qué responder

Los archivos que cambiaste y cómo quedaron los casos de quitar un objetivo.

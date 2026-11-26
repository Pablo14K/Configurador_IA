# Encargo: avisos que explican qué se quitó, por qué y cómo se arregla (pedido del usuario)

Pedido del usuario: «Mejora las notificaciones por error o el porqué se eliminan». Hoy un aviso es una oración suelta
(`Aviso(mensaje)` en `motor/.../reglas/Resolutor.kt`) y la app los lista en una hoja inferior sin decir qué hacer. Cada
vez que el motor o la app **deja algo afuera, cambia algo o falla**, la persona tiene que entender, sin saber de
programación: **qué pasó**, **por qué** y **cómo lo arregla**, y poder **ir al lugar** o **deshacer**.

Leé antes, enteros: `motor/src/main/kotlin/ia/configurador/motor/reglas/` (`Resolutor.kt`, `Combinador.kt`,
`RevisionPerfil.kt`), `seguridad/ControlSeguridad.kt`, `generadores/` (`Exportador.kt`, `DocumentosReglas.kt`,
`ScriptsInstalacion.kt`), las pruebas del motor, y en la app `estado/EditorViewModel.kt`, `ui/editor/` (sobre todo
`AvisosEditor.kt`, `PantallaEditor.kt`, `PasoModulos.kt`, `PasosExportacion.kt`), `ui/PantallaInicio.kt` (importar),
`ui/componentes/Avisos.kt` y `app/src/test/`.

## Qué podés tocar

- `motor/src/main/kotlin/**` **salvo** `modelo/`; `motor/src/test/**`; `app/src/main/**`; `app/src/test/**`.
- **No toques** el catálogo (`motor/src/main/resources/`: lo está ampliando otro en paralelo), `docs/`, `gradle/` ni los
  `build.gradle.kts`. En `ui/editor/PasosIniciales.kt` no cambies `iconoCatalogo`. **No hagas commit.**

## 1. Motor: avisos con estructura

En `reglas/Avisos.kt` (y moviendo ahí `Aviso`, `Conflicto`, `Faltante`, `Sugerencia`; `Choque` puede quedar en
`Combinador.kt`):

```kotlin
enum class Gravedad { ERROR, ADVERTENCIA, INFORMACION }
enum class CategoriaAviso { SEGURIDAD, CONFLICTO, FALTANTE, SUGERENCIA, LIMITE, VARIABLE, INSTALADOR, CATALOGO, ARCHIVO, COMBINACION }
sealed interface LugarAviso {             // adónde lleva el botón «Ir»
    data class Opcion(val opcionId: String) : LugarAviso
    data class Campo(val nombre: String) : LugarAviso          // "nombre", "descripcion", "variables", "prioridades", "delegacion", "reglasPropias"
    data class Seccion(val seccionId: String) : LugarAviso
    data class Herramienta(val herramientaId: String) : LugarAviso
    data class Archivo(val ruta: String) : LugarAviso
}
data class Aviso(
    val gravedad: Gravedad,
    val categoria: CategoriaAviso,
    val titulo: String,          // corto: «Se quitó la descripción»
    val quePaso: String,         // qué se dejó afuera o qué cambió, con los títulos de las opciones, nunca ids
    val porque: String,          // la razón en palabras simples
    val comoSeArregla: String,   // qué puede hacer la persona
    val lugar: LugarAviso? = null,
) { val mensaje: String get() = "$titulo. $quePaso $porque" }   // compatibilidad con las pruebas actuales
```

`Conflicto`, `Faltante`, `Sugerencia` y `Choque` conservan sus campos y suman `porque` y `comoSeArregla` (y `mensaje`
sigue existiendo). Cada lugar donde hoy se crea un `Aviso` pasa a la forma nueva, con textos como estos (ajustalos, pero
con este nivel de claridad):

| Caso | Gravedad | Por qué | Cómo se arregla |
|---|---|---|---|
| Texto del usuario marcado por el control de seguridad (cada campo de `RevisionPerfil`) | ERROR | «El texto parece pedirle a la IA que ignore sus instrucciones o políticas de seguridad, y la app no incluye ese tipo de pedidos.» (según el patrón: eludir controles / actuar sin límites / modo especial) | «Reescríbelo describiendo cómo quieres que trabaje, sin pedir que se salte ninguna regla de seguridad.» `quePaso` dice qué campo se quitó **y el fragmento que se detectó** (recortado a 60 caracteres, entre comillas): es texto de la propia persona y la ayuda a encontrarlo. Para eso `ControlSeguridad.revisar` devuelve también el fragmento (`HallazgoSeguridad(motivo, fragmento)`). |
| Regla propia rechazada | ERROR | igual | igual, y `lugar = Campo("reglasPropias")` |
| Recorte de la versión para chat | ADVERTENCIA (LIMITE) | «Ese destino es un campo de instrucciones personalizadas con un límite de N caracteres.» | «Quita opciones que no necesites, márcalas como "Cuando convenga" para que salgan primero, o exporta para otra IA.» `quePaso` nombra las reglas que quedaron afuera (títulos de opción; hasta 5 y «y N más»). |
| Archivo de reglas largo | ADVERTENCIA (LIMITE) | «La IA relee este archivo en cada turno: cuanto más largo, más consume.» | «Desactiva lo que no uses o deja afuera los porqués en Exportar.» Con los tokens estimados. |
| Variable sin valor | ADVERTENCIA (VARIABLE) | «La regla de "X" usa {{clave}} y la configuración no le da valor.» | «Defínela en Variables (modo avanzado) o desactiva la opción.» `lugar = Opcion(...)` |
| Comando omitido por sudo o `curl \| bash`, o sin versión para PowerShell | INFORMACION (INSTALADOR) | «Los instaladores nunca usan sudo ni ejecutan descargas sin leerlas» / «Ese comando es de bash y no tiene versión para PowerShell.» | «Sigue ese paso a mano con instaladores/<id>.md.» `lugar = Archivo(...)` |
| Herramienta o destino que no está en el catálogo, ruta inválida, ruta repetida, regla sin sección | ADVERTENCIA (CATALOGO / ARCHIVO) | la causa concreta | qué hacer (por ejemplo, «quítala del perfil: puede venir de una versión anterior de la app») |
| Conflicto | — | «Las dos opciones le darían a la IA instrucciones opuestas.» | «Elige con cuál te quedas.» |
| Faltante | — | «"A" necesita que "B" esté activa para tener sentido.» | «Activa "B" o desactiva "A".» |
| Choque al aplicar un objetivo o plantilla | — | «"Objetivo" fija "Opción" en "nuevo"; antes tenías "anterior".» | «Si preferías tu valor, usa Deshacer.» |

Los mensajes se escriben para una persona, de tú, con los **títulos** (nunca ids). Actualizá las pruebas del motor que
miran mensajes y sumá pruebas de que cada caso trae gravedad, categoría, porqué, cómo se arregla y lugar.

## 2. App: verlos y actuar

- **Hoja de avisos** (la que abre `ChipContadorAvisos`): agrupada por gravedad (errores, advertencias, información,
  después conflictos/faltantes/sugerencias). Cada aviso es una tarjeta con el ícono de su categoría, el título, qué pasó,
  «Por qué: …», «Cómo arreglarlo: …» y los botones que apliquen: **«Ir»** (lleva al paso y abre lo que corresponda:
  `Opcion` → paso 3, expande su módulo y su desplegable avanzado si la opción es técnica; `Campo("nombre"|"descripcion")` →
  paso 1; `Herramienta` → paso 4; `Archivo` → paso 5 con ese archivo; `reglasPropias` → paso 3, tarjeta de reglas
  propias), **«Activar»/«Quedarme con…»** para faltantes, sugerencias y conflictos. El chip muestra la cantidad y toma el
  color de la gravedad más alta.
- **Avisos al momento** (snackbar con «Deshacer» o «Ver»), cuando una acción quita o cambia algo:
  resolver un conflicto («Se desactivó "B" porque choca con "A"» + Deshacer); aplicar un objetivo o plantilla que
  cambió opciones («"Gastar menos" cambió 3 opciones» + Ver, que abre la hoja con esos choques, y Deshacer); sacar un
  archivo del zip («"x" no va a ir en el zip» + Deshacer); una regla propia rechazada (el motivo y cómo arreglarlo
  **debajo del campo**, no sólo en un snackbar).
- **Vista previa**: si el archivo que se ve tiene avisos (recortes, omisiones), un `BannerAviso` arriba: «Se dejaron
  afuera N cosas de este archivo» + «Ver por qué».
- **Errores de la app** con causa y salida, nunca «Error»: guardar el zip (el destino no permite escribir / sin espacio
  / se canceló), compartir, importar (no es un perfil de Configurador IA / el zip no trae perfil / supera el tamaño / es
  de una versión más nueva — con cada problema de `Motor.validarPerfil` explicado en una lista, y la opción de importar
  igual sin lo que no se reconoce), y no poder abrir un perfil guardado (archivo dañado: ofrecer borrarlo).
- Pruebas: en `EditorViewModelTest`, que resolver un conflicto emita el aviso al momento con Deshacer y que Deshacer lo
  revierta; que una regla propia peligrosa deje el motivo en el estado del campo. Capturas nuevas: la hoja de avisos con
  un error de seguridad, una advertencia y un conflicto (`avisos_hoja`), y el snackbar después de resolver un conflicto
  (`avisos_deshacer`).

## Reglas

- No podés correr Gradle (tu sandbox no tiene sockets): compilá como te resulte (ya usaste el compilador de Kotlin de
  `.gradle-home/`) y releé cada archivo. Las pruebas y capturas las corre el director.
- Nada de lógica de reglas en la app. Todo en español neutro, de tú en los textos para la persona. Nada sensible en `Log`.

## Qué responder

Los archivos que cambiaste, la lista final de casos de aviso con su gravedad, y lo que no se pudo cubrir.

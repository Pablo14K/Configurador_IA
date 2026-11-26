# Encargo: objetivos y módulos agrupados por categoría (pedido del usuario)

El catálogo pasa a tener categorías (`Catalogo.categorias`, `Modulo.categoria`, `Objetivo.categoria` en
`motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt`): «General», «Programación» y «Documentos y escritura».
Otro las está cargando en el catálogo **en paralelo**; hasta que termine, el catálogo no trae categorías y la app tiene que
funcionar igual (un solo grupo, como hoy). Los objetivos pasan de 6 a unos 18 y los módulos de 25 a unos 35: sin agrupar,
las listas quedan larguísimas. El usuario prefiere los desplegables para que «la lista no sea larga».

Leé antes: `modelo/Catalogo.kt`, `catalogo/ValidadorCatalogo.kt`, y en la app `ui/editor/PasosIniciales.kt` (paso
Objetivo), `ui/editor/PasoModulos.kt`, `ui/editor/PantallaEditor.kt`, `estado/EditorViewModel.kt`, `ui/componentes/*`
(`SeccionAvanzada`, `TarjetaModulo`, `TarjetaSeleccionable`) y `app/src/test/`.

## Qué podés tocar

`motor/src/main/kotlin/ia/configurador/motor/catalogo/ValidadorCatalogo.kt` y sus pruebas; `app/src/main/**`;
`app/src/test/**`. **No toques** el catálogo JSON, `modelo/`, `docs/`, `gradle/` ni los `build.gradle.kts`. **No hagas
commit.**

## Qué se hace

1. **Validador**: ids de categoría únicos; si hay categorías, cada `Modulo.categoria` y `Objetivo.categoria` no vacío
   tiene que existir; títulos no vacíos. Pruebas.
2. **Paso Objetivo**: los objetivos agrupados por categoría (en su `orden`), cada grupo en un **desplegable** con su
   ícono, título, descripción y «N objetivos · M elegidos». Abiertos al empezar: los grupos con algún objetivo elegido; si
   no hay ninguno elegido, todos plegados salvo el primero. Las tarjetas y el botón «Detalles» siguen igual.
3. **Paso Módulos**: los módulos agrupados por categoría, cada grupo en un desplegable con su título, «N módulos · M
   opciones activas» y la insignia de conflictos si alguno de sus módulos tiene. Abiertos al empezar: los grupos con
   opciones activas o con conflictos/faltantes; los demás plegados. «Ir» desde un aviso abre el grupo y el módulo. Las
   reglas propias y el orden de prioridades quedan donde están.
4. Sin categorías en el catálogo: todo se ve como hoy (sin el nivel de grupo).
5. El estado plegado/desplegado de cada grupo se recuerda mientras el editor está abierto (`rememberSaveable`).
6. Pruebas en `EditorViewModelTest` si hace falta estado nuevo, y capturas `editor_2_objetivos_grupos` y
   `editor_3_modulos_grupos` armadas con un catálogo de prueba que tenga categorías (copiá el catálogo incluido y asignale
   categorías en la prueba, sin tocar el JSON).

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` y releé cada archivo. Las pruebas las
  corre el director.
- Expresiones regulares compatibles con ICU; APIs disponibles desde Android 8 (hay lint `NewApi`).
- Textos en español neutro, de tú. Accesible (≥ 48 dp, `stateDescription` en los desplegables).

## Qué responder

Los archivos que cambiaste y cómo se ve cada paso con y sin categorías.

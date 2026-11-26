# Encargo: el modo avanzado a fondo (fase 4)

El modo avanzado ya tiene variables, prioridades, delegación, porqués y edición de secciones
(`app/.../ui/editor/CamposAvanzadosPerfil.kt`, `PasoModulos.kt`), pero con campos de texto libre. Hay que llevarlo al
nivel del resto de la app: que quien sabe lo que quiere configure lo técnico **sin escribir a mano lo que la app ya
sabe** (modelos, niveles, quién), y sin perder nada.

Leé antes: `docs/IDEA.md` (puntos 5.4 y 8), `CLAUDE.md`, `app/src/main/kotlin/ia/configurador/app/` (sobre todo
`estado/EditorViewModel.kt`, `ui/editor/*`, `ui/PantallaAjustes.kt`, `ui/Aplicacion.kt`, `ConfiguradorApp.kt`,
`estado/AjustesViewModel.kt`), los componentes de `ui/componentes/` (usalos: `SeccionAvanzada`, `TarjetaModulo`, filas,
avisos) y del motor `Motor.kt`, `modelo/`, `reglas/Avisos.kt` y `reglas/Resolutor.kt`.

## Qué podés tocar y qué no

- **Podés**: `app/src/main/**` y `app/src/test/**` **salvo** `ui/PantallaInicio.kt`, `ui/PantallaBiblioteca.kt`,
  `estado/BibliotecaViewModel.kt`, `datos/ArchivosPerfil.kt` y `datos/RepositorioPerfiles.kt` (los toca otro en
  paralelo); en el motor, **sólo** un archivo nuevo `motor/src/main/kotlin/ia/configurador/motor/catalogo/CatalogoPropio.kt`
  y su prueba en `motor/src/test/kotlin/`.
- **No toques**: `Motor.kt`, el resto del motor, el catálogo, `docs/`, `gradle/`, los `build.gradle.kts`. **No hagas commit.**

## Qué se hace

1. **Delegación** (tabla «Qué se delega y a quién»): cada fila con «Situación» (texto), **«Quién»** (desplegable:
   «Director», cada herramienta del perfil por su nombre, «Agente de lectura», «Agente de apoyo», «Agente ejecutor», u
   «Otro…» con texto), **«Modelo»** (desplegable con los modelos que correspondan: los de la herramienta elegida; para
   director y agentes, los de la IA principal del catálogo; siempre con «Otro…» de texto libre), **«Razonamiento»**
   (desplegable con los niveles de ese modelo, o texto si el modelo es «Otro») y «Nota». Subir, bajar y quitar filas;
   «Agregar fila»; y **«Cargar la tabla sugerida»** si el perfil viene de una plantilla que la trae (la de la plantilla
   aplicada o, si no hay, ninguna). Lo que se guarda sigue siendo `FilaDelegacion` (ids de modelo y niveles como texto).
2. **Prioridades**: lista reordenable (subir/bajar/quitar/agregar). Si está vacía, un botón «Empezar con el orden del
   catálogo» que copia el texto de las reglas que hoy salen en la sección `prioridades` para el destino principal.
3. **Editar secciones desde la vista previa** (paso 5, en modo avanzado): un botón «Editar secciones» que abre la lista
   de secciones resueltas del destino principal; cada una con «Editar» (abre un editor de texto de pantalla completa con
   **el texto generado** de esa sección ya cargado), «Volver al generado» si está editada, y una marca visible «Editada a
   mano» en la lista. Lo que se guarda es `Perfil.ediciones[seccionId]`. Si el control de seguridad rechaza el texto, el
   aviso estructurado (`Aviso`) se muestra debajo del editor y no se guarda.
4. **JSON del perfil** (avanzado, desde el menú de la barra superior del editor): ver el JSON (`Motor.perfilAJson`),
   copiarlo, y **editarlo**: al aplicar se parsea con `Motor.perfilDesdeJson` y se valida con `Motor.validarPerfil`; si
   no se puede leer o tiene problemas, se muestran explicados (qué, por qué, cómo arreglarlo) y no se aplica; si se aplica,
   entra en la pila de deshacer.
5. **Modelos propios** (los modelos cambian cada pocas semanas): en `CatalogoPropio.kt`, `@Serializable data class
   ModelosPropios(val herramientas: Map<String, List<Modelo>> = emptyMap(), val ias: Map<String, List<Modelo>> = emptyMap())`
   y `fun combinar(c: Catalogo, propios: ModelosPropios): Catalogo` (agrega los modelos a cada herramienta o IA; si un id
   ya existe lo reemplaza; ignora herramientas o IAs que no existan) y `fun validar(propios): List<String>` (ids no vacíos
   ni repetidos, al menos un nivel de razonamiento, niveles sin repetir), con su prueba. En la app:
   `datos/ModelosPropios.kt` (un JSON en `filesDir`, escritura atómica), el catálogo de `ConfiguradorApp` pasa a ser
   `combinar(incluido, propios)` y se recarga al cambiar; en **Ajustes**, una entrada «Modelos propios» (pantalla nueva
   con su ruta) que lista por herramienta e IA los modelos del catálogo (sólo lectura, con su fecha `verificadoEl`) y los
   propios (agregar, editar, borrar con Deshacer): id, nombre, niveles de razonamiento como chips que se agregan y quitan,
   ventana de contexto opcional, nota y fecha de verificación (hoy por defecto). Los desplegables de modelos del editor
   (herramientas y delegación) los muestran junto a los del catálogo.
6. **Pruebas**: `EditorViewModelTest`: reordenar delegación y prioridades; cargar el orden del catálogo; editar una
   sección y volver al generado; JSON inválido no se aplica y deja el motivo; JSON válido se aplica y se deshace.
   `ModelosPropios` en una carpeta temporal. Capturas: `avanzado_delegacion`, `avanzado_secciones`, `avanzado_json`,
   `ajustes_modelos`.

## Reglas

- No podés correr Gradle (tu sandbox no tiene sockets): compilá como te resulte (ya usaste el compilador de Kotlin de
  `.gradle-home/`) y releé cada archivo. Las pruebas las corre el director.
- Nada de lógica de reglas en la app: el motor decide. Textos en español neutro, de tú. Accesible (≥ 48 dp,
  `contentDescription`).

## Qué responder

Los archivos que cambiaste y las decisiones donde el encargo no decía.

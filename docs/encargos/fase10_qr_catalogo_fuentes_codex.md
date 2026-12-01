# Encargo a Codex: QR, catálogo actualizable y skills de otras fuentes (fase 10)

Configurador IA (Android, Kotlin + Compose; módulos `:motor` y `:app`). Pedidos del usuario del 01/12/2026: compartir una
configuración por **QR sin Internet**, **actualizar el catálogo de skills sin sacar otro APK** y sumar **skills de fuentes
que no sean GitHub**. Leé antes `CLAUDE.md`, `docs/CONTINUAR.md` («Catálogo de skills de terceros») y
`motor/src/main/kotlin/ia/configurador/motor/modelo/SkillsCatalogo.kt` (el contrato, ya actualizado por el director con el
campo `fuente`; **no lo cambies**).

## Qué podés tocar

`motor/src/main/kotlin/**` salvo `modelo/`; `motor/src/test/**`; en la app `datos/**`, `ui/PantallaSkills.kt`,
`ui/CatalogoSkillsUi.kt`, `ui/componentes/TarjetaSkill.kt` y `app/src/test/**`. **No toques** los JSON del catálogo,
`modelo/`, `ui/legal/`, `ui/componentes/Bienvenida.kt`, `ui/Aplicacion.kt`, `docs/`, `gradle/` ni los `build.gradle.kts`
(la dependencia `com.google.zxing:core:3.5.3` ya está agregada y descargada en `.gradle-home/`). **No hagas commit.**

## 1. Skills de otras fuentes (motor y red)

- `importacion/UrlsSkills.kt`: la URL de cada archivo según `skill.fuente` (detalle en el comentario de `SkillsCatalogo.kt`):
  `github` → raw.githubusercontent.com; `gitlab` → gitlab.com/…/-/raw/{commit}/…; `codeberg` →
  codeberg.org/…/raw/commit/{commit}/…; `huggingface` → huggingface.co/…/resolve/{commit}/… (con `datasets/` o `spaces/`
  delante si corresponde). Cada segmento codificado. Exponé `UrlsSkills.HOSTS` con los cuatro hosts exactos.
- `catalogo/CargadorSkills.kt` (`ValidadorSkills`): `fuente` dentro de esos cuatro valores; formato de `repositorio` según la
  fuente (GitLab admite subgrupos `grupo/subgrupo/proyecto`; Hugging Face admite el prefijo `datasets/` o `spaces/`); `enlace`
  que empiece con la página de esa fuente (`https://github.com/{repo}/`, `https://gitlab.com/{repo}/`,
  `https://codeberg.org/{repo}/`, `https://huggingface.co/{repo}/`) y con ese host exacto. Pruebas con un caso por fuente y
  casos inválidos.
- App, `datos/RedSkills.kt`: acepta sólo HTTPS a los hosts de `UrlsSkills.HOSTS`, sin seguir redirecciones (si una fuente
  redirige, es un error explicado: «La fuente redirigió el archivo: no se instala»), mismos tiempos y límites.
- `ui/componentes/TarjetaSkill.kt` y donde diga «Ver en GitHub»: «Ver en GitHub», «Ver en GitLab», «Ver en Codeberg» o «Ver
  en Hugging Face» según la fuente (las pruebas actuales buscan «Ver en GitHub» en skills de GitHub: que siga así).

## 2. Catálogo actualizable desde GitHub

- `datos/CatalogoSkillsRemoto.kt`: `REPOSITORIO_CATALOGO = "pablo14k/configurador-ia-catalogo"` (público; lo crea el
  usuario) y la URL `https://raw.githubusercontent.com/<repo>/main/skills_terceros.json`.
  `suspend fun buscarCatalogoNuevo(red: RedSkills, actual: CatalogoSkills, carpeta: File): ResultadoCatalogo` con:
  descarga con límite de 5 MB; `jsonMotor` decodifica; **`ValidadorSkills.validar` sin problemas**; `formato == 1`;
  `revisadoEl` posterior al actual (si no, `YaEsElUltimo`); como mucho 1000 skills; título y descripción de cada skill pasan
  el control de seguridad (`avisoTextoSkill` o `ControlSeguridad`); guarda de forma atómica en
  `carpeta/skills_terceros.json`. Resultados: `Actualizado(cantidad, revisadoEl)`, `YaEsElUltimo(revisadoEl)`,
  `SinConexion`, `Invalido(motivo)`. Nunca se borra el catálogo incluido.
- El cargador que hoy usa la app (`catalogoSkillsLocal` u homólogo) prefiere el descargado si existe, es válido y es más
  nuevo que el incluido; si no, el incluido. `fun volverAlCatalogoIncluido(carpeta)` borra el descargado.
- UI en la pestaña Skills (`PantallaSkills.kt` / `CatalogoSkillsUi.kt`): una línea discreta «Catálogo del 30/11/2026 · 400
  skills» con un botón «Buscar catálogo nuevo». Antes de conectarse, el mismo aviso de Internet de las descargas (generalizá
  `recordarAvisoDescargaSkill` para recibir el texto del aviso, sin cambiar lo que ya muestra para las skills); sin conexión,
  el diálogo «Sin conexión a Internet» con «Reintentar». El resultado en un mensaje («Catálogo actualizado: 420 skills, del
  15/12/2026», «Ya tienes el catálogo más nuevo», o el motivo si es inválido). Si se usa uno descargado, un botón «Volver al
  catálogo incluido». Que la lista se recargue sola tras actualizar.
- Pruebas con la red falsa: actualizado, ya es el último, inválido (validador, formato, texto peligroso, demasiado grande),
  sin conexión; el cargador elige bien entre incluido y descargado.

## 3. QR (lógica; la parte visual la diseña Gemini y la conecta el director)

`datos/QrPerfil.kt`:

```kotlin
sealed interface TextoQr { data class Listo(val texto: String, val bytes: Int) : TextoQr; data class DemasiadoGrande(val bytes: Int) : TextoQr }
fun Perfil.textoQr(): TextoQr          // "CIA1:" + base64url(deflate(json del perfil SIN skillsTerceros)); límite del QR versión 40-L
fun imagenQr(texto: String, ladoPx: Int): android.graphics.Bitmap   // ZXing QRCodeWriter, margen 2, corrección L
fun leerTextoQr(imagen: android.graphics.Bitmap): String?            // ZXing MultiFormatReader + HybridBinarizer + TRY_HARDER
fun perfilDesdeTextoQr(texto: String, ...): <lo que use la importación actual>
```

- `perfilDesdeTextoQr` valida el prefijo, infla con un **límite de 1 MB** (contra bombas de compresión), decodifica y pasa por
  **el mismo camino de importación que los `.configia.json`** (buscalo en `datos/`: control de seguridad, ids nuevos, avisos),
  para que un QR no pueda colar nada que un archivo importado no podría.
- Las skills de terceros no viajan en el QR (sus archivos no entran): el perfil importado avisa «Las skills de terceros no
  se incluyen en el QR».
- Pruebas (Robolectric): ida y vuelta perfil → texto → imagen → texto → perfil con una plantilla real; perfil demasiado
  grande; prefijo inválido; contenido inflado de más de 1 MB; texto con una regla peligrosa (el control la deja afuera).

## Reglas

- No podés correr Gradle: compilá con el compilador de Kotlin de `.gradle-home/` y releé cada archivo. Las pruebas las corre
  el director (también `lintDebug`, que falla con APIs que no existen en Android 8).
- Expresiones regulares compatibles con ICU (`ExpresionesAndroidTest`). Nada sensible en `Log`. Textos en español neutro,
  de tú. Accesible.

## Qué responder

Los archivos que cambiaste, las firmas públicas nuevas (sobre todo las de QR, para conectarlas) y cómo quedó cada pantalla y
cada error.

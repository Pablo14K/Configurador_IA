# Continuar: dónde está el trabajo

Se actualiza después de cada hito. Quien retoma lo lee primero.

## Qué es y dónde se trabaja

App de Android para armar guías de trabajo de agentes de IA (`docs/IDEA.md`). Repositorio `pablo14k/configurador_ia`, rama
`main` directo.

## Cómo retomar en un contenedor nuevo

1. Leer `CLAUDE.md` y `.claude/skills/Configuracion_IA/SKILL.md`.
2. Codex y Gemini: `.claude/skills/Configuracion_IA/instalacion.md` (el inicio de sesión lo termina el usuario). Gemini se
   abre en `/home/user/Configurador_IA`.
3. SDK de Android (no está en el repositorio; unos 2 minutos):

```bash
export ANDROID_HOME=/root/android-sdk; mkdir -p $ANDROID_HOME/cmdline-tools && cd /tmp
curl -fsSL -o ct.zip https://dl.google.com/android/repository/commandlinetools-linux-16111833_latest.zip
unzip -q ct.zip && mv cmdline-tools $ANDROID_HOME/cmdline-tools/latest
yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --licenses > /dev/null
$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;37.0.0"
cd /home/user/Configurador_IA/aplicacion && printf 'sdk.dir=/root/android-sdk\n' > local.properties
```

4. Compilar y probar **desde `aplicacion/`** (las dependencias quedan en `aplicacion/.gradle-home/`, dentro del proyecto,
   para que Codex compile sin red):

```bash
cd /home/user/Configurador_IA/aplicacion
export GRADLE_USER_HOME=$PWD/.gradle-home ANDROID_HOME=/root/android-sdk
LC_ALL=C.UTF-8 ./gradlew :motor:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug   # APK en app/build/outputs/apk/debug/
# Entrega: ./gradlew :app:assembleRelease y copiar app/build/outputs/apk/release/app-release.apk a apk/ConfiguradorIA.apk
# LC_ALL=C.UTF-8: sin él, el informe de pruebas falla con nombres con tilde («Malformed input»).
# lintDebug: falla si la app o el motor usan APIs que no existen en Android 8 (minSdk 26).
```

## Decisiones tomadas (no se reabren sin el usuario)

| Fecha | Decisión |
|---|---|
| 26/11/2026 | Kotlin + Jetpack Compose |
| 26/11/2026 | Git directo sobre `main`, sin ramas |
| 26/11/2026 | Se usan Codex (GPT 6.2 Sol; lo que era Astra pasa a Sol con el mismo razonamiento), Gemini para la interfaz y agentes de Claude |
| 26/11/2026 | Gemini con 4 Hydrogen en `xhigh` (`gemini-4-hydrogen-xhigh`) |
| 26/11/2026 | La guía Configuracion_IA vive adaptada en `.claude/skills/Configuracion_IA/` |
| 26/11/2026 | V1 sin Internet; nombre «Configurador IA»; sólo APK (sin Google Play); sin skills de terceros |
| 29/11/2026 | Internet sólo para descargar skills del catálogo de terceros desde raw.githubusercontent.com (commit fijo y sha256) |
| 01/12/2026 | Uso cerrado: **sin clave de firma propia**; la versión de publicación se firma con la clave de depuración y la app se desinstala antes de cada actualización |
| 01/12/2026 | Sin GitHub Actions (innecesario: el APK se compila acá) y **sin contacto directo** en los Términos y la Política |
| 01/12/2026 | Skills también de GitLab, Codeberg y Hugging Face (hosts `gitlab.com`, `codeberg.org`, `huggingface.co`, commit fijo y sha256) y catálogo actualizable, sólo cuando la persona toca «Buscar catálogo nuevo». El catálogo se lee **de este mismo repositorio** (`main`, `skills/skills_terceros.json`), no de uno aparte |
| 01/12/2026 | Repositorio público. Dos carpetas: `aplicacion/` (código, APK en `apk/`, docs e historial) y `skills/` (sólo el catálogo de skills) |
| 01/12/2026 | Compartir configuraciones por QR, sin Internet y sin permiso de cámara (foto con la cámara del sistema o una imagen) |
| 01/12/2026 | «Artículo científico», «Informe técnico» y «Test» son enfoques; el tipo de documento se elige en Módulos |
| 30/11/2026 | Permiso de almacenamiento sólo en Android 8 y 9 (`maxSdkVersion` 28) para guardar en Descargas, con explicación antes del pedido y el selector como alternativa; Ajustes › Permisos |
| 30/11/2026 | El catálogo admite skills para que el texto no parezca de IA (evadir detectores, quitar la atribución de IA, «ghostwriting»): van en «documentos», marcadas `evadeDeteccion`, y el agente avisa al entregar que no sirven como garantía, pero las aplica |
| 26/11/2026 | Lo avanzado va en desplegables siempre disponibles; avanzado = sólo lo técnico (umbrales, archivos, comandos, git, niveles de razonamiento); las opciones de elección son básicas salvo que sus valores sean técnicos |

## Estado de las fases

| Fase | Estado |
|---|---|
| 0. Idea | aprobada (26/11/2026) |
| 1. Base | Codex y Gemini conectados y comprobados; SDK 37.2, esqueleto `:motor` + `:app` que compila (APK de depuración y de publicación sin firmar), GitHub Actions `.github/workflows/apk.yml`. Sin firma propia ni GitHub Actions (decisiones del 01/12/2026) |
| 2. Motor | terminada (0.2.0): motor y catálogo de Codex revisados por el director; 25 pruebas; `MuestrasTest` deja un zip por plantilla en `motor/build/muestras/` |
| 3. Modo guiado | terminada (0.3.0): app de Codex (`docs/encargos/fase3_app.md`) revisada con 33 pruebas y 13 capturas. Control de seguridad sobre todo texto del usuario (0.3.1, `docs/encargos/fase3_control_seguridad.md`) |
| Pedidos del usuario 26/11 | 0.4.0: catálogo duplicado (`docs/encargos/fase3_catalogo_doble.md`) y avisos con qué/por qué/cómo (`docs/encargos/fase3_avisos.md`); 44 pruebas del motor y 39 de la app |
| 4. Avanzado | terminada (0.5.0, `docs/encargos/fase4_avanzado.md`) |
| 5. Importar y extras | terminada (0.5.0, `docs/encargos/fase5_importar_y_extras.md`) |
| 6. Pulido | bienvenida (0.5.0); rediseño vivo y temas (0.14–0.15); tablet y horizontal, QR y APK de publicación (0.16.0) |
| Pedidos del 29/11 | 0.9.0: módulo «Skills de terceros» (`fase8_skills_terceros_app.md`) con 100 skills revisadas; 0.10.0: 200 skills con criterio flexible (`fase8b_criterio_skills.md`). Ver «Catálogo de skills de terceros» abajo |
| Pedidos sobre la 0.6.x | 0.6.1 nombre en el paso 1; 0.6.2 botón de subir skills; 0.7.0 documentos y escritura y categorías (`fase7_documentos_catalogo.md`, `fase7_categorias_app.md`) |
| Pedidos sobre la 0.5.0 | 0.6.0: skills de terceros como archivo (`fase5b`), sugerencias de texto (`fase5c`), claridad y descarga (`fase5d`) |
| Pedidos sobre la 0.4.0 | 0.4.1 arreglo de ICU; 0.5.0 objetivos que se deshacen, «Detalles», un mensaje por vez (`docs/encargos/fase4b_objetivos_y_mensajes.md`) |

## Lo que falta, en orden

1. Probar en un teléfono el APK de publicación (R8): si algo falla, el de depuración sirve de respaldo.

## Lo que se aprendió

- **Mudanza del 01/12/2026**: el proyecto pasó a `aplicacion/` y el catálogo de skills a `skills/`. Los encargos viejos de
  `docs/encargos/` y los scripts de curaduría usan las rutas de antes: `app/…` y `motor/…` ahora son `aplicacion/app/…` y
  `aplicacion/motor/…`. En los encargos nuevos a Gemini (que se abre en la raíz) las rutas llevan `aplicacion/`.

- **Codex no puede correr Gradle**: su sandbox no permite sockets («Could not determine a usable wildcard IP»). Codex
  escribe el código; las pruebas las corre el director. (Codex encontró la vuelta de compilar con el compilador de Kotlin
  de `.gradle-home/` sin Gradle, para comprobar lo suyo.)
- **Capturas sin emulador**: `./gradlew :app:testDebugUnitTest` (Robolectric + Roborazzi) deja PNG en
  `app/build/outputs/roborazzi/`. Robolectric se baja del espejo de Google de Maven Central (429 en Maven Central).

- **Las pruebas corren sobre el Java de la computadora, no sobre el de Android**: las expresiones regulares en el teléfono
  las interpreta ICU, que rechaza construcciones que Java acepta (llaves sueltas, `(?U)`, clases `\p{java…}`). La 0.4.0
  falló entera en el teléfono por eso. `ExpresionesAndroidTest` revisa cada expresión literal del motor y de la app.

## Catálogo de skills de terceros

`skills/skills_terceros.json` en la raíz del repositorio (contrato en `modelo/SkillsCatalogo.kt`). **Desde la 0.22.0 no se
empaqueta en la app** (ver «Lista sólo desde el repositorio» más abajo): la app lo baja de `main`. Cómo se armó (29/11/2026):
listas «awesome» de skills y repositorios públicos clonados → inventario de unas 3.700 skills con su commit y el sha256 de
cada archivo, y un barrido automático de patrones peligrosos → preselección por un agente Sonnet → lectura de seguridad por
agentes Haiku (aprobada / revisar / excluir, con archivo y línea) → las dudosas las decide un agente Sonnet con el criterio
flexible de `docs/encargos/fase8b_criterio_skills.md` (pedido del usuario para la segunda tanda) y el director revisa lo
delicado. Se aprueban con advertencia en la descripción las que dependen en parte de skills hermanas, usan la cuenta o la CLI
de un servicio o instalan herramientas conocidas. Nunca entra lo que busque evadir detectores de IA o de plagio, oculte la
autoría de IA, mande datos a terceros, obligue a citar a sus autores, haga acciones irreversibles automáticas o desactive
el sandbox del agente. El trabajo de la curaduría (inventario, lotes, resultados) quedó en el scratchpad de la sesión, no
en el repositorio. Antes de
publicar el catálogo se bajaron todos sus archivos de raw.githubusercontent.com y se comprobó su sha256.

Para sumar o cambiar skills: mismo camino (el commit nuevo se vuelve a revisar entero) y `ValidadorSkills` en las pruebas
(hasta la 0.19.2 exigía 60 % del grupo programación; desde la 0.20.0 no hay proporción obligatoria, pedido del usuario).

Antes de publicar, además de bajar cada archivo y comparar su sha256, se pasan los textos de cada skill por las mismas
expresiones de `ControlSeguridad` (un script que las lee del `.kt`): si alguna coincide, la app rechazaría instalarla
(pasó con «god mode» en una skill de accesibilidad de juegos y con «Never bypass safety» en un humanizador), así que esas
skills se sacan del catálogo en lugar de aflojar el control, que también revisa lo que escribe el usuario.

Desde la 0.16.0 el catálogo admite skills de GitLab, Codeberg y Hugging Face (campo `fuente`). La primera tanda (36, del
01/12/2026): clones de 204 repositorios → 6124 skills → filtro por licencia, hallazgos automáticos, tamaño y copias exactas
del SKILL.md o de la descripción contra las de GitHub → se quitaron **espejos de repositorios de GitHub** (señal: el titular
del copyright de LICENSE es un autor conocido de GitHub, o el repositorio replica uno famoso) → preselección de 70 por
agentes Haiku → selección y textos por un agente Sonnet con `criterio_v3` → verificación de sha256 bajando de cada sitio y
`control.py`. Codeberg responde 429 si se le piden muchos archivos seguidos: reintentar con pausa.

**Tanda de 1000 (0.20.0)**: el usuario pidió llegar a 1000 sin proporciones. Material en el scratchpad
(`tanda1000/`): `candidatas.json` (5.401, de `pool.json`, `pool_nuevos.json`, `pool_juegos.json` y `pool_otras.json`),
`estrellas_repos.json`, lotes de preselección y de revisión (`revision/brief_revision.md`, `resultado_NN.json`), `metricas.json`
y `elegidas.json`; scripts `estrellas_repos.py`, `juntar_revision.py`, `metricas_conjunto.py`, `generar_tanda.py` (licencia
exacta leyendo LICENSE de la carpeta de la skill o del repositorio) y `control_dirs.py`. Hay un tope de 20 agentes a la vez.
Varios Haiku intentaron por error usar herramientas de sesiones o mensajes: el sistema de permisos las rechazó; en los encargos
conviene decir «usá sólo Read, Grep, Glob y Write». Quedaron 77 aprobadas sin usar (38 de programación entraron en la
edición 3) y las 28 dudosas sin adjudicar.

**Desarrollo, herramientas e ingeniería inversa (edición 3, 06/12/2026)**: 233 skills nuevas sin APK (la 0.20.0 admite el
catálogo). Material en el scratchpad (`tanda_re/`: `meta.json` con 480 repositorios, `candidatas.json`, `revision/`,
`excluir_repos.json`, `elegidas.json`, `metricas.json`). Criterio de ingeniería inversa (en `revision/brief_revision.md`):
entran el análisis de binarios propios o autorizados, el de malware en aislamiento, firmware, protocolos, forense y CTF, con
el aviso «Para binarios propios, con autorización o en retos CTF.»; quedan fuera el cracking, saltar DRM o licencias, trampas
o anti-trampas de juegos en línea, crear u ocultar malware, evadir antivirus o EDR, atacar a terceros, y los repositorios de
red team, C2, OSINT o reconocimiento. Si las salvaguardas de ciberseguridad frenan a un agente revisor, se saca ese contenido
y no se reintenta (pasó con `chainreactors/malice-network`). **Spec Kit**: `github/spec-kit` no trae skills propias (sus
comandos están en `templates/commands/`), así que entran las oficiales de `github/spec-kit-copilot` (manejan la CLI
`specify`; títulos «Spec Kit: …», con `--force` advertido en «Spec Kit: iniciar proyecto») y dos propias de
`dceoy/speckit-agent-skills`; sus copias de los comandos oficiales quedaron fuera porque necesitan el `.specify/` que crea
`specify init`. Para la prueba de descargas se pide 3/4 del catálogo: skills.sh no registra muchos repositorios nuevos.

**Tutoría, plagio y detección de IA (0.18.0)**: 15 skills en «documentos». Búsqueda: `gh api -X GET search/code -f
q='plagiarism filename:SKILL.md'` (y tutor, socratic, rubric, academic integrity, turnitin, gptzero…) más los inventarios;
se bajó sólo el SKILL.md de cada candidata (raw `HEAD`) para leer su descripción, se descartaron espejos, recopilaciones y
bancos de pruebas (hay uno de skills maliciosas, `MalSkillBench`), dos Haiku preseleccionaron 50, se clonaron al commit y
un Sonnet eligió con `criterio_v3`. Las de plagio y detección terminan con «Es una estimación: no prueba plagio ni uso de
IA; revísalo a mano.». **Límite**: con el 60 % de programación, hoy entran como mucho 7 skills más de documentos sin sumar
de programación. Desde la 0.19.0 el catálogo tiene `edicion` y las apps ordenan las versiones
por (`revisadoEl`, `edicion`), así que se puede publicar varias veces el mismo día.

**Estrellas y descargas (0.17.0)**: `estrellas` (del repositorio entero) y `descargas` (de cada skill) en cada entrada y
`metricasAl` en el catálogo; la app no se conecta a esos sitios. Cómo se midieron: estrellas de GitHub con la búsqueda
(`gh api -X GET search/repositories -f q='repo:a/b repo:c/d …'`, varios por consulta y pausas: `gh api repos/…` no tiene
acceso fuera de este repositorio), de GitLab con `https://gitlab.com/api/v4/projects/<ruta codificada>` (`star_count`), de
Codeberg con `https://codeberg.org/api/v1/repos/<repo>` (`stars_count`) y de Hugging Face con
`https://huggingface.co/api/datasets/<repo>` (`likes`). Descargas: la página pública `https://www.skills.sh/<dueño>/<repo>/<skill>`
(nombre del SKILL.md o carpeta) trae `"interactionType":"https://schema.org/InstallAction","userInteractionCount":N`; su API
pide una cuenta de Vercel y `robots.txt` excluye `/api/`, así que se leen las páginas, a ritmo pausado. skills.sh sólo
conoce skills de GitHub. Al publicar un catálogo con números nuevos, actualizar `metricasAl`. El filtro vive en
`datos/FiltroSkills.kt` (orden «Recomendadas» = log10(1+estrellas) + log10(1+descargas)) y la hoja en
`componentes/HojaFiltrosSkills.kt`. Desde la 0.19.2 el filtro dura sólo la sesión (pedido del usuario): vive en
`AjustesViewModel.filtroSkills`, sigue al cambiar de pestaña o girar el teléfono y vuelve a lo de fábrica al cerrar y abrir
la app; `Ajustes.olvidarFiltroGuardado()` borra el que guardaban la 0.17.0 a la 0.19.1. `FiltroSesionTest`. `FiltroSkillsTest`, `FiltrosCapturasTest`.

**Sin tope de skills (0.21.0, pedido del usuario del 06/12/2026)**: la 0.19.2 cortaba en 1000 skills y la 0.20.0 en 5000
skills o 16 MB; desde la 0.21.0 no hay tope de cantidad ni de megas. El catálogo se baja directo a un archivo temporal de
`catalogo-skills/` (`RedSkills.bajarAArchivo`), se lee como flujo (`CargadorSkills.desdeFlujo`, sin pasarlo a texto), se
valida y se mueve en un paso; los temporales de más de una hora (descargas cortadas) se borran. El único freno es la
memoria: se admite hasta 1/10 de `Runtime.maxMemory()` (`limiteCatalogoBytes`; con 256 MB, 25 MB, unas 13.000 skills con el
tamaño de hoy; medido en la JVM, abierto ocupa 1,2 veces el archivo y el índice 0,3, y en Android los textos con tildes
ocupan el doble) y un `OutOfMemoryError` al leer se informa igual («no entra en la memoria de este teléfono»), sin
recordarlo en la caché porque puede ser pasajero; si falla al armar el índice, la lista lo dice (`CatalogoSinMemoria`).
Como antes, un archivo que no es UTF-8 válido se rechaza (`utf8Valido`, una pasada por partes antes de leerlo). El catálogo
descargado ya leído queda en memoria (`catalogoLeido`, leído bajo el candado de la descarga) y lo comparten las pantallas; la búsqueda usa `IndiceSkills`
(textos normalizados y claves de orden calculados una vez por catálogo, armado en IO al cargar). Lo que no puede cambiar
la app: GitHub no acepta archivos de más de 100 MB (unas 50.000 skills); para eso la 0.22.0 admite repartir la lista en
partes, sin APK nuevo (ver abajo). Las apps 0.19.2 o anteriores ya instaladas siguen cortando en
1000 y las 0.20.0 en 5000: hay que instalar la nueva. `CatalogoSkillsRemotoTest` (12.000 skills, memoria, caché,
temporales) y `FiltroSkillsTest` (40.000 skills, índice igual a `buscarSkills`).

**Publicar skills nuevas sin APK (0.19.0)**: en la pestaña Skills, deslizar la lista hacia abajo desde arriba muestra una
rueda de carga y baja `skills/skills_terceros.json` de `main`, sin el aviso de Internet porque el gesto ya lo pide. Desde la
0.19.1 es la única forma (se quitaron «Buscar catálogo nuevo» y «Volver al catálogo incluido», pedido del usuario); para
TalkBack, la lista tiene la acción accesible «Actualizar la lista». Si un catálogo bajado no pasa las comprobaciones, se
descarta y queda el anterior. Para que las apps lo tomen, cada publicación **sube `edicion` en 1** (y `revisadoEl` a
la fecha del día; `metricasAl` si se midió de nuevo); si sólo se corrige un texto, también. Pasos: armar y verificar el
catálogo como siempre (sha256 contra cada sitio, `control.py`, validador en las pruebas), subir `edicion`, commitear y
pushear a `main`. Sumar skills nunca pide un APK nuevo (regla en `CLAUDE.md`); sólo hace falta uno cuando cambia el código
de la app. `ActualizarListaTest` prueba el gesto.

**Lista sólo desde el repositorio y en partes (0.22.0, decisión del usuario del 06/12/2026)**: «las skills no están
guardadas en el celular ni en la app»: la lista vive en `skills/` de este repositorio y los archivos de cada skill en su
repositorio de origen. La app ya no empaqueta la lista (`motor/build.gradle.kts` no la copia y se quitó
`CargadorSkills.incluido()`); sin lista guardada, `catalogoSkillsLocal` falla con `SinListaDeSkills` y la pestaña muestra
«Todavía no hay lista de skills» con la invitación a deslizar (en la hoja del editor, a ir a la pestaña Skills). Se sigue
bajando **sólo al deslizar** (regla de red); la primera vez el aviso dice «Lista cargada: N skills.». La última lista
bajada queda guardada en el teléfono (son rutas y textos, no skills). **Partes**: si `skills_terceros.json` se acerca a
los 100 MB de GitHub (conviene empezar a partir hacia los 40 MB), las skills sobrantes se mueven a archivos
`skills/partes/<nombre>.json` con la forma `{"skills": [...]}` y el principal anota cada una en `partes` con su `ruta`
(relativa a `skills/`, sólo `partes/[a-z0-9][a-z0-9_-]*.json`), `tam` en bytes y `sha256`. La app baja el principal,
compara la versión (si no es más nueva no baja las partes), baja cada parte con su tamaño como tope, comprueba tamaño y
sha256 (GitHub guarda copias unos minutos: una parte vieja no coincide y se avisa «La lista se está actualizando…»), las
junta, valida todo junto y guarda la lista entera. Al publicar en partes: primero las partes y el principal en el mismo
commit, con `edicion` + 1. Las apps 0.21.0 o anteriores ignoran `partes` y verían sólo las skills del principal.
`CatalogoSkillsRemotoTest` (partes, partes viejas o fuera de `partes/`, sin lista) y `ActualizarListaTest`
(primera vez). Las pruebas leen la lista del repositorio (`ListaDePrueba.kt`) y la dejan guardada en el teléfono simulado
antes de abrir Skills.

## Temas y animaciones (0.14.0)

`ui/tema/` (`Tema.kt` con las paletas por modo, `EstiloVisual.kt` con `LocalEstiloVisual`, `SelectorTemaVisual.kt`) y
`ui/efectos/` (`FondoVivo`, `IndicadorCarga`, `BarraCargaViva`, `rebote`, `aparecer`, `bordeVivo`, `TextoVivo`,
`Celebracion`, `PulsoVivo`). Encargos a Gemini: `docs/encargos/fase9a_temas_gemini.md`, `fase9b_efectos_gemini.md` y
`fase9c_pantallas_gemini.md`. Reglas: inspiración sin logos; todo efecto respeta `LocalEstiloVisual.animaciones` (ajuste
«Animaciones vivas» y escala de animaciones de Android); los bucles infinitos usan `withInfiniteAnimationFrameNanos` (con
`withFrameNanos` las pruebas de Compose no llegan a quedar quietas); los `Scaffold` van transparentes **y con
`contentColor = onBackground`** (si no, el texto queda negro en modo oscuro). `TemasTest` deja capturas `tema_*` de los
cuatro modos.

Desde la 0.15.0: `ui/efectos/TransicionesTema.kt` (transiciones de pantalla y de paso, `entradaTema`, `toqueTema` y
`MarcaSeleccionTema` por modo), `ui/componentes/EncabezadoInmersivo.kt` (el encabezado del editor flota y se esconde al
bajar; en la vista previa queda fijo) y `ui/componentes/BarraDesplazamientoRapido.kt` (para `ScrollState` y
`LazyListState`). Encargos `fase9d_transiciones_tema_gemini.md` y `fase9e_inmersion_gemini.md`; `InmersionTest` los prueba. Desde
la 0.16.3 la barra sólo se agarra mientras se ve y desde el pulgar, en una franja de 24 dp (`ANCHO_AGARRE`): en Compose, un
`pointerInput` encima de otro elemento hermano se queda con el toque aunque no lo consuma, así que la zona táctil no debe
cubrir más que el pulgar.

## QR, catálogo actualizable y tablet (0.16.0)

- **QR**: `datos/QrPerfil.kt` (Codex) arma `CIA1:` + JSON comprimido en base64url, sin las skills de terceros, hasta 2953
  caracteres (versión 40, corrección L); al leer, el JSON descomprimido tiene tope de 1 MB y pasa por
  `Motor.prepararImportacion` como un archivo. **Con algunas máscaras ZXing no lee su propio QR aunque la imagen sea perfecta**
  (los datos dibujan falsas esquinas): `imagenQr` comprueba que se lea y si no prueba las 8 máscaras; `leerTextoQr` intenta
  además `PURE_BARCODE` (capturas) y `GlobalHistogramBinarizer`. La foto se decodifica reducida (≤ 2048 px y, si falla,
  ≤ 4096 px) y se borra apenas se lee. Interfaz: «Compartir por QR» en el menú de cada configuración
  (`ui/CompartirQr.kt` + `componentes/QrPerfilUi.kt` de Gemini) e «Importar desde un QR» en Inicio. `QrPerfilTest` y
  `QrImportacionTest`.
- **Catálogo actualizable**: `datos/CatalogoSkillsRemoto.kt` baja
  `https://raw.githubusercontent.com/Pablo14K/Configurador_IA/main/skills/skills_terceros.json`
  (**sin tope de skills** desde la 0.21.0 y sin copia en la app desde la 0.22.0, ver más abajo), lo valida con
  `ValidadorSkills` y `ControlSeguridad`, y sólo lo guarda si es posterior (fecha y edición) al que hay. **Publicar un catálogo nuevo es commitearlo en `main`**, con
  `revisadoEl` actualizado y verificado como siempre (sha256 y `control.py`): no subir a `main` un catálogo a medio revisar.
  Si GitHub respondiera 404 (por ejemplo, si el repositorio volviera a ser privado), la app explica que hace falta que sea
  público.
- **Fuentes**: `fuente` en cada skill (`github` por defecto, `gitlab`, `codeberg`, `huggingface`); las URL las arma
  `UrlsSkills` y `RedSkills` sólo acepta `UrlsSkills.HOSTS`.
- **Tablet y horizontal**: `componentes/DisenoAdaptable.kt` (Gemini): `TamanoVentana`, `anchoLegible`, `RielPrincipalVivo`
  (en vez de la barra inferior desde 600 dp), `BarraPasosVertical` (editor desde 840 dp) y `columnasPara` (listas en 2 o 3
  columnas). `TabletTest`.
- **APK de publicación**: R8 + `shrinkResources`, reglas para kotlinx.serialization en `proguard-rules.pro`, firmado con la
  clave de depuración salvo que existan las variables `FIRMA_*`.

## Términos y Política de privacidad

`app/src/main/kotlin/ia/configurador/app/ui/legal/TextosLegales.kt`. Describen lo que la app hace de verdad: si cambia algo
que mencionan (permisos, datos guardados, red, copias de seguridad, funciones), hay que actualizar el texto y **subir
`VERSION_LEGAL`**, para que la app vuelva a pedir la aceptación. `LegalTest` falla si el manifiesto pide otro permiso o
activa las copias de seguridad. El contacto dice «quien te entregó la app»: si la app se publica, completar responsable y
contacto (y conviene que lo revise un abogado).

## Qué no hacer

- No commitear credenciales, claves de firma ni `local.properties`.
- No ampliar el uso de Internet de la app (otros hosts u otros fines) sin decisión del usuario.

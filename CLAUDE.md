# Configurador IA

App de Android (Kotlin + Jetpack Compose) que arma, con opciones combinables, la guía de cómo tiene que trabajar un agente de
IA y la entrega en un .zip con sus reglas e instaladores. La idea completa y las decisiones: **`aplicacion/docs/IDEA.md`**. Dónde está el
trabajo y cómo retomarlo: **`aplicacion/docs/CONTINUAR.md`** (se lee primero al retomar).

## Cómo se trabaja con las IAs

**`.claude/skills/Configuracion_IA/`** (SKILL.md + instalacion.md): copia adaptada de la guía del usuario. Diferencia con las
copias del SGP y Facturacion_API: **lo que iba con GPT 6.2 Astra va con GPT 6.2 Sol, con el mismo razonamiento**, y **Gemini va con
4 Hydrogen en `xhigh`** (decisiones del usuario, 26/11/2026). Se lee antes de delegar, de usar Codex o Gemini o de reinstalarlos.

## Lo propio de este proyecto

- **Todo en español**: código de dominio, textos de la app, documentación y commits. Los nombres técnicos de Android/Kotlin
  quedan como son.
- **Git**: directo sobre `main`, sin ramas ni pull requests (decisión del usuario, 26/11/2026). `git fetch origin main` antes de
  empezar y antes de commitear; mensaje desde archivo (`git commit -F`); el push lo hace el director al commitear.
- **Estructura** (pedido del usuario, 01/12/2026): dos carpetas. **`aplicacion/`**: el código y el APK —el proyecto Gradle
  (`motor/`, Kotlin puro: catálogo, reglas, generadores, zip, se prueba en la JVM; `app/`, interfaz Compose), `apk/` con el
  APK entregado, `docs/` y `HISTORIAL.md`; Gradle se corre desde ahí. **`skills/`**: únicamente el catálogo de skills de
  terceros (`skills_terceros.json` y, cuando haga falta, `partes/`), que la app baja de `main` (desde la 0.22.0 no se
  empaqueta). En la raíz sólo quedan `.claude/`, `.github/`, `CLAUDE.md` y `README.md`.
- **Las skills escalan sin app nueva** (decisión del usuario, 06/12/2026): ni la app ni el teléfono traen las skills. La
  lista (título, descripción, categoría, repositorio, commit, sha256…) vive en `skills/skills_terceros.json` de este
  repositorio y la app la baja al deslizar la lista; los archivos de cada skill se bajan de su repositorio de origen,
  fijados al commit revisado, al descargarla o agregarla. Sumar skills es publicar la lista en `main`, nunca sacar un APK:
  la app no pone topes de cantidad y, si un archivo se acerca a los 100 MB de GitHub, la lista se reparte en
  `skills/partes/` (campo `partes`, con tamaño y sha256 de cada parte). Ningún cambio de la app puede volver a exigir un
  APK nuevo sólo por sumar skills.
- **Lo delicado**: que nada de lo que genera la app rodee la seguridad de la IA; los permisos de Android (Internet **sólo**
  cuando la persona lo pide: descargar skills del catálogo de terceros (raw.githubusercontent.com, decisión del usuario del
  29/11/2026; gitlab.com, codeberg.org y huggingface.co, decisión del 01/12/2026) y actualizar la lista de skills
  (deslizándola hacia abajo; no hay botones para eso, decisión del 01/12/2026), que lee `skills/skills_terceros.json` de `main` en este mismo
  repositorio, que es público (01/12/2026: lo que se sube a `main` lo reciben las apps, así que el catálogo se commitea
  sólo verificado y **con `edicion` + 1** en cada publicación; si no, las apps no lo toman); ningún otro uso de red sin su decisión; almacenamiento **sólo** en Android 8 y 9 para guardar los .zip en Descargas, con
  explicación antes del pedido, decisión del 30/11/2026; si cambian los permisos, actualizar la Política de privacidad y
  subir `VERSION_LEGAL`); las skills del catálogo, fijadas a un commit revisado y verificadas por sha256 (también las del catálogo descargado,
  que pasa por el mismo validador y el mismo control de seguridad); el QR, que lleva la configuración sin las skills de
  terceros y se lee sin permiso de cámara;
  la firma del APK y sus claves (nunca en el repositorio); la privacidad de los perfiles.
- **Versión**: `versionName` semántico en `aplicacion/app/build.gradle.kts`; una fila por entrega en
  `aplicacion/HISTORIAL.md`; el APK de publicación de cada entrega se copia a `aplicacion/apk/ConfiguradorIA.apk`.
- **Entrega**: qué se hizo, qué se delegó, hallazgos de la revisión y, cuando hay APK nuevo, dónde descargarlo.

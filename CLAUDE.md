# Configurador IA

App de Android (Kotlin + Jetpack Compose) que arma, con opciones combinables, la guía de cómo tiene que trabajar un agente de
IA y la entrega en un .zip con sus reglas e instaladores. La idea completa y las decisiones: **`docs/IDEA.md`**. Dónde está el
trabajo y cómo retomarlo: **`docs/CONTINUAR.md`** (se lee primero al retomar).

## Cómo se trabaja con las IAs

**`.claude/skills/Configuracion_IA/`** (SKILL.md + instalacion.md): copia adaptada de la guía del usuario. Diferencia con las
copias del SGP y Facturacion_API: **lo que iba con GPT 6.2 Astra va con GPT 6.2 Sol, con el mismo razonamiento**, y **Gemini va con
4 Hydrogen en `xhigh`** (decisiones del usuario, 26/11/2026). Se lee antes de delegar, de usar Codex o Gemini o de reinstalarlos.

## Lo propio de este proyecto

- **Todo en español**: código de dominio, textos de la app, documentación y commits. Los nombres técnicos de Android/Kotlin
  quedan como son.
- **Git**: directo sobre `main`, sin ramas ni pull requests (decisión del usuario, 26/11/2026). `git fetch origin main` antes de
  empezar y antes de commitear; mensaje desde archivo (`git commit -F`); el push lo hace el director al commitear.
- **Estructura** (a medida que exista): `motor/` (Kotlin puro: catálogo, reglas, generadores, zip; se prueba en la JVM),
  `app/` (interfaz Compose), `docs/`.
- **Lo delicado**: que nada de lo que genera la app rodee la seguridad de la IA; los permisos de Android (Internet **sólo**
  cuando la persona lo pide: descargar skills del catálogo de terceros (raw.githubusercontent.com, decisión del usuario del
  29/11/2026; gitlab.com, codeberg.org y huggingface.co, decisión del 01/12/2026) y «Buscar catálogo nuevo», que lee
  `motor/src/main/resources/catalogo/skills_terceros.json` de `main` en este mismo repositorio (01/12/2026: lo que se sube a
  `main` lo reciben las apps, así que el catálogo se commitea sólo verificado; funciona si el repositorio es público); ningún otro uso de red sin su decisión; almacenamiento **sólo** en Android 8 y 9 para guardar los .zip en Descargas, con
  explicación antes del pedido, decisión del 30/11/2026; si cambian los permisos, actualizar la Política de privacidad y
  subir `VERSION_LEGAL`); las skills del catálogo, fijadas a un commit revisado y verificadas por sha256 (también las del catálogo descargado,
  que pasa por el mismo validador y el mismo control de seguridad); el QR, que lleva la configuración sin las skills de
  terceros y se lee sin permiso de cámara;
  la firma del APK y sus claves (nunca en el repositorio); la privacidad de los perfiles.
- **Versión**: `versionName` semántico en `app/build.gradle.kts`; una fila por entrega en `HISTORIAL.md`.
- **Entrega**: qué se hizo, qué se delegó, hallazgos de la revisión y, cuando hay APK nuevo, dónde descargarlo.

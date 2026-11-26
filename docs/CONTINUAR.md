# Continuar: dónde está el trabajo

Se actualiza después de cada hito. Quien retoma lo lee primero.

## Qué es y dónde se trabaja

App de Android para armar guías de trabajo de agentes de IA (`docs/IDEA.md`). Repositorio `pablo14k/configurador_ia`, rama
`main` directo.

## Cómo retomar en un contenedor nuevo

1. Leer `CLAUDE.md` y `.claude/skills/Configuracion_IA/SKILL.md`.
2. Codex y Gemini: `.claude/skills/Configuracion_IA/instalacion.md` (el inicio de sesión lo termina el usuario). Gemini se
   abre en `/home/user/Configurador_IA`.
3. SDK de Android: pendiente de la fase 1 (se documenta acá cuando exista).

## Decisiones tomadas (no se reabren sin el usuario)

| Fecha | Decisión |
|---|---|
| 26/11/2026 | Kotlin + Jetpack Compose |
| 26/11/2026 | Git directo sobre `main`, sin ramas |
| 26/11/2026 | Se usan Codex (GPT 6.2 Sol; lo que era Astra pasa a Sol con el mismo razonamiento), Gemini para la interfaz y agentes de Claude |
| 26/11/2026 | Gemini con 4 Hydrogen en `xhigh` (`gemini-4-hydrogen-xhigh`) |
| 26/11/2026 | La guía Configuracion_IA vive adaptada en `.claude/skills/Configuracion_IA/` |

## Estado de las fases

| Fase | Estado |
|---|---|
| 0. Idea | `docs/IDEA.md` escrito; esperando aprobación y las decisiones abiertas 4–7 |
| 1. Base | Codex conectado y comprobado (Sol `high` y `xhigh`), Gemini conectado y comprobado (Hydrogen `xhigh`, carpeta habilitada); falta SDK, esqueleto, GitHub Actions |
| 2–6 | pendientes |

## Lo que falta, en orden

1. El usuario aprueba `docs/IDEA.md` (o pide cambios).
2. Fase 1: SDK de Android y dependencias de Gradle dentro del proyecto (para que Codex compile sin red), esqueleto
   `:motor` + `:app`, GitHub Actions con el APK.

## Qué no hacer

- No commitear credenciales, claves de firma ni `local.properties`.
- No agregar el permiso de Internet a la app sin decisión del usuario.

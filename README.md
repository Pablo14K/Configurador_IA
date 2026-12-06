# Configurador IA

App de Android que arma, con opciones combinables, la guía de cómo tiene que trabajar un agente de IA (Claude Code, Codex,
Gemini, Cursor y otros) y la entrega en un .zip con sus reglas e instaladores.

## Carpetas

| Carpeta | Qué hay |
|---|---|
| [`aplicacion/`](aplicacion/) | El código (proyecto Gradle: `motor/` y `app/`), el APK, la documentación y el historial de versiones |
| [`skills/`](skills/) | Únicamente la lista de skills de terceros (`skills_terceros.json` y, si crece, `partes/`) que baja la app |

## APK

[`aplicacion/apk/ConfiguradorIA.apk`](aplicacion/apk/ConfiguradorIA.apk). Es de uso cerrado y va firmado con la clave de
depuración: antes de instalar una versión nueva hay que desinstalar la anterior. Los cambios de cada versión están en
[`aplicacion/HISTORIAL.md`](aplicacion/HISTORIAL.md).

## Catálogo de skills

Cada skill del catálogo está fijada a un commit de su repositorio de origen (GitHub, GitLab, Codeberg o Hugging Face) y la
app comprueba con sha256 cada archivo que descarga. Las skills pertenecen a sus autores y se rigen por sus licencias. La
app no trae la lista adentro: lee este mismo archivo cuando se desliza hacia abajo la lista de Skills, así que sumar skills
es publicar la lista en `main`, sin una versión nueva de la app.

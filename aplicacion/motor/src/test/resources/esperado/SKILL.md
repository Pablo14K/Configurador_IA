---
name: revision_guiada
description: Guía del equipo.
---

# Revisión guiada

> Estas reglas ordenan la forma de trabajo del agente; no reemplazan las políticas ni la seguridad del proveedor de la IA.

Guía del equipo.

## 1. Prioridades

- **Siempre:** Se sigue el pedido actual de la persona.

## 2. Calidad

Se verifica cada cambio antes de entregarlo.

- **Siempre:** Se revisa el cambio final. *Por qué: Reduce errores.*
- **Preferentemente:** Se revisa en proporción al cambio.
- **Siempre:** Se ejecutan las pruebas unitarias.
- **Cuando convenga:** Se ejecutan las pruebas de integración.
- **Preferentemente:** Se hacen hasta 3 intentos. *Por qué: Limita las repeticiones a 3.*
- **Siempre:** Se verifica que la skill esté activa.

## 3. Delegación

- **Siempre:** Se usa apoyo externo para tareas acotadas.
- **Siempre:** Se comprueba que Codex esté disponible.

## 4. Qué se delega y a quién

| Situación | Quién | Modelo | Razonamiento |
| --- | --- | --- | --- |
| Revisión (Cambios amplios) | codex | profundo | alto |

## 5. Herramientas

- `.claude/skills/revision_guiada/herramientas/codex.md`

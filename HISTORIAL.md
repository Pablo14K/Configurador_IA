# Historial

| Versión | Fecha | Qué cambió |
|---|---|---|
| 0.3.2 | 26/11/2026 | Lo avanzado como desplegable (pedido del usuario): en cada módulo, debajo de lo básico, «Opciones avanzadas» plegado y siempre disponible; lo mismo para modelo y razonamiento de cada herramienta, otros destinos y opciones del zip. Avanzado es sólo lo técnico (17 de 75). El umbral de tokens va de 50 a 1000 de a 50 (`paso` nuevo en el esquema) |
| 0.3.1 | 26/11/2026 | El control de seguridad revisa todo texto del usuario que termina en los archivos (nombre, descripción, porqués, variables, opciones de texto, secciones editadas, prioridades, delegación, notas y usos de herramientas), también en perfiles importados; lo marcado se deja afuera con un aviso |
| 0.3.0 | 26/11/2026 | Fase 3: la app usable de punta a punta. Inicio, Guardadas, Plantillas y Ajustes; el editor de 6 pasos (IA, objetivo, módulos con conflictos y sugerencias, herramientas con modelo y razonamiento por caso, vista previa, exportar); deshacer y rehacer; autoguardado; importar `.configia.json` o zip; guardar el zip o compartirlo. «Política de delegación» arranca sin valor |
| 0.2.0 | 26/11/2026 | Fase 2: el motor (carga y validación del catálogo, resolución de reglas con conflictos, faltantes y sugerencias, objetivos y plantillas, control de seguridad de reglas propias, exportación a 8 destinos con instaladores `.sh`/`.ps1` que nunca pisan archivos, zip reproducible) y el catálogo (16 módulos, 75 opciones, 6 objetivos, 5 plantillas, Codex y Gemini). Componentes visuales de la interfaz |
| 0.1.0 | 26/11/2026 | Fase 1: esqueleto `:motor` (Kotlin puro) + `:app` (Compose, Material 3, sin permiso de Internet), pantalla provisoria, GitHub Actions que compila, prueba y sube el APK |

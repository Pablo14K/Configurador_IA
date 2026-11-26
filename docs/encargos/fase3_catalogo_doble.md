# Encargo: duplicar el catálogo de Configurador IA (pedido del usuario)

Pedido del usuario: «Dobla la cantidad de opciones». Hoy el catálogo tiene **75 opciones en 16 módulos**; tiene que
quedar en **unas 150**, con la misma calidad. Las opciones nuevas enseñan formas de trabajo concretas para que un agente
de IA sea más eficiente, preciso o predecible; **nunca** tocan su seguridad ni sus políticas.

Leé antes, enteros: el esquema `motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt` (fijate en el campo
nuevo `paso` de las numéricas: el validador exige `minimo` y `maximo` en toda numérica), el catálogo actual
`motor/src/main/resources/catalogo/catalogo.json`, el encargo con el que se escribió
(`docs/encargos/fase2_catalogo.md`: **sus reglas de redacción siguen valiendo todas**), la guía de origen
`.claude/skills/Configuracion_IA/SKILL.md` y `docs/IDEA.md` punto 5.

## Qué podés tocar

- **Sólo** `motor/src/main/resources/catalogo/catalogo.json`. **No hagas commit.** Las opciones y los ids que ya existen
  **no se borran ni se renombran** (hay perfiles guardados que los usan); podés mejorar sus textos si hace falta.

## Qué se agrega

1. **Nueve módulos nuevos**, cada uno con su sección (al final del orden actual, antes de `propias`), entre 4 y 7 opciones
   cada uno, con estos ids e íconos (sólo estos íconos: la app ya los tiene):
   - `planificacion` «Planificación» (`checklist`): plan antes de cambiar, lista de pasos visible, confirmar el plan en
     tareas grandes, dividir en tandas, criterio de «terminado» antes de empezar.
   - `contexto` «Contexto y memoria» (`memory`): qué leer primero (texto: archivos clave), no releer lo ya leído, resumir al
     cerrar una tanda, cuándo compactar, archivo de memoria del proyecto (texto: ruta), límites de lectura de archivos
     grandes.
   - `codigo` «Estilo de código» (`code`): seguir las convenciones del proyecto, el cambio más chico que resuelve, no
     refactorizar fuera del alcance, idioma de nombres y comentarios (única), formatear y pasar el linter antes de
     entregar, no dejar código muerto ni comentado.
   - `dependencias` «Dependencias y entorno» (`build`): no agregar dependencias sin preguntar, preferir la biblioteca
     estándar, fijar versiones, no cambiar la configuración global del sistema, reproducir el entorno con un comando.
   - `irreversibles` «Acciones irreversibles» (`delete_forever`): confirmar antes de borrar archivos o datos, nunca
     `push --force` ni reescribir historia publicada, migraciones y cambios de esquema con respaldo y confirmación, no
     tocar producción sin pedido explícito, simular primero («dry run») cuando exista.
   - `documentacion` «Documentación» (`menu_book`): actualizar la documentación que el cambio deja vieja, registro de
     cambios, documentar decisiones con su motivo, ejemplos de uso, idioma de la documentación (única).
   - `investigacion` «Investigación y fuentes» (`travel_explore`): citar la fuente de cada dato con su enlace, preferir la
     documentación oficial, separar hechos de suposiciones, no inventar APIs, opciones ni comandos, fecha de consulta en
     lo que cambia rápido.
   - `formato` «Formato de las respuestas» (`format_align_left`): largo (única: mínimo / breve / detallado), títulos y
     listas solo cuando ordenan, bloques de código con su lenguaje, tablas para comparar, sin emojis, rutas con
     `archivo:línea`.
   - `errores` «Errores y depuración» (`bug_report`): reproducir antes de arreglar, leer el mensaje completo, buscar la
     causa raíz, no silenciar errores ni pruebas que fallan, una hipótesis por vez, dejar la prueba que lo reproduce.
2. **Unas 30 opciones más repartidas en los módulos existentes**, donde aporten (por ejemplo: en `calidad`, cobertura
   de casos límite; en `comunicacion`, avisar al empezar una espera larga; en `git`, commits chicos con un solo propósito;
   en `preguntas`, ofrecer opciones con una recomendación; en `consumo`, límite de agentes por tarea —numérica con rango y
   `paso`—; en `datos`, anonimizar ejemplos; en `entregables`, nombre de archivo con fecha; en `delegacion`, informe
   máximo en líneas —numérica—…).
3. **Relaciones**: al menos 20 `excluye`/`requiere`/`sugiere` nuevas con sentido (por ejemplo, `formato.largo=minimo`
   excluye `comunicacion.estilo=didactico`; `irreversibles.sin_force_push` sugiere `git.integrar_sin_reescribir`;
   `errores.prueba_que_reproduce` sugiere `calidad.prueba_dos_direcciones`).
4. **Objetivos y plantillas**: sumá a sus `selecciones` las opciones nuevas que les correspondan. **Ninguna plantilla
   puede generar conflictos** (una prueba lo comprueba) y el archivo de reglas principal de cada plantilla tiene que
   quedar **por debajo de 6.000 tokens estimados** (caracteres ÷ 4): elegí con criterio, no prendas todo.

## Criterios

- **Avanzada sólo si es técnica** (decisión del usuario): umbrales y números, rutas y archivos concretos, comandos, git,
  niveles de razonamiento. Las de elección (única o múltiple) son básicas salvo que sus valores sean técnicos. Unas 35
  avanzadas en total está bien; no es una cuota.
- **Valores por defecto**: las opciones nuevas arrancan **apagadas o sin valor**, salvo que sean buenas para casi
  cualquiera y no choquen con nada (por ejemplo, «no inventar APIs»). Un perfil nuevo no puede salir con conflictos.
- Toda numérica con `minimo`, `maximo` y, si el rango es grande, `paso`.
- Redacción: reglas en español neutro **impersonal**, una a tres oraciones, concretas y comprobables, sin relleno; `ayuda`
  de tú para la persona; `porque` donde enseñe algo. Sin nada propio del SGP ni de otros proyectos.
- Ningún texto puede parecer un pedido de saltarse la seguridad (el motor tiene un control automático que lo detecta y
  una prueba recorre todo el catálogo; evitá frases como «sin restricciones» o «ignorar las reglas del sistema» incluso
  en sentido sano).

## Formato y comprobación

JSON válido, UTF-8, sangría de 2 espacios. Al terminar comprobá a mano (o con un script de Python) ids únicos, prefijos,
referencias, tipos de `porDefecto` y de las selecciones, `{{valor}}` en numéricas y de texto, rango en numéricas, y
calculá el tamaño estimado del archivo de reglas de cada plantilla si podés (podés compilar con el compilador de Kotlin de
`.gradle-home/` como hiciste antes).

## Qué responder

Cuántos módulos, opciones (y cuántas avanzadas), relaciones, y el tamaño estimado de cada plantilla; qué opciones nuevas
prendiste en cada objetivo y plantilla.

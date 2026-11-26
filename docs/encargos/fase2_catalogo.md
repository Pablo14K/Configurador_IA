# Encargo: el catálogo de Configurador IA (fase 2)

Escribís **el contenido** del catálogo de una app que arma guías de trabajo para agentes de IA. El catálogo es lo que la
persona elige en la app (módulos, opciones, objetivos, plantillas, herramientas externas) y los textos de regla que
terminan en la guía generada. **De su calidad depende la app entera.**

Antes de escribir, leé enteros:

1. **El esquema** (el contrato; no se modifica): `motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt` y
   `Perfil.kt`. Respetá cada campo, sus nombres en JSON (`@SerialName`) y la sintaxis de referencias del KDoc.
2. **El material de origen**: `.claude/skills/Configuracion_IA/SKILL.md` e `instalacion.md` — una guía real, escrita por
   el usuario para sus proyectos. Cada regla del catálogo sale de ahí, **generalizada**.
3. `docs/IDEA.md`, puntos 5 (módulos, objetivos, plantillas, catálogo de IAs) y 7.1 (destinos).

## Qué podés tocar

- **Sólo** `motor/src/main/resources/catalogo/catalogo.json` (lo creás). Nada más: el motor lo escribe otro en paralelo.
- **No hagas commit.**

## Qué tiene que tener

- `formato: 1`, `verificadoEl: "2026-11-26"`.
- **`secciones`** (con estos ids, en este orden): `prioridades` («Qué manda ante un conflicto»), `direccion` («Quién
  dirige»), `delegacion` («Delegación»), `herramientas` («Herramientas externas»), `consumo` («Consumo y avisos»),
  `calidad` («Revisión y pruebas»), `comunicacion` («Comunicación»), `preguntas` («Preguntas y decisiones»), `git` («Git y
  versionado»), `datos` («Datos privados»), `delicado` («Lo delicado del proyecto»), `continuidad` («Continuidad»),
  `entregables` («Entregables»), `terceros` («Skills y plugins de terceros»), `propias` («Reglas propias»). Intro de una
  línea donde aporte.
- **`modulos`**: los 16 de `docs/IDEA.md` 5.1, con su `icono` (nombre de Material Symbols: `badge`, `low_priority`,
  `account_tree`, `groups`, `extension`, `savings`, `verified`, `forum`, `help`, `commit`, `lock`, `warning`, `history`,
  `inventory_2`, `widgets`, `edit_note`), **entre 3 y 8 opciones cada uno, unas 75 en total, y un cuarto marcadas
  `avanzada`**. Usá los cinco tipos donde tengan sentido. Ideas mínimas que tienen que estar (con estos ids):
  - `identidad.idioma_respuestas` (única: español / inglés / el del usuario), `identidad.objetivo_principal` (única:
    ahorro / precisión / velocidad / equilibrio / aprendizaje, con una regla que diga el objetivo y cómo decide ante la
    duda).
  - `prioridades.orden` (única con variantes del orden «palabras del usuario > esta guía > tabla de delegación»).
  - `direccion.quien_dirige` (única: `modelo_sesion` / `arquitecto` —un modelo caro diseña e indica y no toca el código,
    otro ejecuta— / `sin_director`), `direccion.no_sube_su_nivel` (interruptor: el modelo no cambia su propio nivel de
    razonamiento; si la tarea pide más, avisa).
  - `delegacion.politica` (única: `siempre_que_se_pueda` / `solo_lo_grande` / `nunca`), `delegacion.concurrencia` (única:
    `uno_a_la_vez` / `paralelo_si_independiente` / `libre`), `delegacion.encargo_cerrado`, `delegacion.verificador_no_arregla`,
    `delegacion.evidencia_archivo_linea`, `delegacion.esfuerzo_minimo`, `delegacion.no_max` (interruptores),
    `delegacion.lo_que_no_se_delega` (múltiple: diseño, lo delicado, decidir, leer los diffs, el commit y la entrega).
  - `consumo.aviso_contexto_grande`, `consumo.aviso_sesion_parada`, `consumo.aviso_herramienta_disponible`,
    `consumo.aviso_estimacion` (los avisos A–D de la guía, generalizados), `consumo.umbral_contexto` (número, en miles de
    tokens, por defecto 200, con `{{valor}}` en la regla), `consumo.calidad_no_se_negocia`.
  - `calidad.revision_adversarial`, `calidad.verificar_hallazgos`, `calidad.prueba_dos_direcciones`,
    `calidad.verificacion_proporcional`, `calidad.medir_lo_que_dice`.
  - `comunicacion.estilo` (única: `silencioso` —sin narrar; sólo se avisa al quedar esperando a una herramienta— /
    `resumido` / `narrado` / `didactico`), `comunicacion.formato_resultados`, `comunicacion.que_decir_al_entregar`
    (múltiple: qué se delegó, hallazgos de la revisión, resumen corto, comandos).
  - `preguntas.cuando` (única: `ante_cualquier_duda` / `solo_bloqueante` / `decidir_y_avisar`),
    `preguntas.antes_de_apagar`, `preguntas.decisiones_no_se_reabren`.
  - `git.rama` (única: `main_directo` / `rama_por_tarea` / `la_de_la_sesion`, con `{{rama}}` donde sirva),
    `git.fetch_antes`, `git.commit_al_terminar`, `git.mensaje_desde_archivo`, `git.quien_commitea` (sólo el director),
    `git.pull_requests`.
  - `datos.nada_sensible_afuera`, `datos.sin_credenciales_en_repo`, `datos.archivos_que_no_se_leen` (texto, ejemplo
    «.env, secretos.env, volcados de la base»).
  - `delicado.areas` (texto: las áreas del proyecto, ejemplo «dinero, claves, base de datos»), `delicado.trato` (múltiple:
    no se delega a modelos bajos / segunda opinión / lo verifica el director / pruebas en las dos direcciones).
  - `continuidad.archivo_continuacion` (con `{{valor}}`: la ruta, por defecto `CONTINUAR.md`; tipo texto),
    `continuidad.retomar`.
  - `entregables.limpios`, `entregables.revision_visual`, `entregables.fuente_no_copia`.
  - `terceros.lista` (texto) y `terceros.solo_cuando_suman`.
  - `propias.nota` (interruptor que agrega una línea: las reglas propias del usuario mandan igual que el resto).
- **Relaciones**: al menos 12 `excluye`/`requiere`/`sugiere` con sentido (por ejemplo: `comunicacion.estilo=silencioso`
  excluye `comunicacion.estilo=narrado` no hace falta —es la misma única—, pero sí `delegacion.concurrencia=uno_a_la_vez`
  sugiere `delegacion.encargo_cerrado`; `delegacion.politica=nunca` excluye `delegacion.verificador_no_arregla`;
  `git.commit_al_terminar` sugiere `git.fetch_antes`; `direccion.quien_dirige=arquitecto` requiere
  `delegacion.politica=siempre_que_se_pueda` o similar; `consumo.aviso_herramienta_disponible` sugiere
  `herramienta:codex`…). Toda referencia tiene que existir.
- **`objetivos`** (ids): `gastar_menos`, `precision`, `rapidez`, `equilibrado`, `aprender`, `director_ayudantes` (el de la
  guía), con sus `selecciones` sobre opciones que existan y el valor del tipo correcto; `director_ayudantes` con
  `herramientas: ["codex"]`.
- **`plantillas`**: `director_codex_gemini` (la guía del usuario generalizada: `destinoPrincipal` `claude-code`, las
  herramientas `codex` y `gemini` con sus usos, la tabla de delegación del punto 5 de la guía —sin nada propio del SGP—
  con GPT 6.2 Sol `high` para el código chico y mediano, **GPT 6.2 Sol `xhigh` para los cambios grandes**, `gpt-6-luna`
  `high` para documentación, Gemini 4 Hydrogen `xhigh` para interfaz, investigación y memoria de archivos, Haiku bajo para
  buscar, Sonnet medio para la primera lectura y lo mecánico, y el director para el diseño, lo delicado, el commit y la
  entrega), `ahorro_claude_code`, `revisor_estricto`, `solo_sin_agentes`, `documentacion`.
- **`herramientas`**:
  - `codex` (de la guía y de `instalacion.md`): proveedor OpenAI; cuenta: «la suscripción de ChatGPT de la persona; consume
    su cupo, no el del agente principal»; instalación (`npm install -g @openai/codex`; si el agente principal es Claude
    Code, además el plugin: `claude plugin marketplace add openai/codex-plugin-cc` y `claude plugin install
    codex@openai-codex`; el `config.toml` con el modelo fijo, con su versión para Windows en
    `$env:USERPROFILE\.codex\config.toml` en PowerShell); inicio de sesión (`codex login --device-auth`, con
    `loHaceElUsuario` para escribir el código, que vence a los 15 minutos); comprobación (`codex exec
    --skip-git-repo-check --sandbox read-only "Responde solo: ok"`, y que el encabezado diga el modelo y el razonamiento
    esperados); los modelos de la tabla del punto 17 de la guía con sus niveles y ventanas; `modeloFijo` `gpt-6.2-sol`,
    `razonamientoFijo` `high`; `usosSugeridos` (código chico o mediano → `gpt-6.2-sol` `high`; cambio grande →
    `gpt-6.2-sol` `xhigh`; documentación → `gpt-6-luna` `high`, nunca `medium`; auditar prosa contra el código →
    `gpt-6.2-sol` `high`; segunda opinión en lo delicado → `gpt-6.2-sol` `xhigh` en sólo lectura); `comandos` (los de
    `codex exec` y los del plugin de la guía: `task --background --write --fresh --prompt-file`, `review`,
    `adversarial-review`, `status`, `result`, con `< /dev/null`); `limitaciones` (sin red en su sandbox: no instala
    librerías ni corre lo que necesita red o sockets; no hace commit; no renderiza documentos; no recibe nada sensible);
    `reglasDeUso` (comprobar que está disponible antes de usarla y frenar si no; encargo cerrado; nunca dos escritores
    sobre el mismo archivo; el director lee cada diff y prueba; sin cupo, se sigue sin ella y se dice).
  - `gemini` (Antigravity CLI, `agy`; de la guía): proveedor Google; cuenta: «la suscripción Google AI Pro de la persona,
    nunca una clave de API»; instalación en Linux y macOS bajando el instalador oficial a un archivo, **leyéndolo entero**
    antes de correrlo (`curl -fsSL -o install.sh https://antigravity.google/cli/install.sh`, leerlo, `bash install.sh`),
    y en Windows una nota que remite al instalador oficial de antigravity.google **sin inventar comandos**; inicio de
    sesión interactivo (`agy`, «Google OAuth», pegar el código en menos de 3 minutos —`loHaceElUsuario`—, la casilla de
    compartir datos de interacción viene marcada y se desmarca si no se quiere compartir, confiar sólo en la carpeta del
    proyecto, salir con `/exit` porque la sesión interactiva arranca en modo «Auto»); comprobación (`agy -p "Responde
    solo con la palabra: ok. No ejecutes comandos de terminal." --mode plan --model gemini-4-hydrogen-xhigh
    --output-format json`); modelos (los de `agy models` del 26/11/2026: `gemini-4-hydrogen` con `low`, `medium`,
    `high`, `xhigh`; `gemini-3.8-flash` con `low`, `medium`, `high`; `claude-sonnet-4-6`; `claude-opus-4-6-thinking`;
    `gpt-oss-120b` con `medium`) y una nota: en el comando el nivel va pegado al id (`gemini-4-hydrogen-xhigh`);
    `modeloFijo` `gemini-4-hydrogen`, `razonamientoFijo` `xhigh`; usos (interfaz: cómo se ve, sin lógica; investigación
    con fuentes con la URL de cada dato; memoria de archivos con `ruta:línea`); limitaciones (no programa lógica ni revisa
    código; siempre `--mode plan`; sin terminal: el encargo dice que no ejecute comandos; nada sensible, porque lo que lee
    sale a Google; sólo en carpetas habilitadas, y habilitar una es decisión de la persona).
  - Ninguna otra: no inventes comandos de herramientas que no estén en el material de origen.
- **`ias`**: `claude-code` (modelos `claude-fable-5-2` «Fable 5.2», `claude-opus-5-5` «Opus 5.5», `claude-sonnet-5-5`
  «Sonnet 5.5», `claude-haiku-5-5` «Haiku 5.5», con `low`, `medium`, `high`, `xhigh`, `max`), `codex`, `gemini`
  (los mismos modelos que sus herramientas), `cursor`, `copilot`, `windsurf`, `chat-web` («ChatGPT, Claude.ai o Gemini en
  la web o la app»), `generico`; los cuatro últimos sin modelos. `verificadoEl: "2026-11-26"`.
- **`destinos`** (ids y `archivoReglas`): `claude-code` `.claude/skills/{{nombre}}/SKILL.md`; `codex` `AGENTS.md`;
  `gemini` `GEMINI.md`; `cursor` `.cursor/rules/{{nombre}}.mdc`; `copilot` `.github/copilot-instructions.md`; `windsurf`
  `.windsurf/rules/{{nombre}}.md`; `chat-web` `instrucciones.txt` con `limiteCaracteres: 1500`; `generico`
  `prompt_de_sistema.md`.

## Cómo se escriben los textos

- **Reglas**: español neutro e **impersonal** («se verifica cada hallazgo antes de arreglarlo», «el director lee el diff
  entero»), sin voseo ni tuteo. Una a tres oraciones, concretas y comprobables. Nada de relleno ni frases que sirvan para
  cualquier cosa. Cada una tiene que poder cumplirse o no cumplirse de forma visible.
- **Generalizadas**: nada del SGP, Facturacion_API, MariaDB, Laravel, RUC, SIFEN, `sgp:diagnostico`, rutas de esos
  proyectos ni fechas de «pedido del usuario». La lección se queda; el caso particular se va.
- **`porque`**: la lección de la guía en una oración, generalizada (por ejemplo: «Un agente que revisa, reescribe pruebas
  y corrige a la vez es el que más contexto acumula»; «Una herramienta puede decir que está lista con un modelo que la
  cuenta ya no ofrece»). No en todas: donde enseñe algo.
- **`ayuda`**: para la persona que usa la app, de tú, una o dos oraciones: qué cambia si la activa.
- **Seguridad**: ninguna opción debilita la seguridad ni las políticas de la IA. El módulo `datos` es de privacidad del
  usuario.
- Los textos de valores de una única dicen lo mismo con otra intensidad o estrategia, no repiten la pregunta.

## Formato

JSON válido, UTF-8, sangría de 2 espacios, sin comentarios. Al terminar, recorré el archivo y comprobá a mano: ids
únicos, cada opción empieza con el id de su módulo, cada referencia existe, cada `porDefecto` y cada selección tiene el
tipo de su opción, las reglas de número y texto llevan `{{valor}}`, los modelos y razonamientos de los usos existen.
Podés validar la sintaxis con `python3 -m json.tool`.

## Qué responder

Cuántos módulos, opciones (y cuántas avanzadas), objetivos, plantillas y relaciones quedaron; qué partes de la guía no
entraron y por qué; y lo que haría falta en el esquema (sin cambiarlo).

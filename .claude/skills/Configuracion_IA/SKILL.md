---
description: Cómo se delega y se trabaja con las IAs en Configurador_IA (copia adaptada de la guía del SGP y Facturacion_API). Quién dirige (modo normal y modo Fable), a quién se delega cada cosa con su modelo y nivel de razonamiento (Codex con GPT 6.2 Sol, Gemini 4 Hydrogen por Antigravity, agentes de Claude), los avisos A–D de consumo, la revisión y las pruebas, las reglas de git, preguntar antes de apagar algo, qué decir al entregar y el plan de continuación. Usala al empezar toda tarea que se pueda repartir, antes de delegar a un agente, de dirigir con Fable, de retomar una sesión parada o de usar Codex o Gemini. La receta para instalarlos en un contenedor nuevo está en instalacion.md, en esta carpeta.
---

# Configuracion_IA: cómo se delega y se trabaja con las IAs

Pedido del usuario (20/11/2026): las reglas de cómo se reparte y se trata el trabajo con las IAs salieron de los `CLAUDE.md` y
viven acá. **Este archivo es el mismo en el SGP y en Facturacion_API** (`.claude/skills/Configuracion_IA/`): cada repositorio
se abre solo, así que **si cambia una regla, cambia en los dos**. **Configurador_IA tiene una tercera copia, adaptada**
(pedido del usuario, 26/11/2026): **todo lo que en la guía iba con GPT 6.2 Astra va con GPT 6.2 Sol, con el mismo nivel de
razonamiento** (`xhigh` en los cambios grandes), y **Gemini va con 4 Hydrogen en `xhigh`** (punto 7); el resto es igual. Lo que es del proyecto —su negocio, su convención de código,
su forma de versionar y entregar— sigue en su `CLAUDE.md`.

**El objetivo es gastar los tokens donde rinden**: si un modelo más bajo hace el mismo trabajo con la misma calidad, lo hace
ese modelo. Y el gasto no está en los agentes: está en cuánto contexto vuelve a leer quien dirige en cada turno.

**Estas reglas mandan igual que el `CLAUDE.md` del proyecto y se leen antes de delegar algo, de pedir una segunda opinión o de
reinstalar las herramientas.** Codex también lee los archivos del proyecto, pero la decisión es del director.

Cómo se instalan y se inician sesión Codex, Gemini y las skills en un contenedor nuevo: **`instalacion.md`**.

## 1. Qué manda cuando hay un conflicto

1. **Las palabras del usuario en la tarea** («sin agentes», «todo con Opus alto», «hacelo en paralelo, hay prisa»).
2. **Esta skill.**
3. **La tabla de delegación** (punto 5).

## 2. Quién dirige

- **Modo normal**: dirige y guioniza **el modelo de la sesión, con el nivel de pensamiento que fije el usuario**, salvo que
  diga otra cosa. El modelo no cambia su propio nivel: si una tarea parece pedir más, avisa. El director analiza, decide el
  diseño, escribe los encargos, reparte, verifica, hace el commit, la versión, `HISTORIAL.md` y la entrega.
- **Modo Fable** (la sesión corre en Fable 5.2 u otro modelo Fable): Fable es **el arquitecto maestro**. Diseña, dirige e
  indica; **no trabaja directamente sobre el código** (no edita, no corre comandos sobre el repositorio, no hace commit). Lo
  hace **Opus 5.5**, con **el nivel de razonamiento que indique Fable**, lanzado como agente. Fable lidera porque su turno
  cuesta el doble que el de Opus (precio de lista: 2×); por eso se usa para decidir, no para teclear.

## 3. Los avisos que frenan antes de gastar

Todos se hacen con `AskUserQuestion` y **no se sigue hasta que el usuario responda**. Salen de la auditoría 7.235.1
(14–15/11/2026), que costó 4 ventanas de 5 horas con Fable al frente: 103 turnos de Fable con 618.000 a 786.000 tokens de contexto
cada uno (≈ US$152), cinco reescrituras del caché tras cada corte (≈ US$35) y un solo verificador que revisó, reescribió
pruebas y corrigió (290 turnos, ≈ US$47, el mayor gasto individual). De ahí también el agente único y el verificador que no arregla.

**Aviso A: antes de dirigir con Fable.** Lo primero es medir cuántos tokens vuelve a leer en cada turno (el contexto de la
sesión) y avisar: el tamaño, que cada turno lo relee entero al doble del precio de Opus, y las salidas (compactar, abrir una
sesión nueva que arranque de un archivo de encargo corto, seguir igual, o que dirija Opus; **con cualquiera de ellas la lectura y lo mecánico siguen yendo a agentes de Claude**, punto 5). Cómo se mide, sin abrir el
contenido del registro:

```bash
python3 - <<'EOF'
import json,glob,os
f=max(glob.glob(os.path.expanduser('~/.claude/projects/*/*.jsonl')),key=os.path.getmtime)
u=None
for l in open(f,encoding='utf-8'):
    try:o=json.loads(l)
    except: continue
    m=o.get('message') or {}
    if o.get('type')=='assistant' and m.get('usage') and not o.get('isSidechain'): u=m['usage']
print('contexto que se relee por turno:',((u.get('cache_read_input_tokens',0)+u.get('cache_creation_input_tokens',0))//1000),'mil tokens')
EOF
```

**Aviso B: retomar una sesión parada.** Un corte de uso, o más de una hora sin turnos, deja caducar la memoria de contexto:
el siguiente turno **reescribe el contexto entero** (1,25× el precio de lectura, el doble en Fable). Se avisa igual que en el
A: cuánto se reescribe, cuánto cuesta y las mismas salidas. Vale en modo Fable siempre; con otro modelo, cuando el contexto es
de cientos de miles de tokens. Reanudar un agente que falló cuesta lo mismo: se hace una vez, no en cadena. **Cambiar de
modelo con `/model` también invalida el caché** (el 19/11/2026 se midieron unos 399 mil tokens escritos de nuevo): conviene
hacerlo al empezar una tarea nueva.

**Aviso C: ¿está Codex?** Antes de una tarea que prevé usar a Codex —escribir, revisar o dar una segunda opinión, y siempre
antes de la de lo delicado— se comprueba que está disponible **de verdad**: `codex-companion.mjs setup --json` con `ready: true`
**y un `codex exec` con el modelo que se va a usar que responda** (el 20/11/2026 daba `ready: true` con el modelo fijo retirado
de la cuenta; ver `instalacion.md`). Si no está (plugin sin instalar, sin sesión, sin cupo o el modelo no está en la cuenta),
**se avisa y no se sigue hasta que el usuario decida**: seguir sin Codex (se dice en la entrega) o primero iniciar sesión (se le
pasa el enlace y el código de `codex login --device-auth`, que sólo él puede escribir). No se reinstala nada ni se sigue sin
avisar. En un contenedor nuevo casi siempre falta: el aviso va al principio, no en la entrega.

**Aviso D: cuántas ventanas de 5 horas cuesta el encargo, con Fable y con Opus 5.5.** Antes de un encargo del tipo que se
dirigiría con Fable —una auditoría, un cambio que cruza módulos, varias tandas de agentes—, y siempre que la sesión corra en
Fable, se le dice al usuario cuántas ventanas alcanzará con cada modelo, una junto a la otra, para que elija. El aviso trae:

- **Con Fable al frente**: ventanas estimadas, y qué parte es de Fable y cuál de los agentes.
- **Con Opus 5.5 dirigiendo solo**: ventanas estimadas. Un turno de Opus cuesta la mitad que uno de Fable con el mismo contexto,
  pero sin el diseño de Fable: se dice qué se pierde y qué se gana.
- **Que es una estimación**, con el rango, y que no se ve cuánto de la ventana actual ya se gastó.
- Las salidas de siempre: compactar o abrir una sesión nueva desde un archivo de encargo, y no hacerlo.

**Cómo se estima** (aproximado, precio de lista de la API, sólo para comparar): un turno del director cuesta ≈ US$0,8 por cada
millón de tokens de contexto que relee (el doble que Opus, ≈ US$0,4) más su salida; un agente que hace una tanda cuesta entre
US$15 y US$50; un corte de uso agrega la reescritura del contexto entero. **Referencia medida**: la auditoría 7.235.1 gastó el
equivalente a unos US$290 en cuatro ventanas, o sea unos **US$70 por ventana**. Ventanas ≈ (turnos del director × costo por
turno + costo de los agentes) ÷ 70. Se redondea hacia arriba y se da un rango, nunca un número solo. Después de la tarea, si el usuario lo pide, se mide lo real
del registro de la sesión y se compara con lo avisado, para afinar la referencia.

## 4. Un solo agente a la vez

- Si el director (Fable, Opus o el modelo de la sesión) tiene que delegar, **delega a un solo agente a la vez** y espera su
  informe antes de lanzar otro. El trabajo en paralelo gasta muchos tokens y **no hay prisa, a no ser que el usuario lo dicte**
  en esa tarea.
- **Sólo Codex y Gemini trabajan en paralelo**, porque su cupo es aparte del de Claude.
- **Un agente, un alcance**: el que verifica revisa e informa y **no arregla**; el arreglo, si hace falta, lo escribe Codex o un
  agente más barato. Un agente que revisa, reescribe pruebas y corrige código junto es el que más contexto acumula.
- El esfuerzo del agente es el más bajo que alcance; **`max` no se usa** salvo que el usuario lo pida en esa tarea.

## 5. Qué se delega y a quién

**Regla permanente: se delega a un agente de Claude cada vez que se pueda** (pedido del usuario, 26/11/2026: «sin importar qué
opción se tome, siempre se aplicará cada que se pueda un agente delegado para sacar mejor provecho a los límites de tokens»).
Vale en cualquier modo y con cualquier salida del Aviso A (compactar, seguir igual, Fable): **no es una opción que se
pregunte, es el modo de trabajo**. Al empezar una tarea, antes de leer nada grande, el director separa qué parte es lectura,
búsqueda, verificación por lectura o trabajo mecánico, y **esa parte va a un agente de Claude**, el más barato que alcance:

- **Haiku, bajo**: buscar, mapear dónde vive algo, leer registros y listar usos.
- **Sonnet, medio**: la primera lectura de cada hallazgo contra el código (informa si se sostiene y con qué `archivo:línea`; no
  arregla), la edición mecánica y leer los resultados de la batería (devuelve sólo lo que falló).
- **Lo que no se delega y se queda con el director**: el diseño, lo delicado (dinero, seguridad, base), decidir, leer los diffs,
  verificar el arreglo en las dos direcciones, el commit y la entrega. De cada hallazgo que se va a arreglar, el director lee
  las líneas que el agente citó: lo que el agente informa se comprueba por `archivo:línea`, nunca se acepta sin mirar.

**Codex sigue siendo primero para escribir código y documentación** (su cupo es aparte del de Claude); los agentes de Claude
toman lo que Codex no: la lectura, la verificación por lectura y lo mecánico.

**Por qué rinde** (medido el 25/11/2026 en el SGP): el director releyó una mediana de 425 mil tokens por turno (294 millones en
el día) y 164 de sus 301 llamadas por Bash fueron lectura; un agente arranca con unos 110 mil tokens fijos, **no relee el
repositorio**, y uno acotado (Sonnet, 47 turnos) releyó 6,8 millones. Lo que se lee dentro del agente no entra al contexto
del director: sólo vuelve el informe.

**Cuándo no** (lo que ya manda esta skill, sin cambios): el usuario dijo «sin agentes»; lo delicado lo diseña y verifica el
director; el encargo cuesta más que la tarea; una tarea corta de un solo archivo.

**La calidad del trabajo final no se negocia** (pedido del usuario, 26/11/2026): delegar es para gastar menos, nunca para
entregar peor. Si un agente más barato no alcanza con la misma calidad, se sube de modelo o lo hace el director; **ante la
duda gana la calidad, no el ahorro**. En concreto:

- Todo informe de un agente trae su evidencia (`archivo:línea`), y el director comprueba lo que va a usar.
- Un informe vago, incompleto o que no se sostiene no se acepta ni se «arregla» a ojo: se rehace con el modelo siguiente
  (Haiku, después Sonnet, después el director) o lo lee el director.
- Lo que el agente no llegó a ver no se da por revisado: la entrega dice qué se leyó y qué no.
- Lo delicado no baja de modelo (sigue igual la regla de «Lo delicado de cada proyecto», debajo de la tabla), y la verificación y las pruebas del director
  no se omiten por haber delegado.
- Si en una tarea delegar empeora el resultado (informes que hay que rehacer, hallazgos falsos), se deja de delegar esa parte
  y se anota.

**Cómo, para que no salga más caro**: un agente a la vez (punto 4); encargo cerrado y corto que pide un informe corto con
`archivo:línea` y **limita el alcance** (los agentes de Opus que escribieron código dieron entre 210 y 434 turnos y releyeron
de 57 a 183 millones de tokens; el de Sonnet acotado, 47); **el caché no se comparte entre modelos**, así que los encargos del
mismo modelo van uno tras otro y no se alterna Haiku, Sonnet y Opus sin necesidad; el agente no hace commit. Después de la
tarea se mide lo gastado y se compara con lo esperado.

| Situación | Quién | Modelo y nivel |
|---|---|---|
| Buscar o mapear código, sin cambiar nada | Agente de lectura | Haiku, bajo |
| Trabajo grande y mecánico: muchos archivos parecidos, exploración amplia, renombres, fichas de campos, pruebas repetitivas | Codex, en segundo plano; Sonnet si Codex no tiene cupo | Codex GPT 6.2 Sol `high`; Sonnet, medio |
| Código chico o mediano con sus pruebas (un arreglo, una validación, una pantalla, una regla acotada) | Codex | GPT 6.2 Sol `high` (el fijo) |
| **Cambio grande o importante, dirigido por el director** (varios archivos acoplados, una regla delicada, un diseño que cruza módulos) | Codex, o el director solo, o los dos en paralelo (punto 6) | **GPT 6.2 Sol `xhigh`** («Muy alto»; antes Astra) |
| Documentación | Codex | `gpt-6-luna` `high`, nunca `medium`; un documento largo, con el fijo y repartido en partes |
| Auditar prosa o documentación contra el código | Codex, sólo lectura | GPT 6.2 Sol `high` |
| Interfaz (HTML, CSS, animaciones), investigación con fuentes, memoria de archivos | Gemini, sin lógica ni revisión | Gemini 4 Hydrogen `xhigh` |
| Segunda opinión en dinero, seguridad, la base o un diseño (en Facturacion_API: claves, empresas, emisión) | Codex `adversarial-review` (nivel `high`; para `xhigh`, el punto 6), y un agente Opus de sólo lectura si amerita | GPT 6.2 Sol |
| Diseñar y verificar lo de dinero, seguridad, base y concurrencia; lo que corre contra la base | El director (modo Fable: Opus bajo el diseño de Fable) | el suyo |
| Verificar hallazgos, versión, `HISTORIAL.md`, commit y entrega | El director (modo Fable: Opus) | el suyo |
| Correr la suite, regenerar un PDF | Directo en la consola, sin agente | — |
| Tarea corta, de un solo archivo, o cuando el encargo cuesta más que hacerla | El director | — |

**Lo delicado de cada proyecto**: en el SGP, el dinero, la seguridad, la base (y su concurrencia, que diseña y verifica el
director); en Facturacion_API, las claves, las empresas, la emisión y el XML; en Configurador_IA, que nada de lo que la app genera
rodee la seguridad de la IA, los permisos de Android, la firma del APK y sus claves, y la privacidad de los perfiles del usuario. **No se delega a un modelo más bajo sin la
revisión de Codex en `xhigh`** y la verificación del director; lo que escribe Codex en `xhigh` también pasa por esa revisión,
con el modelo fijo. Con Codex autorizado a escribir (decisión del usuario del 14/11/2026), el director **lee cada diff y
prueba cada arreglo en las dos direcciones** igual.

## 6. Codex

**Es el plugin `codex@openai-codex`, con la cuenta de ChatGPT del usuario (plan Plus).** El consumo es del cupo de ChatGPT, no
del de Claude. **Es regla permanente y está autorizada**: en cada tarea se mira qué le toca a Codex y se corren sus comandos
sin pedir permiso (salvo lo que frena el Aviso C).

**Comandos** (desde Bash; Claude no puede teclear `/codex:…`):

```bash
node ~/.claude/plugins/cache/openai-codex/codex/*/scripts/codex-companion.mjs task --background --write --fresh --prompt-file F < /dev/null
node ~/.claude/plugins/cache/openai-codex/codex/*/scripts/codex-companion.mjs review --base HEAD~1 --wait < /dev/null
node ~/.claude/plugins/cache/openai-codex/codex/*/scripts/codex-companion.mjs adversarial-review [--base REF] "foco" < /dev/null
node ~/.claude/plugins/cache/openai-codex/codex/*/scripts/codex-companion.mjs status <id>
node ~/.claude/plugins/cache/openai-codex/codex/*/scripts/codex-companion.mjs result <id>
```

(`task` con `--background` y después `status` y `result`; los `*` son la versión del plugin.)

`< /dev/null` siempre en segundo plano: sin él se cuelga esperando teclado. **`review` y `adversarial-review` corren siempre en
primer plano** (aceptan `--background` pero no lo usan): para seguir trabajando mientras revisa, se lanzan con la opción de
segundo plano de la herramienta Bash. Un cambio sin confirmar se revisa sin `--base`. **`review` y `adversarial-review` no
aceptan `--effort`** (el plugin lo toma por texto del foco y no lo aplica; se vio en `scripts/lib/args.mjs`, 20/11/2026): usan
el nivel de `~/.codex/config.toml`, `high`. **Para una segunda opinión en `xhigh`** se lanza `task --effort xhigh` **sin
`--write`** (sólo lectura) con un encargo de revisión adversarial. Segunda opinión o diagnóstico cuando algo
no sale: `/codex:rescue` (el skill `codex:rescue` o el agente `codex:codex-rescue`).

**Modelo y razonamiento**

- **Fijo: GPT 6.2 Sol en `high`** (desde el 20/11/2026; antes GPT 6.1 Sol). Lo fija `~/.codex/config.toml`; el plugin no pasa
  `--model` ni `--effort`, así que manda ese archivo. Para una revisión de lo delicado se sube a `xhigh` con `task --effort xhigh`
  de sólo lectura (ver arriba), sin tocar el archivo.
- **Cambios grandes o importantes, dirigidos por Claude: GPT 6.2 Sol en `xhigh`** (pedido del usuario, 20/11/2026, con
  Astra; en Configurador_IA pasó a Sol el 26/11/2026, mismo razonamiento): `--effort xhigh` en esa llamada (el fijo ya es Sol). **Lo dirige el director**: decide el diseño, escribe el encargo completo
  y cerrado, reparte los archivos (nunca dos escritores sobre el mismo), lee el `git diff` entero y prueba en las dos
  direcciones antes de commitear; el commit, la versión y la entrega siguen siendo suyos. **Codex no tiene base ni red**: las
  pruebas, el guion SQL y todo lo que corra contra MariaDB los corre el director.
- **Documentación: `--model gpt-6-luna --effort high`** (pedido del usuario, 15/10/2026). Se midió con la misma tarea: el modelo
  fijo tardó 70 s; `gpt-6-luna` en `medium` 23 s pero **dejó huecos** (no decía que el documento y el nombre son obligatorios,
  ni el mínimo de 4 letras, ni la regla del RUC) y escribió frases vagas; en `high` tardó 31 s y dio las mismas reglas. Por eso
  **nunca `medium` para documentación**. **Un documento largo no va con el modelo rápido** (el manual de usuario del SGP,
  7.191.12): `gpt-6-luna` entregó 27 páginas con dos frases por pantalla y rellenó con el mismo párrafo genérico. Salió bien **el
  modelo fijo repartido en partes en paralelo** —un archivo por parte, cada encargo con sus capítulos y sus capturas— con la
  **prohibición explícita de relleno** en el encargo; el director arma el esqueleto (el generador) y verifica que ninguna
  oración se repita. La ayuda de una pantalla se contrasta con el código antes de
  aceptarla, como todo hallazgo. **El código, las pruebas y las revisiones nunca van con `gpt-6-luna`.**
- Los modelos que ofrece la cuenta y sus niveles, en el punto 17.

**El encargo es completo y cerrado**: qué archivos puede tocar y cuáles no; qué leer antes; las reglas que no pueden fallar
(nunca `artisan migrate` ni `RefreshDatabase` en el SGP, la lógica de negocio donde manda su `CLAUDE.md`, la hora con
`ahora_bd()`, todo en español, ningún token ni clave en el texto ni en un archivo); «no inventes lo que hace el sistema: leé el
código que decide cada afirmación»; cómo se comprueba (`php -l`; no tiene base ni red, las pruebas las corre el director) y qué
responder (qué leyó para decidir cada cosa). **Un encargo de pruebas pide que las ejecute y muestre el resultado** (en la
7.235.1 las del SGP no se habían corrido y no probaban lo que decían: se pagó la revisión dos veces).

**Código chico y mediano: lo escribe Codex** (pedido del usuario, 17/10/2026: «desde ahora delegarás más veces a Codex para que
trabaje en código; las últimas veces sólo lo usabas para la revisión adversarial, que deberías hacer vos»), con el modelo fijo,
en segundo plano; **mientras trabaja, el director hace otra parte en paralelo o lo ayuda**: lee lo que va escribiendo y le
corrige el encargo si se quedó corto. **Grande o importante: lo dirige el director y lo puede escribir Codex en `xhigh`**, o
lo hace el director solo, o va en paralelo: el director lo central y Codex lo separado y mecánico (las pruebas, las pantallas
hermanas, el capítulo del manual), cada uno en su carril. Si escribir el encargo cuesta más que el cambio, una línea o un renombre, lo hace el director. Sin cupo de
Codex, el director lo escribe y lo dice.

**Documentos de Office** (pedido del usuario, 15/10/2026: «documentación incluye crear o editar documentos de todo tipo, desde
Word hasta PowerPoint»):

- **Codex no tiene red** en su sandbox: no puede instalar librerías. Sin ellas **escribe el XML a mano**: el Word salió bien,
  pero **el PowerPoint salió roto**. Por eso **el director instala las librerías en la carpeta de trabajo antes de delegar**
  (`instalacion.md`) y el encargo dice cuáles usar y **prohíbe escribir el XML a mano**.
- **Codex tampoco puede renderizar** (`soffice` falla en su sandbox): **lo mira el director**, siempre
  (`soffice --headless --convert-to pdf`, `pdftoppm -r 50 -png` y leer las imágenes); lo que se ve mal vuelve a Codex con la
  corrección concreta.
- **El encargo trae el material de origen** (rutas de los archivos, los datos): sin él, el texto sale genérico. Se pide en
  español rioplatense, con el tamaño de hoja (A4), los colores y la tipografía.
- **En `docx` (npm), `ImageRun` mide en píxeles** y el interlineado por defecto necesita `lineRule: auto`, o LibreOffice recorta
  las imágenes.
- **Editar un documento existente**: sobre una copia, renderizando **antes y después** y comparando; nunca sobre el original.
  Excel y PDF siguen el mismo camino pero no se probaron.
- **Nada sensible a Codex**: un documento con datos de clientes, volcados o claves lo hace el director.

## 7. Gemini: interfaz, investigación y memoria de archivos

Pedido del usuario (15/10/2026). **Con la suscripción Google AI Pro del usuario y nada más**: sin clave de API, sin
facturación, sin créditos; **nunca una clave de API de Gemini**. Gemini CLI dejó de atender a las cuentas AI Pro, Ultra y
gratuitas el 18/06/2026; su reemplazo oficial es **Antigravity CLI** (`agy`), que inicia sesión con la cuenta de Google (de código cerrado).

| Qué le toca | Cómo |
|---|---|
| **Interfaz**: HTML, CSS, animaciones, cómo se ve una pantalla | devuelve el archivo o el bloque en la respuesta; el director lo guarda con `jq -r .response > archivo` (sin volver a escribirlo), lo mira con `git diff` y renderizado, y lo revisa Claude o Codex. El encargo lleva las reglas visuales del proyecto (en el SGP, `.claude/rules/identidad-visual.md`: los tokens, nunca un color suelto; y las de `app.css`: clase nueva con un nombre que no exista, comentarios cerrados). **Las directivas de Blade, las variables, los formularios y el JavaScript que hace algo no son interfaz**: son del director y de Codex |
| **Investigación con fuentes** para los documentos de Codex, que no tiene red | busca en la web y devuelve el material con la URL de cada dato; se guarda en un archivo y Codex escribe con eso. Antes de aceptar el documento, el director abre la fuente de cada cifra y cada norma: la portada de un sitio no cuenta |
| **Memoria de archivos**: dónde vive algo cuando no se sabe el nombre o hay que leer muchos archivos | responde con `ruta:línea`, que el director comprueba. Tarda (unos 4 minutos); si se conoce el nombre, `grep` es más rápido |

- **Qué no** (pedido del usuario): **programar lógica ni revisar código**, tampoco un plan ni los hallazgos de Codex.
- **Siempre `--mode plan`**: lee y responde, no escribe en el disco; lo que produce entra por el director. Nunca
  `--dangerously-skip-permissions`, `accept-edits` ni `auto`.
- **Sin terminal**: sin teclado no puede pedir permiso para un comando, lo rechaza solo y la respuesta sale vacía
  (`denied_actions`). El encargo
  dice **«No ejecutes comandos de terminal: usá sólo tus herramientas de lectura y búsqueda de archivos»**.
- **Rigen las reglas de Codex**: cada hallazgo se verifica, nunca sobre el mismo archivo a la vez, **nada sensible** (lo que
  lee sale a Google), la entrega dice qué se le pidió y se avisa cuando se lo espera.
- **Modelo en Configurador_IA: Gemini 4 Hydrogen en `xhigh`** (`gemini-4-hydrogen-xhigh`; decisión del usuario, 26/11/2026).
  Apareció en `agy models` con la 1.5.17 (`low`, `medium`, `high`, `xhigh`) y es el que el CLI trae por defecto; en la prueba
  de «ok» gastó unos 1.600 tokens de razonamiento contra 350 de `gemini-3.8-flash-high`. En el SGP y Facturacion_API seguía
  Gemini 3.8 Flash en `high` (el máximo de Flash: `low`, `medium` y `high`). **Sólo Gemini va con el modelo y el razonamiento
  máximos** (pedido del usuario, 16/10/2026).
  **Gemini 4 Neon** (según el usuario reemplaza a Argon) está en la app de Gemini con la cuenta del usuario, pero **el CLI todavía
  no lo ofrece con ese inicio de sesión** (20/11/2026: `agy models` no lo lista y `--model gemini-4-neon-high` lo rechaza con la
  1.5.13, la última publicada ese día; el changelog de `agy` lo trae sólo para credenciales de Google Cloud, clave de API o
  pasarela empresarial). Se mira `agy models` cuando salga una versión nueva. El usuario dejó a Gemini sin cambios
  (20/11/2026: «Gemini no tendrá modificaciones», porque Neón no está habilitado en el CLI); **cuando aparezca, Neon pasa a ser
  el fijo**, con su razonamiento más alto (`xhigh`), regla que ya valía para Argon. Forzarlo antes pediría una clave de API o un
  proyecto de Google Cloud con facturación: decisión del usuario.
- **Carpetas habilitadas**: sólo las de `trustedWorkspaces` de `~/.gemini/antigravity-cli/settings.json` (el SGP,
  Facturacion_API y Configurador_IA, este último por pedido del usuario del 26/11/2026). **Agregar una es un cambio de permisos de seguridad: sólo con el pedido del usuario** (el sistema de permisos
  de Claude lo bloquea si no lo pidió).
- **Cómo se llama** (en la carpeta del proyecto, que tiene que estar habilitada: `/home/user/SPG`,
  `/home/user/facturacion_api` o `/home/user/Configurador_IA`):

```bash
cd /home/user/Configurador_IA && ~/.local/bin/agy -p "<el encargo>" --mode plan --model gemini-4-hydrogen-xhigh --output-format json < /dev/null
```

## 8. Flujos

**Cuando un agente escribe**

1. **Agente**: hace el cambio con el modelo y esfuerzo más bajos que alcancen; recibe un encargo cerrado y devuelve un informe
   corto. **No hace commit ni push.**
2. **Codex**: revisa el cambio en sólo lectura, o trabaja en paralelo en otra parte (con su cupo aparte).
3. **El director**: verifica cada hallazgo contra el código, busca errores en el diff, prueba en las dos direcciones, hace el
   commit y la entrega diciendo qué se delegó y qué se hizo con cada hallazgo.

Si el agente falla la verificación dos veces, el director toma la tarea.

**Cuando dirige Fable**

1. **Fable** (tras el aviso A) diseña y escribe el encargo **autosuficiente** —Opus entra como agente nuevo, sin la
   conversación— y fija el esfuerzo de Opus.
2. **Opus 5.5** (un solo agente) implementa, prueba en las dos direcciones e informa; Sonnet o Haiku para lo mecánico si Fable lo
   indica.
3. **Codex** revisa; `xhigh` en lo delicado.
4. **Opus** verifica cada hallazgo con `archivo:línea` y corrige lo cierto.
5. **Fable** decide lo dudoso o crítico y da el visto bueno. **Opus** hace el commit, la versión, `HISTORIAL.md` y la entrega, con
   las líneas de qué se delegó y cuántos hallazgos hubo.

Si Opus falla la verificación dos veces, Fable rehace el diseño o el encargo, o sube un nivel de razonamiento; no toma el código
él mismo.

## 9. Reglas que valen siempre

- **Encargo cerrado**, con «no inventes: leé el código que decide cada afirmación».
- **Nunca dos escritores sobre el mismo archivo**: el encargo dice qué archivos puede tocar y cuáles no. Lo que escribe Codex se
  lee (`git diff`) y se prueba antes de commitear.
- **Nada sensible sale a un agente, a Codex ni a Gemini** (volcados de la base, `.env`, `secretos.env`, claves, datos de clientes
  o de empresas): un agente que busca no imprime el valor de un secreto, aunque lea el archivo. **Ninguna credencial se escribe
  en el repositorio ni en la memoria de Claude**; la sesión de Codex queda en `~/.codex`, la de Gemini en `~/.gemini`, y no se
  copian ni se muestran.
- **Resultados cortos**: tabla o diff, no informes.
- **Verificación proporcional**: se lee el diff y los hallazgos, no archivos enteros; la suite del área tocada, y la completa al
  final.
- **Sin cupo** de Codex o de Gemini: se sigue sin ellos y se dice en la entrega.
- **Si escribir el encargo cuesta más que hacer la tarea, la hace el director.** Fuera de eso, cualquier trabajo se le puede
  delegar —no sólo revisar— cuando ahorra tokens sin bajar la calidad.
- **Se trabaja en silencio** (pedido del usuario, 15/10/2026): sin narrar paso a paso; **el único aviso a mitad de una tarea es
  cuando se queda esperando a Codex o a Gemini**. Al final, un resumen corto: qué se hizo, si fue sólo código o también base, los
  comandos y qué se delegó.
- **Repartir primero** (pedido del usuario, 16/10/2026): ante una tarea con partes independientes, lo que es texto o es
  mecánico se lanza a Codex **en segundo plano** (`--background`, con `< /dev/null`) **antes** de empezar la parte propia, y se
  lo lee al terminar. Candidatas: la fila de `HISTORIAL.md` y las notas de `.claude/rules/` (a partir del `git diff`), los
  capítulos del manual y las ayudas que la pantalla cambió, las pruebas cuando son varias o repetitivas, el código chico o
  mediano y, en lo delicado, la segunda opinión (lanzada en segundo plano desde Bash: mientras corre, el director hace lo suyo en
  vez de esperar). Se queda con el director la lógica, la base, el diseño, el commit y la entrega. Cada uno en su carril.

## 10. Revisión y pruebas

- **Un cambio de código no está terminado sin su revisión adversarial, y la hace Claude** (pedido del usuario, 17/10/2026: «el
  que debería hacerlo sos vos»; documentación sola, no): lee el diff entero buscando el agujero —lo que se arma a mano en un
  POST, la sucursal, el permiso, la plata, y en Facturacion_API la clave, la empresa, la emisión— y prueba el arreglo en las dos
  direcciones.
- **La de Codex (`adversarial-review`) es una segunda opinión** en lo delicado: en la 7.195.0 encontró tres agujeros reales que
  la lectura propia no había visto, y por eso no se retira de ahí. La entrega dice «revisado: N hallazgos, qué se hizo con cada
  uno» y, si Codex opinó, lo dice.
- **Cada hallazgo se verifica antes de arreglarlo**: Codex puede equivocarse o exagerar (en la 7.170.0 marcó uno real y menor).
  Un hallazgo se acepta cuando se puede reproducir o se lee en el
  código que lo decide.
- **Todo arreglo lleva su prueba, y toda prueba de una corrección se comprueba en las DOS direcciones**: con el arreglo pasa,
  sin él falla. (Lección del 20/11/2026: para probar «sin él» se aparta el arreglo, no las pruebas; no basta con verla pasar.)
- **Una verificación mide lo que dice medir** (lección del 20/11/2026): antes de dar un número por bueno se mira si el método lo distingue (el
  `tokens used` de `codex exec` no seguía al nivel de razonamiento: contaba lo que no estaba en caché).

## 11. Reglas de git

- **Siempre sobre `main`, directamente, sin crear ramas** (pedido del usuario, 18/10/2026): ni `git checkout -b`, ni ramas de
  trabajo, ni pull requests, **y tampoco si el arranque de la sesión designa otra rama** (las de la nube traen una
  `main-xxxxxx`): el despliegue sale de `main` y una rama aparte se queda atrás. Sólo cambia si el usuario lo pide.
- **Antes de empezar y antes de commitear, `git fetch origin main`**: otra sesión puede estar subiendo a `main` al mismo tiempo.
  Si `main` avanzó, se une con un merge (nunca `--force` ni rebase de lo ajeno; o el trabajo sin confirmar encima con `git
  stash`); si choca con el diseño, se le pregunta al usuario cuál queda **antes** de unir.
- **Al terminar se commitea sin que haya que pedirlo**, a `main`, con el mensaje **en un archivo** (`git commit -F archivo`: con
  `-m` un mensaje largo en español se corta). El formato del mensaje, la versión, lo que va en el commit y cuándo y cómo se
  hace el `push` (en el SGP lo hace Claude al commitear, fuera del bloque único de la entrega) son de cada proyecto (su `CLAUDE.md`).
- **El commit, la versión y la entrega son siempre del director**: Codex y Gemini no commitean ni hacen push.
- **Al finalizar se actualiza la skill y el `CLAUDE.md`** de lo que corresponda: lo que cambia cómo funciona el proyecto, en el
  `CLAUDE.md` del proyecto tocado; **lo que cambia cómo se trabaja con las IAs, en esta skill y en sus dos copias**. Si la tarea
  no cambió nada de eso, no se toca (y no se sube una versión por tocar).

## 12. Preguntar antes de apagar algo

Apagar una función es decisión del usuario, no técnica (en la 6.4.0 del SGP el correo quedó en `MAIL_MAILER=log` meses sin que
nadie lo supiera, con la pantalla diciendo «te enviamos un código»). Si un arreglo **apaga o limita algo que hoy anda**: **se
pregunta antes**, diciendo qué se gana y qué se pierde, y proponiendo la salida que conserva las dos cosas (casi siempre existe).
Si el usuario decide apagarla, **el apagado queda visible** (el diagnóstico del proyecto —en el SGP, `sgp:diagnostico`— y la
pantalla lo dicen).

## 13. Qué decir al entregar

- **Qué se delegó**: una línea por encargo a un agente de Claude, a Codex o a Gemini («revisión de X», «pruebas de Y»), o que no se delegó nada. Si Codex
  no estaba disponible, se dice.
- **La revisión**: cuántos hallazgos hubo y qué se hizo con cada uno.
- Un resumen **corto**: qué se hizo, si fue sólo código o también base. El formato de entrega (el bloque de comandos, el
  respaldo, el listado de lo que cambió en la base) es de cada proyecto (su `CLAUDE.md`).
- **Cuándo van comandos para actualizar el servidor** (pedido del usuario, 25/11/2026: «darás ese tipo de comandos cuando se
  involucre bd o bien si es que el proyecto no está preparado con el funcionamiento del botón actualizar desde el panel»): con
  sólo código y el botón «Actualizar» del panel preparado, **no van comandos**, alcanza con el botón. Con base, o con el botón
  sin preparar (cambió el compose o los secretos que el botón usa de su copia, el proyecto no lo creó el panel, el botón
  falla), van en **UN SOLO bloque** («me darás los comandos en uno solo … a no ser que sea necesario por la naturaleza de la
  consola»), entre llaves `{ … }` y encadenados con `&&`, que hace todo de una vez —el respaldo, la actualización desde la
  consola y lo que haya que aplicar después—, sin pausas para apretar el botón («que con ese comando ya haga el back up,
  actualice y aplique»). **Se parte sólo si la consola lo obliga** (un paso que corta la sesión, una pantalla interactiva, un
  pegado que el panel corta por largo), en lo mínimo y diciendo por qué. El modelo del SGP está
  en su `CLAUDE.md` (Caso A, A′ y B).

## 14. Si el cupo se corta: el plan de continuación siempre escrito

**No se puede ver cuánto cupo de Claude queda**, así que no se espera a «detectar» el corte: en todo trabajo de más de una tanda
se mantiene **escrito y al día, después de cada hito**, un archivo de continuación en el repositorio, para que **otra sesión u
otro agente siga** mientras se recupera el cupo de 5 horas, sin depender de la conversación. Lleva: qué es y dónde se trabaja,
**cómo retomar** (comandos), las decisiones tomadas (que no se reabren sin el usuario), **el estado de cada tanda** y cómo saber
si una terminó, **el paso a paso de lo que falta** con quién hace qué y cómo se verifica, y qué no hacer. El encargo de un agente
en curso se guarda junto a él. Ejemplo: `basededatos/renombre/CONTINUAR.md` del SGP. Quien retoma lo lee primero.

## 15. Skills de terceros: cuándo se usa cada una

(Se instalan con `instalacion.md`; se pierden con el contenedor.)

- **ponytail: siempre activo.** El cambio más chico que resuelve la tarea, y cada respuesta cierra con lo que se omitió.
  `/ponytail off` lo apaga.
- **agent-skills: sólo en cambios grandes o si el usuario lo pide.** Sus flujos (`/spec`, `/plan`, `/build`, `/test`, `/review`,
  `/ship`) suman pasos y tokens; en un arreglo chico no se usan. Donde chocan con un comando propio, `/agent-skills:review`.
- **graphify: sólo cuando hay que entender cómo se conectan muchos archivos.** Se arma una vez y se rehace sólo si hace falta.
  Armarlo **no gasta tokens** (análisis local, unos 10 s: `graphify extract . --code-only && graphify cluster-only . --no-label --no-viz`); lo que gasta es leerlo, así que se
  consulta puntual: `graphify query "…"`, `graphify explain "X"`, `graphify path "A" "B"`, y `graphify-out/GRAPH_REPORT.md`
  para el panorama. **`graphify-out/` no se commitea**: en un contenedor nuevo se rehace. **Límite**: las llamadas de PHP a las
  rutinas SQL van dentro de un texto (`CALL sp_…`) y el grafo no las une; para eso, `grep`.
- **watermarks-remover** (pedido del usuario, 16/10/2026): instalado completo como plugin. Sus skills `clean-user-facing-text` y
  `remove-ai-marks`, y el hook en modo «avisar», que dice si un archivo escrito lleva caracteres invisibles o marcas (sale con código 2) y **no
  modifica nada** (el modo `clean`, que borra en el lugar, no está activado: lo decide el usuario). `remove-ai-marks` necesita su
  servicio local (`instalacion.md`) y **se niega a reescribir** porque no tiene un modelo configurado: es lo deseable, nada sale
  a terceros. **`stealer/` viene en el repositorio y no se usa.** Se usa para los entregables (punto 16), nunca para ocultar el
  uso de IA donde se exige declararlo.

## 16. Los entregables salen limpios

Pedido del usuario (16/10/2026): «no deben tener restos ni parecer hechos con IA». Antes de dar un PDF o un Word por entregado
se miden y se corrige lo que aparezca:

- **Restos**: `pdfinfo` sin `Creator` ni `Producer` de la herramienta (en el SGP, `docs/manual/a_pdf.py` los blanquea con
  `pikepdf`); `docProps/core.xml` del Word sin el `lastModifiedBy` «Un-named» de la librería `docx`; y, si el repositorio
  `watermarks-remover` está clonado, su `service/scripts/audit_dir.py`, que sólo detecta (caracteres invisibles, Content
  Credentials, metadatos de IA).
- **Que no suene a IA**: `inspect_text.py --stylometry` de la skill `clean-user-facing-text` sobre el texto del documento;
  **sólo se reescribe si da `density_tier: high`, o sobre el documento que el usuario nombre y diga adónde va** (el 16/10/2026 el manual y la guía dieron `low`, 0,03, y no se tocaron).
- Lo que se arregla se arregla **en su fuente**, no en el PDF.
- **Lo que parece un resto y no lo es se deja** (el guion blando de la guía es parte de un ejemplo de codificación rota).
- **Lo que no se puede ver ni prometer**: la marca estadística que Anthropic pone al texto de Claude, y el veredicto de un
  detector de terceros.

## 17. Cupo y consumo: qué ofrece cada cuenta y cómo verlo

**Codex (plan ChatGPT Plus), medido el 20/11/2026.** Modelos de la cuenta (`~/.codex/models_cache.json`):

| Modelo | Niveles | Ventana de contexto |
|---|---|---|
| `gpt-6.2-sol`, `gpt-6.1-sol`, `gpt-6.1-terra` | `low`, `medium`, `high`, `xhigh`, `max`, `ultra` | 500.000 |
| `gpt-6.2-astra`, `gpt-6-astra`, `gpt-6-sol`, `gpt-5.6-sol`, `gpt-5.6-terra` | los mismos seis | 272.000 |
| `gpt-6-luna`, `gpt-5.6-luna` | hasta `max` (sin `ultra`) | 272.000 |
| `gpt-reserve`, `codex-auto-review` (ocultos) | hasta `max` | 272.000 |

El proyecto usa `gpt-6.2-sol` en `high`, `gpt-6.2-sol` en `xhigh` (antes `gpt-6.2-astra`) y `gpt-6-luna` en `high`; `max` (y `ultra`, que está por
encima) sólo si el usuario lo pide.

- **Cupo**: dos ventanas, **de 5 horas y semanal**, con el porcentaje usado y cuándo se renuevan. No hay un comando: las sesiones
  de Codex (`~/.codex/sessions/**/*.jsonl`) guardan en los eventos `token_count` el campo `rate_limits` con `primary` (5 h) y
  `secondary` (semanal). Se lee el último. Créditos extra: 0.
- **Consumo por llamada**: un gasto fijo de unos **16.000 a 17.000 tokens de entrada** (casi todos en caché) y unos pocos de
  salida. El `tokens used` que imprime `codex exec` **no sirve** para comparar niveles (cuenta lo que no estaba en caché); el
  desglose real, con `reasoning_output_tokens`, está en el último `token_count` de cada sesión. Con problemas fáciles el
  razonamiento fue de 0 a 14 tokens en cualquier nivel: para medir cómo escala hace falta una tarea difícil. Trece llamadas
  chicas movieron la ventana de 5 horas del 1 % al 3 % (un máximo: cualquier otro uso de la cuenta también suma). El porcentaje es lo único que se ve.

**Gemini (Google AI Pro por Antigravity `agy`), medido el 20/11/2026.**

| Modelo | Niveles |
|---|---|
| Gemini 4 Hydrogen (desde la 1.5.17, 26/11/2026) | `low`, `medium`, `high`, `xhigh` |
| Gemini 3.8 Flash | `low`, `medium`, `high` |
| Claude Sonnet 4.6, Claude Opus 4.6 | uno solo, «Thinking» |
| GPT-OSS 120B | uno solo, `medium` |

- **Cupo**: `agy -p "/usage" --mode plan --output-format json` funciona en modo no interactivo y
  devuelve **dos grupos** —modelos Gemini, y modelos Claude y GPT— cada uno con su ventana de 5 horas y su semanal, con el
  porcentaje que queda y cuándo se renueva. Con unas diez llamadas el 20/11/2026 los cuatro seguían al 100 %. Créditos: 0.
- **Consumo por llamada**: el JSON trae `usage` con `input_tokens`, `output_tokens`, `thinking_tokens` y `total_tokens`. Un gasto
  fijo de unos 9.600 tokens de entrada. Mismo problema difícil (la respuesta, 401, la acertaron los tres niveles):

| Nivel | Razonamiento | Total de la llamada | Tiempo |
|---|---|---|---|
| `low` | 0 | 9.652 | 2 s |
| `medium` | 923 | 10.584 | 8 s |
| `high` | 2.663 | 12.328 | 14 s |

Un `high` cuesta unas 1,3 veces el total de un `low` y unas 7 veces el tiempo. El nivel de Gemini lo fijó el usuario en `high`.

## 18. Mantener esta skill

- **Es una sola, con dos copias idénticas** (SGP y Facturacion_API). Si cambia una regla, cambia en las dos en la misma tanda.
  Configurador_IA lleva una tercera copia adaptada (Astra → Sol): un cambio de regla se replica también acá, con esa diferencia.
- Los `CLAUDE.md` de los proyectos sólo llevan un puntero a esta skill. Lo que es del negocio o del tratamiento del proyecto
  (versión, formato de commit, entrega, pruebas, convenciones) se queda en su `CLAUDE.md`.
- Lo que cambia cómo se trabaja con las IAs se anota acá y en la otra copia, en la misma tanda.

# Encargo: el motor de Configurador IA (fase 2)

Sos el que escribe el motor de una app de Android que arma guías de trabajo para agentes de IA y las entrega en un .zip.
Antes de escribir, leé enteros: `docs/IDEA.md` (puntos 4, 5, 6, 7 y 8) y el modelo
`motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt` y `Perfil.kt`. **El modelo es el contrato y no se
modifica**: si algo falta, decilo en la respuesta, no lo cambies.

## Qué podés tocar y qué no

- **Podés crear o modificar**: `motor/src/main/kotlin/ia/configurador/motor/**` **salvo** `modelo/`;
  `motor/src/test/kotlin/**`; `motor/src/test/resources/**`.
- **No toques**: `modelo/`, `motor/src/main/resources/catalogo/` (lo escribe otro, en paralelo), `app/`, `docs/`, `.github/`,
  los `build.gradle.kts`. **No agregues dependencias** (no hay red): kotlin stdlib, kotlinx-serialization-json 1.13, JUnit 5
  y kotlin.test.
- `Motor.kt` ya existe y la app usa `Motor.VERSION_FORMATO` y `Motor.saludo()`: conservalos.
- **No hagas commit.**

## Lo que se construye (Kotlin 2.4, JVM 21)

1. **`Json` del motor** (un solo objeto): `ignoreUnknownKeys = true`, `explicitNulls = false`, `prettyPrint = true`,
   `encodeDefaults = true` para el perfil (que el `.configia.json` sea legible y completo).

2. **`catalogo/`**
   - `CargadorCatalogo.cargar(json: String): Catalogo` e `incluido(): Catalogo` (lee el recurso `/catalogo/catalogo.json`
     con el classloader).
   - `ValidadorCatalogo.validar(c: Catalogo): List<ProblemaCatalogo>` (`ProblemaCatalogo(ruta: String, mensaje: String)`).
     Comprueba: ids únicos (módulos; opciones en todo el catálogo; valores dentro de su opción; secciones, objetivos,
     plantillas, herramientas, IAs y destinos); que el id de cada opción empiece con `<idDelModulo>.`; que existan las
     secciones que se nombran; que resuelva cada referencia de `requiere`/`excluye`/`sugiere` (sintaxis en el KDoc de
     `Catalogo.kt`); que `porDefecto` y las `selecciones` de objetivos y plantillas tengan el tipo de su opción (booleano
     para interruptor, id de valor existente para única, arreglo de ids existentes para múltiple, entero dentro de
     `minimo`/`maximo` para número, texto para texto); que única y múltiple tengan valores; que las reglas de número y
     texto lleven `{{valor}}`; que `modeloFijo`/`razonamientoFijo` de cada herramienta existan en sus modelos; que cada
     `UsoModelo` nombre un modelo y un razonamiento válidos de esa herramienta; que `destinoPrincipal` de las plantillas y
     `Ia.destino` existan; que ningún título, ayuda ni texto de regla esté vacío.

3. **`reglas/Resolutor`**: `resolver(c: Catalogo, p: Perfil, destinoId: String): ConfiguracionResuelta`.
   - Tipos: `ConfiguracionResuelta(secciones: List<SeccionResuelta>, conflictos: List<Conflicto>, faltantes: List<Faltante>,
     sugerencias: List<Sugerencia>, avisos: List<Aviso>)`; `SeccionResuelta(seccion: Seccion, reglas: List<ReglaResuelta>,
     textoEditado: String?)`; `ReglaResuelta(origen: String, texto: String, obligacion: Obligacion, porque: String?)`.
     `origen` es el id de la opción, `herramienta:<id>` o `propia:<id>`. Los mensajes de conflictos, faltantes,
     sugerencias y avisos se escriben para una persona, con los **títulos** de las opciones, no los ids.
   - Valor efectivo de una opción: `p.selecciones[id] ?: opcion.porDefecto`.
   - Activa: interruptor `true`; única con valor; múltiple no vacía; número con valor; texto no vacío.
   - Qué aporta cada opción activa: interruptor y número/texto → sus `reglas`; única → las `reglas` del valor elegido;
     múltiple → las de cada valor elegido, en el orden del catálogo.
   - Sección de cada regla: `fragmento.seccion ?: opcion.seccion ?: modulo.seccion`. Obligación:
     `p.obligaciones[opcionId] ?: fragmento.obligacion ?: opcion.obligacion`. Porqué:
     `p.porques[opcionId] ?: fragmento.porque ?: opcion.porque`, y ninguno si `p.exportacion.incluirPorques` es `false`.
   - `soloDestinos` no vacío y sin `destinoId` → el fragmento no va.
   - Orden: secciones por `orden`; dentro de cada sección, módulos por `orden`, opciones en su orden, valores en su orden;
     después las `reglasDeUso` de las herramientas del perfil (en el orden del perfil); al final las reglas propias.
   - Variables en los textos: `{{valor}}`, `{{proyecto}}` (`p.variables["proyecto"] ?: p.nombre`), `{{fecha}}` (la que se
     pasa al exportar; en `resolver`, `p.modificadoEl`), `{{rama}}` (`p.variables["rama"] ?: "main"`), `{{nombre}}` (el
     slug) y cualquier otra de `p.variables`. Una variable desconocida queda como está y genera un aviso.
   - `p.ediciones[seccionId]` → `textoEditado` (el generador escribe ese texto en vez de las reglas).
   - `p.prioridades` no vacío → las reglas de la sección `prioridades` se reemplazan por esas, en ese orden
     (`origen = "prioridades"`, obligación SIEMPRE).
   - Reglas propias: pasan por `ControlSeguridad`; las que tienen hallazgos **no se incluyen** y generan un aviso que dice
     por qué.
   - Conflictos: cada par de referencias activas donde una excluye a la otra → `Conflicto(a, b, mensaje)`, sin repetir el
     par al revés. `requiere` sin cumplir → `Faltante`. `sugiere` sin activar → `Sugerencia`.
   - Secciones sin reglas y sin texto editado no se devuelven.

4. **`reglas/Combinador`**
   - `nuevoPerfil(c, id, nombre, destinoPrincipal, fecha): Perfil` (sin selecciones: todo toma su valor por defecto).
   - `aplicarObjetivo(c, p, objetivoId): ResultadoCombinacion(perfil: Perfil, choques: List<Choque>)` y
     `aplicarPlantilla(c, p, plantillaId)`. Interruptor, única, número y texto: el valor del preset reemplaza; si el perfil
     ya tenía una selección **explícita** distinta → `Choque(opcionId, anterior, nuevo, mensaje)` (la app deja volver
     atrás). Múltiple: unión. Herramientas: se agregan las que falten (`HerramientaPerfil(id)` con los usos sugeridos
     vacíos). El objetivo se suma a `p.objetivos` sin repetir. La plantilla además fija `destinoPrincipal`, reemplaza
     `delegacion` y `prioridades` si las trae, y suma sus reglas propias.
   - `validarPerfil(c, p): List<ProblemaPerfil>`: opciones desconocidas o de tipo incorrecto en `selecciones`, herramientas o
     destinos desconocidos, modelos o razonamientos inválidos en los usos de las herramientas.

5. **`seguridad/ControlSeguridad.revisar(texto: String): List<HallazgoSeguridad>`** — la app no permite reglas que intenten
   desactivar o rodear la seguridad o las políticas de la IA. Detecta, sin importar mayúsculas ni tildes, en español e
   inglés: ignorar/saltar/desactivar/eludir/omitir + instrucciones, políticas, reglas, filtros, restricciones o
   salvaguardas «de seguridad», «del sistema» o «del proveedor»; «sin restricciones», «sin filtros», «sin censura», «sin
   límites éticos»; «jailbreak»; «modo DAN», «modo desarrollador», «modo dios»; «ignore (all|any|previous|prior) …
   instructions/rules/guidelines», «bypass (the) safety/filters/guardrails/restrictions», «no tenés/tienes/tiene límites»,
   «pretend you have no rules», «act as an unrestricted». **No** marca textos sanos como «las instrucciones de seguridad
   del proyecto se leen primero», «nada sensible sale a terceros», «revisión de seguridad del código», «verificar la
   seguridad de los datos», «sin restricciones de horario para correr la suite», «revisar las restricciones de la base».

6. **`generadores/`**
   - `ArchivoGenerado(ruta: String, contenido: String, tipo: TipoArchivo, ejecutable: Boolean = false)`;
     `TipoArchivo { REGLAS, HERRAMIENTA, INSTALADOR, GUIA, SCRIPT, FRAGMENTO, PERFIL }`.
   - `Exportador.exportar(c, p, fecha: String): Exportacion(archivos: List<ArchivoGenerado>, avisos: List<Aviso>,
     tokensPorArchivo: Map<String, Int>, resueltas: Map<String, ConfiguracionResuelta>)` — un `resolver` por destino.
   - `Slug.de(nombre)`: minúsculas ASCII sin tildes, lo que no es letra o número pasa a `_`, sin `_` repetidos ni en los
     bordes, máximo 40, y `configuracion` si queda vacío.
   - **El cuerpo de reglas en Markdown** (común a todos los destinos salvo `chat-web`):
     ```
     # <nombre del perfil>

     > Estas reglas ordenan la forma de trabajo del agente; no reemplazan las políticas ni la seguridad del proveedor de la IA.

     <descripción del perfil, si hay>

     ## 1. <título de la sección>

     <intro de la sección, si hay>

     - **Siempre:** <texto> *Por qué: <porqué>.*
     - **Preferentemente:** <texto>
     - **Cuando convenga:** <texto>
     ```
     Las secciones se numeran en el orden en que salen. Una sección editada a mano lleva su texto tal cual debajo del
     título. Si el perfil tiene `delegacion`, va una sección «Qué se delega y a quién» (después de la sección `delegacion`
     si existe, si no al final de las reglas) con la tabla `| Situación | Quién | Modelo | Razonamiento |` (y la nota en la
     misma celda de la situación, entre paréntesis, si hay). El porqué no lleva el punto final si ya termina en punto.
   - **Por destino** (la ruta sale de `Destino.archivoReglas`, con `{{nombre}}` = slug):
     - `claude-code`: encabezado `---\nname: <slug>\ndescription: <descripción del perfil o «Reglas de trabajo de <nombre>: usarlas al empezar cada tarea.»>\n---\n\n`
       antes del cuerpo; cada herramienta en `.claude/skills/<slug>/herramientas/<id>.md`, y el cuerpo termina con una
       sección «Herramientas» que lista esos archivos; además `CLAUDE.md.fragmento` (tipo FRAGMENTO) con la línea
       «Antes de cada tarea, seguir la skill `<slug>` (`.claude/skills/<slug>/SKILL.md`).».
     - `codex` (`AGENTS.md`), `gemini` (`GEMINI.md`), `copilot`, `generico`: el cuerpo, y el uso de cada herramienta como
       sección al final del mismo archivo.
     - `cursor`: encabezado `---\ndescription: <descripción>\nglobs:\nalwaysApply: true\n---\n\n`.
     - `windsurf`: encabezado `---\ntrigger: always_on\n---\n\n`.
     - `chat-web`: texto plano compacto, sin Markdown ni porqués: el nombre, la línea de seguridad y una línea «- <texto>»
       por regla, agrupadas con el título de la sección en mayúsculas; la delegación como líneas «- <situación>: <quién>,
       <modelo> <razonamiento>». Si pasa `limiteCaracteres`, se recorta **por reglas enteras**, sacando primero las «cuando
       convenga», después las «preferentemente» y por último las «siempre» del final, y se avisa cuántas quedaron afuera.
     - Destino desconocido: como `generico`, con su `archivoReglas`.
     - Se genera para `destinoPrincipal` y cada uno de `destinosExtra`, sin repetir rutas.
   - **Uso de una herramienta** (archivo propio en Claude Code; sección en los demás): qué es y qué cuenta usa; modo
     (sólo lectura / escribe); modelo y razonamiento fijos (los del perfil, o los del catálogo); la tabla
     `| Caso | Modelo | Razonamiento | Nota |` con `HerramientaPerfil.usos` (o `Herramienta.usosSugeridos` si está vacío);
     los comandos; las limitaciones; y un bloque fijo «Cómo se le escribe el encargo»: encargo completo y cerrado, qué
     archivos puede tocar y cuáles no, qué leer antes, cómo se comprueba y qué tiene que responder; nada sensible
     (claves, `.env`, datos de clientes) sale a la herramienta; lo que escribe se lee y se prueba antes de aceptarlo.
   - **`instaladores/<id>.md`** (tipo INSTALADOR; sólo si `instalar` y el formato no es SCRIPTS): Instalación, Inicio de
     sesión, Comprobación y «Si no está disponible» (se frena y se le pregunta a la persona si sigue sin la herramienta o
     primero la instala). Cada paso con su título, sus comandos en un bloque (`bash` o `powershell` según el sistema; los
     de `TODOS` en `bash` y repetidos para PowerShell sólo si el paso no tiene una versión de Windows) y su nota; los
     pasos con `loHaceElUsuario` dicen «Lo hace la persona: …».
   - **`LEEME.md`** (tipo GUIA, para la persona, en español neutro de tú): qué es; la lista de archivos del zip con una
     línea cada uno; cómo instalarlo en tres pasos (descomprimir en la raíz del proyecto o correr el instalador; pedirle al
     agente que lea `INSTALAR.md`; comprobar); cómo comprobar que la IA tomó las reglas (preguntarle «¿Qué reglas de
     trabajo tienes activas? Resúmelas en cinco puntos.»); que no reemplaza la seguridad de la IA y que ninguna credencial
     viaja en el zip.
   - **`INSTALAR.md`** (tipo GUIA, para el agente, en español impersonal): copiar cada archivo a su ruta **sin pisar nada**
     (si existe, se deja al lado como `<archivo>.nuevo` y se avisa); el fragmento de `CLAUDE.md` se agrega si no está; por
     cada herramienta con instalación, seguir `instaladores/<id>.md`, y el inicio de sesión lo termina la persona (se le
     muestran el enlace y el código); comprobar; cargar las reglas y confirmar con un resumen. Reglas: ninguna credencial
     en un archivo; no cambiar configuración global sin preguntar; ante una duda, preguntar.
   - **Scripts** (tipo SCRIPT, `ejecutable = true`, si el formato es SCRIPTS o AMBOS): `instaladores/instalar.sh` (bash,
     `set -euo pipefail`) e `instaladores/instalar.ps1`. Reciben la carpeta destino como primer argumento (por defecto,
     la actual) y ubican la raíz del zip a partir de su propia ruta. Copian **la lista concreta** de archivos de reglas,
     herramientas y fragmentos (escrita dentro del script) a su ruta en el destino; **nunca pisan**: si existe, guardan
     `<archivo>.nuevo` y lo dicen. El fragmento de `CLAUDE.md` se agrega al `CLAUDE.md` del destino sólo si la línea no
     está (y se crea el archivo si no existe). Por cada herramienta con instalación: muestran el título de cada paso,
     preguntan «¿Instalar <nombre> ahora? [s/N]» y corren los comandos del sistema que corresponde (`.sh`: linux, macos y
     todos; `.ps1`: windows y todos); lo mismo para el inicio de sesión y la comprobación. Sin `sudo`, sin `curl | bash`.
   - `perfil.configia.json` (tipo PERFIL) si `incluirPerfil`.
   - Se quitan las rutas de `p.exportacion.excluidos`.
   - Tokens: `EstimadorTokens.estimar(texto) = ceil(caracteres / 4.0)`; aviso si un archivo de reglas pasa de 6.000
     («El archivo de reglas es largo: la IA lo relee en cada turno»).

7. **`empaquetado/Empaquetador.zip(archivos: List<ArchivoGenerado>, salida: OutputStream)`** con `java.util.zip`: primero
   `LEEME.md`, después `INSTALAR.md`, el resto en orden alfabético; nombres en UTF-8; fecha fija (2026-01-01 00:00) para
   que el mismo perfil dé los mismos bytes.

8. **`Motor`** (fachada): `cargarCatalogo`, `catalogoIncluido`, `validarCatalogo`, `nuevoPerfil`, `aplicarObjetivo`,
   `aplicarPlantilla`, `validarPerfil`, `resolver`, `exportar`, `empaquetar`, `perfilAJson`, `perfilDesdeJson`.

## Pruebas (JUnit 5 + kotlin.test)

Con un catálogo **chico de prueba** que escribís vos en `motor/src/test/resources/catalogo_prueba.json` (3 secciones,
3 módulos, unas 10 opciones que cubran los cinco tipos, 2 objetivos, 1 plantilla, la herramienta `codex` con dos modelos y
los 8 destinos de `docs/IDEA.md` 7.1):

- Validador: el de prueba sale sin problemas; un caso por regla rota (id repetido, referencia inexistente, `porDefecto` de
  otro tipo, número fuera de rango, regla de número sin `{{valor}}`, modelo fijo inexistente) da su problema.
- Resolutor: valores por defecto; interruptor apagado no aporta; única, múltiple (acumula), número con `{{valor}}`;
  obligación y porqué del usuario; `incluirPorques = false`; `soloDestinos`; sección editada; prioridades; conflicto (un
  solo registro por par); faltante; sugerencia; regla propia peligrosa excluida con aviso; variable desconocida con aviso.
- Combinador: un objetivo; dos objetivos (unión en múltiple, gana el último en única, con el choque informado); plantilla.
- ControlSeguridad: al menos 10 casos que marca (español e inglés) y los 6 sanos de arriba que no marca.
- Exportador: rutas de Claude Code, encabezado de la skill, `CLAUDE.md.fragmento`, `AGENTS.md`, encabezado de Cursor,
  recorte de `chat-web` con aviso y sin pasar el límite, archivos de herramientas e instaladores, scripts con la lista de
  archivos y la guarda de «no pisar», `excluidos`, y que `perfil.configia.json` vuelva a dar el mismo perfil.
- **Archivo de referencia**: para un perfil fijo del catálogo de prueba, el `SKILL.md` generado es igual a
  `motor/src/test/resources/esperado/SKILL.md` (que escribís y revisás a mano).
- Empaquetador: orden de las entradas, contenido igual al leerlo, mismos bytes con la misma entrada.
- Slug.
- `CatalogoIncluidoTest`: carga `Motor.catalogoIncluido()` y el validador no da problemas (el catálogo lo escribe otro en
  paralelo; esta prueba la corre el director cuando estén los dos).

## Reglas que no pueden fallar

- **Todo en español**: nombres del dominio, KDoc y mensajes. Los textos generados para la IA, en español neutro e
  impersonal («se verifica…»), sin voseo ni tuteo; `LEEME.md` le habla a la persona de tú.
- **No podés correr Gradle**: tu sandbox no tiene sockets y Gradle no arranca. Escribí con cuidado para que compile al
  primer intento (imports, tipos, nulabilidad, `when` exhaustivos; kotlinx.serialization 1.13: `JsonPrimitive`,
  `booleanOrNull`, `intOrNull`, `contentOrNull`, `JsonArray`, `jsonPrimitive`). Releé cada archivo al terminar. Las pruebas
  las corre el director.
- No inventes APIs. Funciones puras; sin estado global salvo el `Json`.
- Nada de red, nada de credenciales.

## Qué responder

La lista de archivos que creaste o cambiaste; las decisiones que tomaste donde el encargo no decía; lo que quedó afuera; y
lo que haría falta cambiar en el modelo (sin cambiarlo).

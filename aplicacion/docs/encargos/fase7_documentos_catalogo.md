# Encargo: documentos y escritura, y el doble de objetivos (pedido del usuario)

Pedido del usuario (textual): «Duplica las opciones de objetivo. Amplía para programación y escritura de documentos,
adjunto ejemplo. La idea es que se tenga una amplia variedad en casos que el usuario busque skills personalizadas
enfocadas no sólo a programación, sino a realizar documentos, con formatos como el APA y ediciones a elección (por defecto
la última edición), enfoques de investigación o bien el tipo de documento que se busca hacer: tesis, investigación, test,
imágenes, tablas, entre otras cosas».

El ejemplo que adjuntó es la skill `humanizer` (MIT), en
`/tmp/claude-0/-home-user-Configurador-IA/df193cf5-3393-5fb6-a862-8893d97abfa1/scratchpad/humanizer/humanizer-main/SKILL.md`:
una guía de edición que detecta y corrige patrones típicos de la escritura de IA. **Es material de referencia, no se copia**:
inspira las opciones del módulo de redacción natural, en español y generalizadas.

Leé antes: el esquema `motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt` (**nuevos: `Catalogo.categorias`,
`Categoria`, `Modulo.categoria`, `Objetivo.categoria`**; recordá que las numéricas necesitan `minimo`/`maximo` y que las de
texto llevan `ejemplo` y `sugerencias`), el catálogo `motor/src/main/resources/catalogo/catalogo.json`, y los encargos
anteriores del catálogo (`docs/encargos/fase2_catalogo.md` y `fase3_catalogo_doble.md`: **sus reglas de redacción siguen
valiendo todas**).

## Qué podés tocar

**Sólo** `motor/src/main/resources/catalogo/catalogo.json`. Los ids que existen no se borran ni se renombran. **No hagas
commit.**

## 1. Categorías

`categorias`: `general` («General», ícono `tune`), `programacion` («Programación», `terminal`) y `documentos`
(«Documentos y escritura», `article`), con una descripción de una línea. Asigná `categoria` a **todos** los módulos y
objetivos existentes con criterio (por ejemplo: git, estilo de código, dependencias, errores, acciones irreversibles,
revisión y pruebas → `programacion`; entregables e investigación y fuentes → `documentos`; lo transversal → `general`).

## 2. Módulos nuevos de `documentos` (con su sección cada uno, 4 a 8 opciones)

Íconos permitidos (la app ya los tiene): `description`, `format_quote`, `science`, `format_list_numbered`, `table_chart`,
`quiz`, `draw`, `gavel`, `spellcheck`, `school`, `translate`, `article`, `image`.

- `tipo_documento` «Tipo de documento» (`description`): múltiple con tesis, tesina o trabajo final, artículo científico,
  informe de investigación, monografía, ensayo, anteproyecto o propuesta, revisión bibliográfica, informe técnico, manual o
  guía, test o examen, resumen ejecutivo, presentación; cada valor con una regla que diga qué exige ese tipo (por ejemplo,
  la tesis: estructura completa, marco teórico y metodología justificados, coherencia entre objetivos y conclusiones).
- `citas` «Citas y referencias» (`format_quote`): `citas.norma` (única: APA, MLA, Chicago autor-fecha, Chicago notas,
  IEEE, Vancouver, Harvard, ISO 690), `citas.edicion` (única: `ultima` «La edición más reciente» **por defecto**, con una
  regla que nombre la vigente de cada norma — APA 7.ª (2019), MLA 9.ª (2021), Chicago 18.ª (2024), ISO 690:2021, y para
  IEEE, Vancouver y Harvard «la guía vigente» —; `anterior` «La edición anterior»; `especifica` «Una edición en particular»,
  que requiere `citas.edicion_especifica`), `citas.edicion_especifica` (texto, avanzada, con ejemplo y sugerencias),
  cita en el texto y lista de referencias coherentes, DOI o enlace cuando exista, sangría francesa y orden según la norma.
  Las normas tienen su porqué sólo si enseña algo; no inventes reglas de una norma que no puedas afirmar con seguridad: si
  hace falta, la regla dice «según el manual de la norma elegida».
- `enfoque_investigacion` «Enfoque de la investigación» (`science`): única (cuantitativo, cualitativo, mixto, experimental,
  cuasi experimental, estudio de caso, revisión sistemática, descriptivo, exploratorio, correlacional) y opciones de
  rigor: pregunta e hipótesis explícitas, variables definidas, muestra y criterios, limitaciones declaradas.
- `estructura_documento` «Estructura» (`format_list_numbered`): múltiple con las partes (portada, resumen, abstract en
  inglés, palabras clave, índice, introducción, marco teórico, metodología, resultados, discusión, conclusiones,
  recomendaciones, referencias, anexos), numeración de títulos, extensión objetivo (numérica en palabras, con rango y
  `paso`).
- `tablas_figuras` «Tablas, figuras e imágenes» (`table_chart`): numeradas y con título según la norma, fuente debajo,
  texto alternativo para cada imagen, gráficos con ejes y unidades, nada de datos inventados en una tabla, imágenes con
  licencia o permiso, ecuaciones numeradas.
- `tests_examenes` «Tests y exámenes» (`quiz`): tipos de pregunta (múltiple: opción múltiple, verdadero/falso, respuesta
  corta, desarrollo, relacionar), nivel de dificultad (única), clave de respuestas con explicación, rúbrica de corrección,
  cantidad de preguntas (numérica), alineación con objetivos de aprendizaje.
- `redaccion_natural` «Redacción natural» (`draw`): inspirado en el ejemplo, en positivo y en español: oraciones de largo
  variado, nada de relleno ni anuncios («Es importante destacar…»), sin la regla de tres por costumbre, sin exceso de
  rayas, negritas ni listas con encabezado en línea, sin tono servil ni conclusiones genéricas, atribuciones concretas en
  vez de «los expertos dicen», sin vocabulario inflado; calibrar la voz con una muestra de la persona si la da (texto,
  avanzada); una pasada final que relea buscando esos patrones.
- `integridad_academica` «Integridad académica» (`gavel`): **no inventar fuentes, citas, datos ni DOI** (activa por
  defecto), citar todo lo tomado y parafrasear con cita, distinguir aporte propio de ajeno, **declarar el uso de IA cuando
  la institución, la cátedra o la revista lo exijan** (activa por defecto), respetar las pautas de la institución (texto,
  avanzada, con sugerencias). `redaccion_natural` **sugiere** `integridad_academica.declarar_uso_ia`: escribir natural no
  sirve para ocultar el uso de IA donde se exige declararlo.
- `revision_texto` «Revisión del texto» (`spellcheck`): ortografía y gramática según la variante elegida, coherencia de
  términos, cifras y fechas comprobadas con su fuente, consistencia de formato, lectura final completa.
- `formato_documento` «Formato del archivo» (`article`): única de salida (Word .docx, PDF, LaTeX, Google Docs, Markdown),
  página y tipografía según la norma elegida, interlineado y márgenes según la norma, idioma y variante del documento.

## 3. Objetivos: de 6 a por lo menos 18

Sumá al menos 12, con su `categoria`, `icono` (de los permitidos arriba o de los que ya usa el catálogo) y `selecciones`
sobre opciones que existan: en `programacion`, por ejemplo «Depurar un error», «Refactor seguro», «Prototipo rápido»,
«Revisión de código», «Proyecto nuevo ordenado»; en `documentos`, «Tesis en APA», «Artículo científico», «Informe
técnico», «Test o examen», «Investigación con fuentes», «Escritura natural y clara», «Documentación de un sistema». Los
objetivos de documentos activan `integridad_academica.sin_inventar_fuentes` y, si corresponde, `citas.edicion=ultima`.

## 4. Plantillas

Sumá `tesis_apa` (APA en la edición más reciente, tesis, enfoque a elegir —dejá el que sea más general—, estructura
completa, tablas y figuras, integridad, revisión; destino `chat-web` o `generico` según convenga), `articulo_cientifico`,
`informe_tecnico` y `examen`. **Sin conflictos** y con el archivo principal **por debajo de 6.000 tokens** (hay una
prueba).

## Criterios

- **Avanzada sólo si es técnica** (umbrales, rutas, comandos, ediciones específicas, valores técnicos). Las de elección
  son básicas salvo valores técnicos.
- Por defecto: apagadas o sin valor, salvo `integridad_academica.sin_inventar_fuentes`,
  `integridad_academica.declarar_uso_ia` y `citas.edicion=ultima`. Un perfil nuevo no puede salir con conflictos.
- Redacción: reglas en español neutro impersonal, concretas y comprobables; `ayuda` de tú diciendo qué cambia; `ejemplo` y
  `sugerencias` en toda opción de texto. Nada que parezca un pedido de saltarse la seguridad (una prueba recorre todo el
  catálogo con el control automático); nada de «pasar detectores» ni de ocultar el uso de IA.

## Comprobación y respuesta

JSON válido, 2 espacios. Comprobá con Python: ids, prefijos, referencias, tipos, rangos, `ejemplo` y `sugerencias` en las
de texto, `categoria` válida en todos los módulos y objetivos. Respondé cuántos módulos, opciones, avanzadas, objetivos
(por categoría) y plantillas quedaron, con los tokens estimados de cada plantilla nueva.

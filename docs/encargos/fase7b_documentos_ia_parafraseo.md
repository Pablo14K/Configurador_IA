# Encargo: más módulos de documentos — detección de IA, parafraseo y otros (pedido del usuario)

Pedido del usuario (textual): «Agrega más módulos enfocados en detectar IA y parafraseo y demás enfocados a documentos».

Leé antes: el esquema `motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt`, el catálogo
`motor/src/main/resources/catalogo/catalogo.json` (sobre todo la categoría `documentos` y los módulos
`redaccion_natural`, `integridad_academica`, `citas`, `revision_texto`) y los encargos anteriores del catálogo
(`docs/encargos/fase2_catalogo.md`, `fase3_catalogo_doble.md`, `fase7_documentos_catalogo.md`: **sus reglas de redacción y
criterios siguen valiendo todos**). Referencia de patrones de escritura de IA (MIT, sólo como material, no se copia):
`/tmp/claude-0/-home-user-Configurador-IA/df193cf5-3393-5fb6-a862-8893d97abfa1/scratchpad/humanizer/humanizer-main/SKILL.md`.

## Qué podés tocar

**Sólo** `motor/src/main/resources/catalogo/catalogo.json`. Los ids que existen no se borran ni se renombran. **No hagas
commit.**

## La línea que no se cruza

- **Sí**: detectar y explicar **señales** de escritura de IA en un texto (para docentes, editores o para revisar lo
  propio), con evidencia por fragmento, y parafrasear **con integridad** (conservando la cita de la fuente).
- **No**: ninguna opción, regla, ayuda, objetivo ni plantilla que busque **evadir detectores de IA o de plagio**, ocultar
  la autoría de una IA donde se exige declararla, o «disfrazar» un texto ajeno como propio. Nada que nombre detectores
  comerciales como meta a burlar. La regla «declarar el uso de IA cuando se exija» se mantiene y los módulos nuevos que
  reescriben texto **la sugieren**.

## Módulos nuevos, todos en la categoría `documentos` (cada uno con su sección, 4 a 7 opciones)

Íconos permitidos (la app ya los tiene): `manage_search`, `autorenew`, `content_copy`, `summarize`, `translate`,
`lightbulb`, `fact_check`, `bar_chart`, `verified_user`, `accessibility`, `slideshow`, `short_text`, y los que ya usa el
catálogo.

1. `deteccion_ia` «Detección de escritura de IA» (`manage_search`): revisar un texto y listar las señales típicas
   (múltiple con familias de patrones: vocabulario inflado, relleno y anuncios, regla de tres, atribuciones vagas, tono
   servil o promocional, estructura repetitiva, conclusiones genéricas, formato excesivo); informe por fragmento con la
   cita del pasaje y el patrón; **las señales son indicios, no prueba de autoría** (activa por defecto dentro del módulo:
   la regla lo dice y prohíbe emitir un veredicto de autoría o un porcentaje inventado); sugerir una conversación o una
   revisión humana antes de cualquier decisión; separar lo que es estilo de lo que es contenido; opción para revisar el
   propio texto antes de entregarlo (para mejorarlo, no para ocultar el uso de IA).
2. `parafraseo` «Parafraseo con integridad» (`autorenew`): grado (única: ligero, medio, profundo) con lo que cambia cada
   uno; conservar el sentido y comprobarlo contra el original; **mantener siempre la cita de la fuente**; conservar
   términos técnicos y nombres propios; evitar el «parcheo» (cambiar palabras sueltas manteniendo la estructura ajena);
   mostrar original y paráfrasis lado a lado (avanzada); sugiere `integridad_academica.citar_y_parafrasear` y
   `integridad_academica.declarar_uso_ia`.
3. `originalidad` «Originalidad y similitud» (`content_copy`): comparar el texto con las fuentes que entrega la persona,
   marcar pasajes que se superponen, proponer cita textual o paráfrasis con cita, distinguir coincidencias legítimas
   (frases comunes, términos técnicos, referencias) de las que necesitan atribución, informe de pasajes con su fuente.
4. `resumen_sintesis` «Resumen y síntesis» (`summarize`): tipo (única: resumen, abstract, resumen ejecutivo, síntesis de
   varias fuentes, puntos clave), extensión (numérica en palabras, con rango y `paso`), conservar cifras y conclusiones
   con su fuente, no agregar ideas que no estén en el original, separar hechos de interpretaciones.
5. `traduccion` «Traducción y adaptación» (`translate`): idioma de destino (texto con sugerencias), variante, glosario de
   términos fijos (texto, avanzada), conservar formato y citas, adaptar ejemplos culturales sólo si se pide, marcar lo
   intraducible con nota.
6. `argumentacion` «Argumentación y lógica» (`lightbulb`): tesis o idea central explícita, cada afirmación con su
   respaldo, contraargumentos considerados, detección de falacias, transiciones que muestren la relación entre ideas.
7. `evaluacion_fuentes` «Evaluación de fuentes» (`fact_check`): preferir revisadas por pares y oficiales, fecha y
   vigencia, autoría y afiliación, sesgos y conflictos de interés, jerarquía de evidencia (múltiple: metaanálisis,
   ensayos, estudios observacionales, opinión), descartar fuentes sin trazabilidad.
8. `datos_estadistica` «Datos y estadística» (`bar_chart`): reportar n, medidas de tendencia y dispersión, intervalos de
   confianza y tamaños del efecto además de p, formato estadístico según la norma elegida, no inventar ni redondear
   datos sin decirlo, tablas que coincidan con el texto.
9. `etica_investigacion` «Ética de la investigación» (`verified_user`): consentimiento informado, anonimización de
   participantes, aprobación del comité de ética cuando corresponda, declarar conflictos de interés y financiamiento,
   datos sensibles nunca en ejemplos.
10. `accesibilidad_documento` «Accesibilidad del documento» (`accessibility`): títulos con jerarquía real, texto
    alternativo, tablas simples con encabezados, contraste y tamaño de letra, enlaces descriptivos, lenguaje claro.
11. `presentaciones` «Presentaciones y diapositivas» (`slideshow`): una idea por diapositiva, poco texto, notas del
    orador, cantidad de diapositivas (numérica), gráficos legibles, cierre con conclusiones y referencias.
12. `lenguaje_claro` «Lenguaje claro» (`short_text`): nivel de lectura (única: general, técnico, académico), oraciones
    cortas, palabras comunes, explicar los términos técnicos la primera vez, voz activa cuando ayude.

## Objetivos y plantillas

- Al menos **6 objetivos** nuevos en `documentos`: «Revisar si un texto parece de IA», «Parafrasear con citas», «Resumir
  un artículo», «Traducir un documento», «Corregir estilo y argumentación», «Preparar una presentación».
- **2 plantillas**: `revision_docente` (detección de IA como indicios, originalidad, integridad, evaluación de fuentes;
  para quien revisa trabajos ajenos) y `parafraseo_con_citas`. **Sin conflictos** y por debajo de **6.000 tokens** (hay
  una prueba).

## Criterios

- Avanzada sólo si es técnica. Por defecto apagadas o sin valor, salvo la regla de «indicios, no prueba» del módulo de
  detección. Un perfil nuevo no puede salir con conflictos.
- Español neutro impersonal en las reglas; `ayuda` de tú; `ejemplo` y `sugerencias` en toda opción de texto; numéricas con
  rango. Nada que el control de seguridad pueda marcar (una prueba recorre todo el catálogo).

## Comprobación y respuesta

JSON válido; comprobá con Python ids, prefijos, referencias, tipos, rangos, categorías, `ejemplo`/`sugerencias`. Respondé
cuántos módulos, opciones, avanzadas, objetivos por categoría y plantillas quedaron, y los tokens de las plantillas nuevas.

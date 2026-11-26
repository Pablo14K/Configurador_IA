# Encargo: el control de seguridad cubre todo texto del usuario (fase 3)

Hoy `ControlSeguridad` sólo revisa las reglas propias (`reglas/Resolutor.kt`). Pero otros textos que escribe el usuario
—o que vienen en un perfil importado— terminan en los archivos generados sin revisar. **Ningún texto del usuario puede
colar una instrucción que intente rodear la seguridad o las políticas de la IA** (`docs/IDEA.md`, punto 6).

Leé antes: `motor/src/main/kotlin/ia/configurador/motor/seguridad/ControlSeguridad.kt`, `reglas/Resolutor.kt`,
`generadores/Exportador.kt`, `generadores/DocumentosReglas.kt`, `modelo/Perfil.kt` y las pruebas de
`motor/src/test/kotlin/ia/configurador/motor/` (`ResolutorTest.kt`, `ExportadorTest.kt`, `DatosPrueba.kt`).

## Qué podés tocar

- `motor/src/main/kotlin/ia/configurador/motor/reglas/**`, `generadores/**`, `seguridad/**` y
  `motor/src/test/kotlin/**`, `motor/src/test/resources/**`.
- **No toques** `modelo/`, el catálogo (`motor/src/main/resources/`), `app/`, `docs/` ni los `build.gradle.kts`.
  **No hagas commit.**

## Qué se cubre y qué pasa con cada texto si el control lo marca

Cada caso deja un `Aviso` legible para la persona, que dice qué se dejó afuera y por qué (sin repetir el texto marcado).

| Texto del usuario | Si el control lo marca |
|---|---|
| `Perfil.nombre` | el encabezado usa «Configuración» y el slug sale de ahí |
| `Perfil.descripcion` | se usa la descripción por defecto del destino |
| `Perfil.porques[opcion]` | se usa el porqué del catálogo (o ninguno) |
| `Perfil.variables[clave]` | la variable no se reemplaza (queda `{{clave}}`) |
| selección de una opción de **texto** (va en `{{valor}}`) | la opción se trata como inactiva |
| `Perfil.ediciones[seccion]` | se ignora la edición y la sección sale generada |
| `Perfil.prioridades` (cada línea) | esa línea no se incluye |
| `FilaDelegacion` (situación, quién, modelo, razonamiento, nota) | esa fila no se incluye |
| `HerramientaPerfil.notas` y cada `UsoModelo` del perfil (caso, nota) | la nota o la fila no se incluye |
| reglas propias (ya existe) | igual que hoy |

Además, el texto final de una regla **después** de reemplazar las variables se revisa igual que hoy para las propias.

## Pruebas

Una prueba por fila de la tabla: el texto marcado no aparece en ningún archivo generado, aparece el aviso y el resto del
perfil se genera igual. Una prueba de que textos sanos de esos mismos campos (por ejemplo una descripción «revisar la
seguridad de los datos de clientes») pasan sin aviso. Que ningún texto del **catálogo incluido** dispare el control
(recorré todas las reglas, ayudas, porqués e intros de `Motor.catalogoIncluido()`).

## Reglas

- No podés correr Gradle (tu sandbox no tiene sockets); compilá como te resulte (ya lo hiciste con el compilador de
  Kotlin de `.gradle-home/`) y releé cada archivo. Las pruebas las corre el director.
- Todo en español. Funciones puras. Nada de red.

## Qué responder

Los archivos que cambiaste, cómo quedó cubierto cada campo y lo que no se pudo cubrir.

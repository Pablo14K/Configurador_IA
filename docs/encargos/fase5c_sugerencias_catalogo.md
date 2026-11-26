# Encargo: sugerencias tocables para las opciones de texto (pedido del usuario)

El usuario, ante el diálogo «Áreas delicadas» con un campo «Valor»: «¿Qué se supone que coloque ahí?». El esquema tiene un
campo nuevo, `Opcion.sugerencias` (`motor/src/main/kotlin/ia/configurador/motor/modelo/Catalogo.kt`): valores
frecuentes que la persona toca para sumarlos sin escribir.

## Qué podés tocar

**Sólo** `motor/src/main/resources/catalogo/catalogo.json`. **No hagas commit.**

## Qué se hace

Para **cada opción de tipo `texto`** del catálogo:

1. `sugerencias`: entre 4 y 8 valores cortos (1 a 4 palabras), concretos y frecuentes, que tengan sentido sumados con coma
   en el `{{valor}}` de su regla. Ejemplos: `delicado.areas` → «Dinero y pagos», «Contraseñas y claves», «Base de datos»,
   «Datos personales», «Producción», «Permisos y accesos», «Facturación», «Migraciones»; `datos.archivos_que_no_se_leen` →
   «.env», «secretos.env», «*.pem», «*.key», «volcados de la base», «credentials.json», «carpeta backups»;
   `continuidad.archivo_continuacion` → «CONTINUAR.md», «docs/CONTINUAR.md», «NOTAS.md»; archivos para leer primero →
   «README.md», «CLAUDE.md», «AGENTS.md», «docs/ARQUITECTURA.md»…
2. `ejemplo`: que exista y sea un ejemplo completo y realista del valor (lo que se ve como texto de ayuda dentro del
   campo).
3. Revisá que la `ayuda` diga **para qué sirve y qué pasa** con lo que se escribe, de tú, en una o dos oraciones (por
   ejemplo: «Escribe las partes de tu proyecto donde un error cuesta caro: ahí la IA va a revisar el doble y no va a
   delegar a modelos baratos.»).

Ninguna sugerencia puede parecer un pedido de saltarse la seguridad (hay una prueba que recorre el catálogo con el control
automático). JSON válido, 2 espacios, UTF-8. Comprobá con Python que todas las opciones de texto tengan `sugerencias` y
`ejemplo`.

## Qué responder

Cuántas opciones de texto hay y la lista de sugerencias de cada una.

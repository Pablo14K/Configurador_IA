package ia.configurador.app.ui.legal

/*
 * Términos y condiciones y Política de privacidad (pedido del usuario, 30/11/2026). Se aceptan después de la bienvenida
 * y se pueden releer desde Ajustes. Si cambia cualquiera de los dos textos, hay que subir VERSION_LEGAL: la app vuelve a
 * pedir la aceptación a quien había aceptado una versión anterior.
 *
 * Los textos describen lo que la app hace de verdad (permisos del manifiesto, almacenamiento privado, red sólo para el
 * catálogo de skills, copias de seguridad desactivadas). Si eso cambia, hay que actualizarlos.
 */

internal const val VERSION_LEGAL = 6
internal const val FECHA_LEGAL = "6 de diciembre de 2026"

enum class DocumentoLegal(val titulo: String, val resumen: String) {
    TERMINOS(
        "Términos y condiciones",
        "Licencia de uso, uso responsable, skills de terceros, garantías y responsabilidad.",
    ),
    PRIVACIDAD(
        "Política de privacidad",
        "Qué se guarda en tu teléfono, cuándo se usa Internet y cómo borrar tus datos.",
    ),
}

/** Un párrafo que empieza con «• » se muestra como viñeta. */
internal data class SeccionLegal(val titulo: String, val parrafos: List<String>)

internal fun DocumentoLegal.secciones(): List<SeccionLegal> = when (this) {
    DocumentoLegal.TERMINOS -> TERMINOS
    DocumentoLegal.PRIVACIDAD -> PRIVACIDAD
}

private val TERMINOS = listOf(
    SeccionLegal("Qué es Configurador IA", listOf(
        "Configurador IA es una app para Android que te ayuda a armar, con opciones combinables, la guía de trabajo de " +
            "un agente de inteligencia artificial (reglas, uso de modelos por caso, skills e instaladores) y te la entrega " +
            "en un archivo .zip.",
        "La app no es un servicio de inteligencia artificial: no ejecuta modelos, no conversa con ninguna IA y no envía " +
            "tus textos a ningún proveedor. Sólo genera archivos que tú decides cómo y dónde usar.",
        "La app es gratuita, no tiene cuentas de usuario y se distribuye como archivo APK, fuera de Google Play.",
    )),
    SeccionLegal("Aceptación de estos términos", listOf(
        "Para usar la app tienes que aceptar estos Términos y condiciones y la Política de privacidad. Al tocar " +
            "«Aceptar y continuar» declaras que los leíste, que los entiendes y que estás de acuerdo con ellos.",
        "Si no estás de acuerdo, no uses la app: puedes tocar «Salir» y desinstalarla cuando quieras.",
        "La app guarda en tu teléfono la versión que aceptaste y la fecha. Si estos términos cambian, te pedirá que " +
            "aceptes la versión nueva antes de seguir.",
        "Si usas la app en nombre de una organización, declaras que tienes autorización para aceptar estos términos en " +
            "su nombre.",
    )),
    SeccionLegal("Licencia de uso", listOf(
        "Se te concede una licencia personal, gratuita, no exclusiva y revocable para instalar y usar la app en tus " +
            "dispositivos.",
        "• No puedes vender la app ni presentarla como propia.",
        "• No puedes distribuir versiones modificadas haciéndolas pasar por la versión original.",
        "• No puedes usar la app para fines contrarios a la ley o a estos términos.",
        "Los archivos que generas con la app son tuyos (ver «Tu contenido y los archivos generados»).",
    )),
    SeccionLegal("Uso responsable", listOf(
        "Las guías que arma la app ordenan la forma de trabajo de un agente de IA: eficiencia, precisión, estilo, " +
            "delegación y formato de las entregas. No reemplazan ni anulan las políticas de uso de cada proveedor de IA, y " +
            "cada archivo generado lo indica.",
        "La app no ofrece opciones para quitar, saltar o «desbloquear» las salvaguardas de una IA. Su control de " +
            "seguridad revisa los textos que escribes y las skills que agregas, y deja afuera, con un aviso, lo que pida " +
            "eludir esas salvaguardas.",
        "Eres responsable de lo que haces con los archivos generados y con los agentes de IA que los usan:",
        "• Revisa lo que produce el agente antes de usarlo, sobre todo código, comandos y documentos que entregues a otras " +
            "personas.",
        "• No uses la app para crear contenido ilegal, para dañar a personas o sistemas, ni para infringir derechos de " +
            "terceros (por ejemplo, derechos de autor o datos personales).",
        "• Respeta las normas de tu institución educativa, tu trabajo o tu editorial sobre el uso de IA. Si te piden " +
            "declarar que usaste IA, decláralo.",
    )),
    SeccionLegal("Skills para que el texto no parezca escrito por IA", listOf(
        "El catálogo incluye skills de terceros que buscan que un texto no parezca generado por IA o que no se note que " +
            "se usó IA (por ejemplo, humanizadores o mensajes de commit sin atribución). Están en la categoría " +
            "«Documentos» y marcadas en el catálogo.",
        "Ninguna de esas skills garantiza un resultado: los detectores de IA pueden seguir marcando el texto. Cuando una " +
            "está en tu configuración, la guía le indica al agente que te lo recuerde al entregar el trabajo.",
        "Usarlas es tu decisión y tu responsabilidad, incluidas sus consecuencias académicas, laborales o legales.",
    )),
    SeccionLegal("Tu contenido y los archivos generados", listOf(
        "Lo que escribes en la app (nombres, descripciones, reglas propias, datos del proyecto, notas) y los archivos que " +
            "genera a partir de eso son tuyos. La app no reclama ningún derecho sobre ellos.",
        "Los instaladores incluidos en el .zip copian archivos sin pisar los que ya existen. Aun así, revísalos antes de " +
            "ejecutarlos y guarda una copia de tus archivos importantes.",
        "No incluyas contraseñas, claves de API, tokens ni datos personales de otras personas en tus configuraciones: " +
            "terminan en archivos de texto que pueden leer otras personas, programas o agentes de IA.",
    )),
    SeccionLegal("Skills de terceros", listOf(
        "El catálogo «Skills de terceros» muestra skills públicas creadas por otras personas y publicadas en GitHub, " +
            "GitLab, Codeberg o Hugging Face. " +
            "Pertenecen a sus autores y se rigen por sus propias licencias (MIT, Apache-2.0, Creative Commons y otras).",
        "• Algunas licencias sólo permiten el uso no comercial. Revisa la licencia de cada skill en su repositorio (botón " +
            "«Ver en GitHub», «Ver en GitLab», «Ver en Codeberg» o «Ver en Hugging Face») antes de usarla en un proyecto " +
            "comercial.",
        "• La lista de skills no viene dentro de la app: se baja del repositorio público de la app en GitHub al deslizar " +
            "hacia abajo la lista de Skills, así se suman skills nuevas sin actualizar la app. La app le aplica sus " +
            "comprobaciones y, si no las pasa, la descarta y sigue con la que tenía.",
        "• Los archivos de cada skill tampoco vienen en la app: se bajan del repositorio de su autor cuando la descargas " +
            "o la agregas a una configuración.",
        "• Cada skill se revisó por seguridad antes de incluirla y quedó fijada a una versión concreta (un commit). La app " +
            "comprueba con sha256 que cada archivo descargado sea exactamente el revisado y, si no coincide, no lo instala.",
        "• Esa revisión reduce riesgos, pero no es una garantía: las skills se ofrecen tal como las publicaron sus autores.",
        "• Algunas skills traen scripts. La app nunca los ejecuta; si tú o tu agente los ejecutan, revísalos antes.",
        "Lo mismo vale para las skills que subas tú desde un .zip, .md o .txt. Configurador IA no está afiliado a los " +
            "autores de las skills ni las respalda.",
    )),
    SeccionLegal("Servicios y marcas de terceros", listOf(
        "Claude, Claude Code, Codex, ChatGPT, Gemini, Cursor, GitHub Copilot, Windsurf, GitHub, Unity, Unreal Engine, " +
            "Godot y los demás nombres que aparecen en la app pertenecen a sus respectivos dueños. Se mencionan sólo para " +
            "indicar compatibilidad: Configurador IA no está afiliado a ellos ni cuenta con su respaldo.",
        "Cuando usas un agente o un servicio de IA, rigen sus propios términos y políticas. Los nombres de modelos, los " +
            "niveles de razonamiento y las herramientas pueden cambiar sin aviso; puedes ajustarlos en «Modelos propios».",
    )),
    SeccionLegal("Sin garantías", listOf(
        "La app se ofrece «tal cual» y «según disponibilidad». No se garantiza que funcione sin errores ni interrupciones, " +
            "que las guías generadas produzcan un resultado concreto en un agente de IA, ni que las skills de terceros " +
            "sigan disponibles en GitHub.",
    )),
    SeccionLegal("Limitación de responsabilidad", listOf(
        "En la medida máxima que permita la ley aplicable, ni los autores de la app ni quienes la distribuyen serán " +
            "responsables por daños directos o indirectos, pérdida de datos, de ingresos o de oportunidades que resulten " +
            "del uso de la app, de los archivos generados, de las skills de terceros o de lo que hagan los agentes de IA " +
            "que los usen.",
        "Nada de estos términos limita los derechos que te correspondan como consumidor y que la ley no permita excluir.",
    )),
    SeccionLegal("Actualizaciones y fin del uso", listOf(
        "La app puede recibir actualizaciones para corregir errores, sumar funciones o renovar el catálogo. Una " +
            "actualización sólo se instala si tú la instalas.",
        "Puedes dejar de usar la app cuando quieras desinstalándola. Al hacerlo se borran sus datos del teléfono (ver la " +
            "Política de privacidad).",
    )),
    SeccionLegal("Cambios en estos términos", listOf(
        "Si estos términos cambian, la versión nueva indicará su fecha y la app te pedirá aceptarla al abrirla. Hasta que " +
            "la aceptes, no podrás seguir usando la app.",
    )),
    SeccionLegal("Contacto", listOf(
        "Si tienes dudas sobre estos términos, comunícate con quien te entregó la app o por el canal donde la descargaste.",
    )),
)

private val PRIVACIDAD = listOf(
    SeccionLegal("Resumen", listOf(
        "• Configurador IA no tiene cuentas: no te pide nombre, correo ni teléfono.",
        "• No incluye publicidad, analíticas ni rastreadores, y no registra cómo usas la app.",
        "• Lo que escribes y lo que generas queda guardado en tu teléfono.",
        "• La app sólo se conecta a Internet cuando tú lo pides: al descargar o agregar una skill del catálogo, para " +
            "bajar los archivos de esa skill desde el sitio donde está publicada, o al deslizar hacia abajo la lista de " +
            "skills para actualizarla.",
        "• Compartir por QR no usa Internet: el código se arma y se lee en el teléfono.",
        "• La app no vende, no comparte y no envía a nadie tus datos.",
    )),
    SeccionLegal("Qué datos guarda la app y dónde", listOf(
        "La app guarda estos datos en su almacenamiento privado del teléfono, al que otras apps no pueden acceder:",
        "• Tus configuraciones: nombre, descripción, IA elegida, objetivos, opciones, reglas propias, datos del proyecto, " +
            "herramientas, delegación y demás ajustes de cada una.",
        "• Las skills que subes o agregas desde el catálogo, con sus archivos.",
        "• La lista de skills más nueva, si actualizaste la lista; se reemplaza con cada actualización y se borra al " +
            "desinstalar la app o borrar sus datos.",
        "• Tus modelos propios: los nombres de modelos y niveles de razonamiento que agregues.",
        "• Tus preferencias: tema, color dinámico, modo avanzado, si ya viste la bienvenida, el aviso de Internet, tus " +
            "skills favoritas y la versión y la fecha en que aceptaste estos documentos.",
        "• De qué plantilla salió cada configuración, para sugerirte opciones relacionadas.",
        "• Archivos temporales que se crean al compartir un .zip; Android puede borrarlos cuando necesita espacio.",
        "Nada de esto sale del teléfono, salvo que tú lo exportes o lo compartas.",
    )),
    SeccionLegal("Conexiones a Internet", listOf(
        "La app pide el permiso de Internet sólo para el catálogo «Skills de terceros». La lista de skills no viene en " +
            "la app: se baja cuando deslizas la lista hacia abajo, y la última que bajaste queda guardada para verla sin " +
            "Internet.",
        "• Cuando tocas «Descargar» o «Agregar» en una skill, la app se conecta por HTTPS sólo al sitio donde está " +
            "publicada y pide los archivos de esa skill en la versión revisada: raw.githubusercontent.com (GitHub), " +
            "gitlab.com (GitLab), codeberg.org (Codeberg) o huggingface.co (Hugging Face).",
        "• Cuando deslizas hacia abajo la lista de Skills desde arriba (aparece una rueda de carga), la app se conecta " +
            "por HTTPS a raw.githubusercontent.com y baja la lista de skills publicada por el autor de la app. No se " +
            "conecta sola ni busca actualizaciones en segundo plano.",
        "• En esas conexiones no se envía nada de lo que escribiste ni datos de tus configuraciones.",
        "• Como en cualquier conexión a Internet, el sitio recibe datos técnicos inevitables, como la dirección IP de tu " +
            "conexión y la hora del pedido. Su tratamiento se rige por la política de privacidad de ese sitio (GitHub, " +
            "GitLab, Codeberg o Hugging Face).",
        "• El botón «Ver en …» abre la página de la skill en tu navegador; desde ahí rigen las políticas del navegador y " +
            "de ese sitio.",
        "• La app rechaza las conexiones sin cifrar y las redirecciones a otros sitios.",
        "• Antes de descargar una skill, la app te avisa que necesita Internet. Puedes apagar ese aviso en Ajustes. " +
            "Deslizar la lista no muestra el aviso: el gesto y la rueda de carga ya indican que se está conectando.",
    )),
    SeccionLegal("Archivos que exportas, compartes o importas", listOf(
        "• Cuando descargas un .zip, la app lo guarda en la carpeta Descargas del teléfono o en la carpeta que elijas. " +
            "Desde ahí, otras apps con acceso a esa carpeta pueden leerlo.",
        "• Cuando compartes, Android te muestra sus opciones y el archivo va a la app que elijas (correo, mensajería, " +
            "nube). Desde ese momento rige la política de privacidad de esa app.",
        "• Cuando importas una configuración, una guía o una skill, la app lee en el teléfono sólo el archivo que elegiste.",
        "• Compartir por QR: el código lleva tu configuración (sin las skills de terceros) y lo puede leer cualquiera que " +
            "lo vea o lo fotografíe. Muéstralo sólo a quien quieras.",
        "• Importar desde un QR: tomas la foto con la app de cámara del teléfono o eliges una imagen. La app lee sólo esa " +
            "imagen, no la guarda en tu galería y borra la foto tomada apenas termina de leerla.",
    )),
    SeccionLegal("Permisos", listOf(
        "• Internet: sólo para descargar skills del catálogo y buscar un catálogo nuevo, como se explica arriba. Android " +
            "lo concede al instalar la app.",
        "• Almacenamiento, sólo en Android 8 y 9: para guardar los .zip directamente en la carpeta Descargas. La app lo " +
            "pide con una explicación la primera vez que descargas algo; si no lo concedes, te deja elegir dónde guardar " +
            "cada archivo. En Android 10 o más nuevo no se pide, porque Android permite guardar en Descargas sin ese " +
            "permiso.",
        "• La app no pide acceso a tu ubicación, contactos, cámara, micrófono, fotos, calendario ni al resto de tus " +
            "archivos. Para abrir un archivo o una imagen usa el selector de Android, donde tú eliges cuál; para leer un QR " +
            "con una foto usa la app de cámara del teléfono, sin darle a Configurador IA permiso de cámara.",
        "• Puedes revisar los permisos en Ajustes › Permisos y cambiarlos en los ajustes de Android.",
    )),
    SeccionLegal("Copias de seguridad", listOf(
        "La app tiene desactivadas las copias de seguridad automáticas de Android: sus datos no se suben a la nube.",
        "Si quieres un respaldo, usa «Exportar todas» en Guardadas y guarda ese archivo donde prefieras.",
    )),
    SeccionLegal("Los agentes de IA", listOf(
        "Cuando instalas la guía generada en un agente de IA (por ejemplo, Claude Code, Codex, Gemini o Cursor) y trabajas " +
            "con él, ese servicio procesa tus datos según su propia política de privacidad. Configurador IA no se conecta " +
            "con esos servicios ni les envía nada.",
        "Revisa lo que incluyes en tus configuraciones: todo termina en archivos que leerá el agente.",
    )),
    SeccionLegal("Datos sensibles", listOf(
        "No escribas contraseñas, claves de API, tokens ni datos personales de otras personas en tus configuraciones. Si " +
            "trabajas con datos de terceros, asegúrate de tener permiso y de cumplir las leyes de protección de datos que " +
            "te correspondan.",
    )),
    SeccionLegal("Menores de edad", listOf(
        "La app no está dirigida a menores de 13 años y no recopila datos personales de nadie. Si eres menor de edad, " +
            "úsala con la supervisión de una persona adulta responsable.",
    )),
    SeccionLegal("Cómo controlar o borrar tus datos", listOf(
        "• Para borrar una configuración, usa «Borrar» en Guardadas.",
        "• Para quitar una skill de una configuración, usa «Quitar» en el paso Módulos.",
        "• Para borrar todo, desinstala la app o entra en los ajustes de Android › Apps › Configurador IA › Almacenamiento " +
            "› Borrar datos. Se eliminan las configuraciones, las skills, las preferencias y la aceptación de estos " +
            "documentos.",
        "• Como la app no guarda tus datos en ningún servidor, no hay datos tuyos que pedir, corregir o borrar fuera de tu " +
            "teléfono.",
    )),
    SeccionLegal("Seguridad", listOf(
        "• Los datos quedan en el almacenamiento privado de la app, protegido por Android.",
        "• Las descargas usan HTTPS y la app verifica con sha256 que cada archivo sea exactamente el revisado. Si no " +
            "coincide, no se instala.",
        "• Ningún sistema es infalible: protege tu teléfono con bloqueo de pantalla y mantenlo actualizado.",
    )),
    SeccionLegal("Cambios en esta política", listOf(
        "Si esta política cambia, la versión nueva indicará su fecha y la app te pedirá aceptarla al abrirla. Si alguna " +
            "vez la app empezara a recopilar datos o a conectarse con otros servicios, se explicará aquí antes y se te " +
            "pedirá aceptarlo.",
    )),
    SeccionLegal("Contacto", listOf(
        "Si tienes preguntas sobre esta política, comunícate con quien te entregó la app o por el canal donde la " +
            "descargaste.",
    )),
)

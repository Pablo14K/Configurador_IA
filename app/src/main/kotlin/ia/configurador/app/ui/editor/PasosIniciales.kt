package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Commit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.automirrored.outlined.Help
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LowPriority
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Casilla
import ia.configurador.app.ui.componentes.CampoOpcionTexto
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.FilaPlegable
import ia.configurador.app.ui.componentes.ModoSeleccion
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.app.ui.componentes.TarjetaSeleccionable
import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Objetivo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.DetalleObjetivo
import ia.configurador.motor.reglas.LugarAviso

@Composable
internal fun PasoIa(
    estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor, revisionAvanzado: Int, enfoque: EnfoqueAviso?,
) {
    val focoDestinos = enfoque?.takeIf { it.lugar == LugarAviso.Campo("destinosExtra") }
    val (expandida, cambiarExpansion) = recordarExpansionAvanzada(
        estado.modoAvanzado, revisionAvanzado, forzar = focoDestinos?.numero,
    )
    OutlinedTextField(
        value = perfil.nombre, onValueChange = acciones.cambiarNombre,
        label = { Text("Nombre (obligatorio)") }, singleLine = true,
        isError = estado.pedirNombre && perfil.nombre.isBlank(),
        supportingText = {
            Text(
                if (estado.pedirNombre && perfil.nombre.isBlank()) "Escribe un nombre para seguir. También va a ser el nombre del .zip."
                else "También va a ser el nombre del archivo .zip que descargues."
            )
        },
        modifier = Modifier.fillMaxWidth().enfocarAviso(enfoque, LugarAviso.Campo("nombre")),
    )
    OutlinedTextField(
        value = perfil.descripcion, onValueChange = acciones.cambiarDescripcion,
        label = { Text("Descripción") },
        supportingText = { Text("Cuándo tiene que usar la IA estas reglas.") },
        minLines = 2, modifier = Modifier.fillMaxWidth().enfocarAviso(enfoque, LugarAviso.Campo("descripcion")),
    )
    Text("Elige tu IA principal", style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.enfocarAviso(enfoque, LugarAviso.Campo("destinoPrincipal")))
    for (ia in estado.catalogo.ias) {
        val destino = estado.catalogo.destinos.find { it.id == ia.destino }
        TarjetaSeleccionable(
            titulo = ia.nombre, descripcion = destino?.descripcion.orEmpty(), icono = Icons.Outlined.SmartToy,
            seleccionada = ia.destino == perfil.destinoPrincipal,
            onClick = { acciones.elegirIa(ia.destino) },
        )
    }
    DatosProyecto(estado, perfil, acciones, enfoque)
    val destinosExtra = estado.catalogo.destinos.filterNot { it.id == perfil.destinoPrincipal }
    SeccionAvanzada(
        titulo = "Exportar también para otras IAs",
        descripcion = "Agrega archivos para otras IAs al ZIP.",
        cantidad = destinosExtra.size,
        activas = destinosExtra.count { it.id in perfil.destinosExtra },
        expandida = expandida,
        onCambioExpandida = cambiarExpansion,
    ) {
        Column(Modifier.enfocarAviso(enfoque, LugarAviso.Campo("destinosExtra"))) {
            destinosExtra.forEach { destino ->
                Casilla(destino.nombre, destino.id in perfil.destinosExtra) { acciones.alternarDestinoExtra(destino.id) }
            }
            perfil.destinosExtra.filter { id -> estado.catalogo.destinos.none { it.id == id } }.forEach { id ->
                TextButton(onClick = { acciones.alternarDestinoExtra(id) }) {
                    Text("Quitar destino no disponible")
                }
            }
        }
    }
}

@Composable
private fun DatosProyecto(estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor, enfoque: EnfoqueAviso?) {
    val lugar = LugarAviso.Campo("variables")
    val datos = perfil.variables
    val reservados = setOf("proyecto", "rama", "fecha", "nombre")
    val pendientes = estado.datosFaltantes - reservados
    val otros = (datos.keys + pendientes - setOf("proyecto", "rama")).sorted()
    var expandida by rememberSaveable { mutableStateOf(false) }
    var nombre by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(enfoque) { if (enfoque?.lugar == lugar) expandida = true }

    fun cambiar(clave: String, texto: String) {
        val nuevos = if (clave in reservados && texto.isBlank()) datos - clave else datos + (clave to texto)
        acciones.cambiarVariables(nuevos)
    }

    Card(Modifier.fillMaxWidth().enfocarAviso(enfoque, lugar)) {
        Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            Text("Datos de tu proyecto", style = MaterialTheme.typography.titleMedium)
            Text("Opcional. Las reglas pueden usar estos datos en su texto.", style = MaterialTheme.typography.bodyMedium)
            for ((clave, titulo, ejemplo) in listOf(
                Triple("proyecto", "Nombre del proyecto", perfil.nombre.ifBlank { "Nombre de tu configuración" }),
                Triple("rama", "Rama principal", "main"),
            )) {
                val reglas = estado.reglasQueUsan(clave)
                val uso = if (reglas.isEmpty()) "Ninguna regla activa la usa todavía."
                else "La usan: ${reglas.joinToString(", ")}."
                val valorVacio = if (clave == "proyecto") "el nombre de la configuración" else "main"
                CampoOpcionTexto(
                    titulo = titulo, ayuda = "{{$clave}}. Si lo dejas vacío, se usa $valorVacio. $uso",
                    texto = datos[clave].orEmpty(), ejemplo = ejemplo, sugerencias = emptyList(),
                    onCambio = { cambiar(clave, it) }, onAlternarSugerencia = {}, unaLinea = true,
                )
            }
            FilaPlegable(
                titulo = "Otros datos", expandida = expandida, onCambio = { expandida = it },
                resumen = pendientes.size.takeIf { it > 0 }?.let { if (it == 1) "1 dato pendiente" else "$it datos pendientes" },
            ) {
                Text("Si una regla tuya usa {{dato}}, aquí le das valor. Si lo dejas vacío, el marcador queda en la regla.",
                    style = MaterialTheme.typography.bodyMedium)
                for (clave in otros) {
                    key(clave) {
                        CampoTexto("{{$clave}}", datos[clave].orEmpty()) { cambiar(clave, it) }
                        if (clave in datos) {
                            TextButton(onClick = { acciones.cambiarVariables(datos - clave) },
                                modifier = Modifier.heightIn(min = Espacio.toqueMinimo)) { Text("Quitar «$clave»") }
                        }
                    }
                }
                OutlinedTextField(
                    nombre, { nombre = it }, label = { Text("Nombre del dato") },
                    placeholder = { Text("entorno") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                val clave = nombre.trim()
                TextButton(
                    enabled = clave.isNotEmpty() && clave.none { it in "{}" } && clave !in reservados && clave !in otros,
                    onClick = { cambiar(clave, ""); nombre = "" },
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) { Text("Agregar otro dato") }
            }
        }
    }
}

@Composable
internal fun PasoObjetivo(estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor) {
    var objetivoEnDetalle by rememberSaveable { mutableStateOf<String?>(null) }
    val objetivos = estado.catalogo.objetivos
    val mostrarObjetivos: @Composable (List<Objetivo>) -> Unit = { lista ->
        lista.forEach { objetivo ->
            key(objetivo.id) {
                val elegido = objetivo.id in perfil.objetivos
                TarjetaSeleccionable(
                    titulo = objetivo.titulo, descripcion = objetivo.descripcion, icono = iconoCatalogo(objetivo.icono),
                    seleccionada = elegido, modo = ModoSeleccion.MULTIPLE,
                    onClick = { acciones.alternarObjetivo(objetivo.id) },
                    accionSecundaria = if (elegido) "Detalles" to { objetivoEnDetalle = objetivo.id } else null,
                )
            }
        }
    }
    if (estado.catalogo.categorias.isEmpty()) {
        mostrarObjetivos(objetivos)
    } else {
        val grupos = remember(estado.catalogo) { estado.catalogo.agruparPorCategoria(objetivos, Objetivo::categoria) }
        val hayElegidos = objetivos.any { it.id in perfil.objetivos }
        for ((indice, grupo) in grupos.withIndex()) {
            val (categoria, lista) = grupo
            key(categoria.id) {
                val elegidos = lista.count { it.id in perfil.objetivos }
                var abierta by rememberSaveable { mutableStateOf(elegidos > 0 || (!hayElegidos && indice == 0)) }
                val total = if (lista.size == 1) "1 objetivo" else "${lista.size} objetivos"
                val seleccionados = if (elegidos == 1) "1 elegido" else "$elegidos elegidos"
                FilaPlegable(
                    titulo = categoria.titulo, icono = iconoCatalogo(categoria.icono), descripcion = categoria.descripcion,
                    resumen = "$total · $seleccionados", expandida = abierta, onCambio = { abierta = it },
                ) {
                    mostrarObjetivos(lista)
                }
            }
        }
    }
    val objetivo = objetivos.find { it.id == objetivoEnDetalle && it.id in perfil.objetivos }
    if (objetivo != null) {
        val detalles = remember(estado.catalogo, objetivo.id) { Motor.detalleObjetivo(estado.catalogo, objetivo.id) }
        HojaDetalleObjetivo(objetivo.titulo, detalles, onCerrar = { objetivoEnDetalle = null }, onIrAModulos = {
            objetivoEnDetalle = null
            acciones.irAlPaso(2)
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaDetalleObjetivo(
    titulo: String, detalles: List<DetalleObjetivo>, onCerrar: () -> Unit, onIrAModulos: () -> Unit,
) {
    val hoja = rememberBottomSheetState(
        initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = hoja) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Espacio.md)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                Text("Qué prepara «$titulo»", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Deja listas estas opciones para los próximos pasos. Las vas a ver marcadas en Módulos y Herramientas, y ahí puedes cambiarlas.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                for ((modulo, opciones) in detalles.groupBy { it.moduloTitulo }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                        Text(modulo, style = MaterialTheme.typography.titleSmall)
                        opciones.forEach {
                            Text("${it.opcionTitulo}: ${it.valorLegible}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            TextButton(onClick = onIrAModulos, modifier = Modifier.align(Alignment.End)) { Text("Ver en Módulos") }
        }
    }
}

internal fun iconoCatalogo(icono: String): ImageVector = when (icono) {
    "accessibility" -> Icons.Outlined.Accessibility
    "autorenew" -> Icons.Outlined.Autorenew
    "bar_chart" -> Icons.Outlined.BarChart
    "content_copy" -> Icons.Outlined.ContentCopy
    "fact_check" -> Icons.Outlined.FactCheck
    "lightbulb" -> Icons.Outlined.Lightbulb
    "manage_search" -> Icons.AutoMirrored.Outlined.ManageSearch
    "short_text" -> Icons.AutoMirrored.Outlined.ShortText
    "slideshow" -> Icons.Outlined.Slideshow
    "summarize" -> Icons.Outlined.Summarize
    "verified_user" -> Icons.Outlined.VerifiedUser
    "article" -> Icons.AutoMirrored.Outlined.Article
    "description" -> Icons.Outlined.Description
    "draw" -> Icons.Outlined.Draw
    "format_list_numbered" -> Icons.Outlined.FormatListNumbered
    "format_quote" -> Icons.Outlined.FormatQuote
    "gavel" -> Icons.Outlined.Gavel
    "image" -> Icons.Outlined.Image
    "quiz" -> Icons.Outlined.Quiz
    "spellcheck" -> Icons.Outlined.Spellcheck
    "table_chart" -> Icons.Outlined.TableChart
    "terminal" -> Icons.Outlined.Terminal
    "account_tree" -> Icons.Outlined.AccountTree
    "badge" -> Icons.Outlined.Badge
    "bug_report" -> Icons.Outlined.BugReport
    "build" -> Icons.Outlined.Build
    "checklist" -> Icons.Outlined.Checklist
    "code" -> Icons.Outlined.Code
    "delete_forever" -> Icons.Outlined.DeleteForever
    "format_align_left" -> Icons.AutoMirrored.Outlined.FormatAlignLeft
    "memory" -> Icons.Outlined.Memory
    "menu_book" -> Icons.AutoMirrored.Outlined.MenuBook
    "schedule" -> Icons.Outlined.Schedule
    "science" -> Icons.Outlined.Science
    "translate" -> Icons.Outlined.Translate
    "travel_explore" -> Icons.Outlined.TravelExplore
    "balance" -> Icons.Outlined.Balance
    "commit" -> Icons.Outlined.Commit
    "edit_note" -> Icons.Outlined.EditNote
    "extension" -> Icons.Outlined.Extension
    "forum" -> Icons.Outlined.Forum
    "groups" -> Icons.Outlined.Groups
    "help" -> Icons.AutoMirrored.Outlined.Help
    "history" -> Icons.Outlined.History
    "inventory_2" -> Icons.Outlined.Inventory2
    "lock" -> Icons.Outlined.Lock
    "low_priority" -> Icons.Outlined.LowPriority
    "savings" -> Icons.Outlined.Savings
    "school" -> Icons.Outlined.School
    "speed" -> Icons.Outlined.Speed
    "verified" -> Icons.Outlined.Verified
    "warning" -> Icons.Outlined.WarningAmber
    "widgets" -> Icons.Outlined.Widgets
    else -> Icons.Outlined.Tune
}

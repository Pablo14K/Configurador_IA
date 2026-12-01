package ia.configurador.app.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.estado.ResumenPerfil
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.BarraDesplazamientoRapido
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.EstadoVacio
import ia.configurador.app.ui.componentes.TarjetaPerfil
import ia.configurador.app.ui.componentes.columnasPara
import ia.configurador.app.ui.componentes.rememberTamanoVentana
import ia.configurador.app.ui.efectos.IndicadorCarga
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class AccionesBiblioteca(
    val nuevo: () -> Unit = {},
    val abrir: (String) -> Unit = {},
    val descargar: (String) -> Unit = {},
    val duplicar: (String) -> Unit = {},
    val renombrar: (String, String) -> Unit = { _, _ -> },
    val borrar: (String) -> Unit = {},
    val buscar: (String) -> Unit = {},
)

@Composable
fun PantallaBiblioteca(viewModel: BibliotecaViewModel, acciones: AccionesBiblioteca) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.contentResolver
    val exportador = rememberLauncherForActivityResult(CrearCopia) { uri ->
        if (uri != null) viewModel.exportarCopia(resolver, uri)
    }
    val importador = rememberLauncherForActivityResult(AbrirCopia) { uri ->
        if (uri != null) viewModel.importarCopia(resolver, uri)
    }
    ContenidoBiblioteca(
        estado, acciones,
        onExportarCopia = { exportador.launch("configuraciones.zip") },
        onImportarCopia = { importador.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
        onCerrarCopia = viewModel::cerrarResultadoCopia,
        onReintentarCarga = viewModel::reintentarCarga,
        onCerrarError = viewModel::cerrarErrorOperacion,
    )
}

private object CrearCopia : ActivityResultContracts.CreateDocument("application/zip") {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

private object AbrirCopia : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

@Composable
fun ContenidoBiblioteca(
    estado: EstadoBiblioteca,
    acciones: AccionesBiblioteca,
    onExportarCopia: () -> Unit = {},
    onImportarCopia: () -> Unit = {},
    onCerrarCopia: () -> Unit = {},
    onReintentarCarga: () -> Unit = {},
    onCerrarError: () -> Unit = {},
) {
    val consulta = estado.consulta.trim()
    val visibles = estado.perfiles.filter {
        it.perfil.nombre.contains(consulta, ignoreCase = true) ||
            it.iaPrincipal.contains(consulta, ignoreCase = true)
    }
    val estadoLista = rememberLazyListState()
    val columnas = columnasPara(rememberTamanoVentana())
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = estadoLista,
        contentPadding = PaddingValues(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { TituloPantalla("Mis configuraciones") }
                MenuCopia(estado, onExportarCopia, onImportarCopia)
            }
        }
        if (estado.importando || estado.exportandoCopia) {
            item { Text(if (estado.exportandoCopia) "Guardando copia…" else "Importando copia…") }
        }
        val error = estado.errorOperacion ?: estado.errorCarga
        if (error != null) {
            val esCarga = estado.errorOperacion == null
            item {
                EstadoVacio(
                    Icons.Outlined.FolderOpen, error.titulo,
                    listOf(error.porque, error.comoSeArregla).filter(String::isNotBlank).joinToString(" "),
                    textoAccion = if (esCarga) "Reintentar" else "Volver a la lista",
                    onAccion = if (esCarga) onReintentarCarga else onCerrarError,
                )
            }
            return@LazyColumn
        }
        if (estado.perfiles.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = estado.consulta,
                    onValueChange = acciones.buscar,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Buscar configuraciones") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                )
            }
        }
        items(estado.perfilesDanados) { id ->
            BannerAviso(
                "Hay un archivo guardado que la app no puede leer. Ábrelo para ver cómo retirarlo.",
                titulo = "Perfil dañado", textoAccion = "Revisar archivo", onAccion = { acciones.abrir(id) },
            )
        }
        when {
            estado.cargando -> item { IndicadorCarga() }
            estado.perfiles.isEmpty() && estado.perfilesDanados.isEmpty() -> item {
                EstadoVacio(
                    Icons.Outlined.FolderOpen, "Aún no tienes configuraciones",
                    "Crea tu primera guía de trabajo.",
                    textoAccion = "Nueva configuración", onAccion = acciones.nuevo,
                )
            }
            visibles.isEmpty() && estado.perfiles.isNotEmpty() -> item {
                EstadoVacio(Icons.Outlined.Search, "Sin resultados", "Prueba con otro nombre o IA.")
            }
            else -> items(visibles.chunked(columnas), key = { fila -> fila.first().perfil.id }) { fila ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.md)) {
                    for (resumen in fila) Box(Modifier.weight(1f)) { TarjetaEnBiblioteca(resumen, acciones) }
                    repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    BarraDesplazamientoRapido(estadoLista, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
    estado.resultadoCopia?.let { resultado ->
        AlertDialog(
            onDismissRequest = onCerrarCopia,
            title = { Text("Resultado de la importación") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    item { Text("Configuraciones importadas · ${resultado.importadas}") }
                    if (resultado.omisiones.isNotEmpty()) {
                        item { Text("Configuraciones omitidas · ${resultado.omisiones.size}") }
                        items(resultado.omisiones) { aviso -> Text("${aviso.mensaje} ${aviso.comoSeArregla}") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onCerrarCopia) { Text("Cerrar") } },
        )
    }
}

@Composable
private fun MenuCopia(estado: EstadoBiblioteca, onExportar: () -> Unit, onImportar: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }, enabled = !estado.importando && !estado.exportandoCopia) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "Copia de configuraciones")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Exportar todas") },
                enabled = estado.perfiles.isNotEmpty(),
                onClick = {
                    abierto = false
                    onExportar()
                },
            )
            DropdownMenuItem(
                text = { Text("Importar copia") },
                onClick = {
                    abierto = false
                    onImportar()
                },
            )
        }
    }
}

@Composable
internal fun TarjetaEnBiblioteca(resumen: ResumenPerfil, acciones: AccionesBiblioteca) {
    val perfil = resumen.perfil
    val nombre = perfil.nombre.ifBlank { "Configuración sin nombre" }
    val fecha = runCatching { LocalDate.parse(perfil.modificadoEl).format(FORMATO_FECHA) }
        .getOrDefault(perfil.modificadoEl)
    var renombrando by rememberSaveable { mutableStateOf(false) }
    var nuevoNombre by rememberSaveable { mutableStateOf("") }
    var compartiendoQr by rememberSaveable { mutableStateOf(false) }
    TarjetaPerfil(
        nombre = nombre, iaPrincipal = resumen.iaPrincipal, fechaModificacion = fecha,
        cantidadReglas = resumen.cantidadReglas, onClick = { acciones.abrir(perfil.id) },
        onDuplicar = { acciones.duplicar(perfil.id) }, onDescargar = { acciones.descargar(perfil.id) },
        onRenombrar = { nuevoNombre = perfil.nombre; renombrando = true },
        onBorrar = { acciones.borrar(perfil.id) },
        onCompartirQr = { compartiendoQr = true },
    )
    if (compartiendoQr) CompartirPerfilPorQr(perfil, alCerrar = { compartiendoQr = false })
    if (renombrando) {
        AlertDialog(
            onDismissRequest = { renombrando = false },
            title = { Text("Renombrar configuración") },
            text = {
                OutlinedTextField(
                    value = nuevoNombre, onValueChange = { nuevoNombre = it },
                    label = { Text("Nombre") }, singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { acciones.renombrar(perfil.id, nuevoNombre.trim()); renombrando = false },
                    enabled = nuevoNombre.isNotBlank(),
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { renombrando = false }) { Text("Cancelar") } },
        )
    }
}

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu")

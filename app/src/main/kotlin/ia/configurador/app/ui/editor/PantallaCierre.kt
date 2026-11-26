package ia.configurador.app.ui.editor

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Gravedad

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantallaCierre(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    mensajes: SnackbarHostState,
    exportando: Boolean,
    errorEscrituraZip: String?,
    guardandoParaSalir: Boolean,
    volver: () -> Unit,
) {
    val exportacion = estado.exportacion
    val archivos = exportacion?.archivos.orEmpty()
    val reglas = estado.resuelta?.secciones.orEmpty().sumOf { if (it.textoEditado == null) it.reglas.size else 1 }
    val ia = estado.catalogo.ias.find { it.destino == perfil.destinoPrincipal }?.nombre
        ?: estado.catalogo.destinos.find { it.id == perfil.destinoPrincipal }?.nombre ?: "IA no disponible"
    val contexto = LocalContext.current
    val bytes = remember(archivos) { archivos.sumOf { (it.bytes?.size ?: it.contenido.encodeToByteArray().size).toLong() } }
    val disponible = archivos.isNotEmpty() && !estado.calculando && !exportando && !guardandoParaSalir
    Scaffold(
        snackbarHost = { SnackbarHost(mensajes) },
        topBar = {
            TopAppBar(title = {}, navigationIcon = {
                IconButton(onClick = volver, enabled = !guardandoParaSalir) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Exportar")
                }
            })
        },
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(Espacio.lg),
            verticalArrangement = Arrangement.spacedBy(Espacio.md),
        ) {
            Text("Tu configuración está lista", style = MaterialTheme.typography.headlineMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    Text(perfil.nombre, style = MaterialTheme.typography.titleLarge)
                    Text("IA principal · $ia")
                    if (estado.calculando) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else {
                        val textoReglas = if (reglas == 1) "1 regla" else "$reglas reglas"
                        val textoArchivos = if (archivos.size == 1) "1 archivo" else "${archivos.size} archivos"
                        Text("$textoReglas · $textoArchivos")
                        Text("Tamaño estimado antes de comprimir · ${Formatter.formatShortFileSize(contexto, bytes)}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            estado.errorGuardado?.let {
                BannerAviso(it, textoAccion = "Reintentar", onAccion = acciones.reintentarGuardado)
            }
            val error = errorEscrituraZip ?: estado.errorCalculo ?: if (archivos.isEmpty() && !estado.calculando) {
                exportacion?.avisos?.firstOrNull { it.gravedad == Gravedad.ERROR }?.let { "${it.mensaje} ${it.comoSeArregla}" }
                    ?: "Vuelve a Exportar e incluye al menos un archivo."
            } else null
            if (error != null) BannerAviso(error, titulo = "No se pudo preparar la descarga")

            Button(onClick = acciones.guardarZip, enabled = disponible,
                modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)) { Text("Descargar .zip") }
            OutlinedButton(onClick = acciones.hacerloMasTarde, enabled = !guardandoParaSalir && !exportando,
                modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)) { Text("Hacerlo más tarde") }
            TextButton(onClick = acciones.compartirZip, enabled = disponible,
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = Espacio.toqueMinimo)) { Text("Compartir") }
        }
    }
}

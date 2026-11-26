package ia.configurador.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.ui.componentes.Espacio

@Composable
fun PantallaInicio(viewModel: BibliotecaViewModel, acciones: AccionesBiblioteca, onPlantillas: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.contentResolver
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importar(resolver, uri)
    }
    LaunchedEffect(estado.importado) {
        estado.importado?.let {
            viewModel.consumirImportado()
            acciones.abrir(it)
        }
    }
    ContenidoInicio(
        estado, acciones, onPlantillas,
        onImportar = {
            selector.launch(arrayOf(
                "application/json", "application/zip", "application/x-zip-compressed",
                "application/octet-stream", "text/plain",
            ))
        },
        onCerrarProblemas = viewModel::cerrarProblemasImportacion,
    )
}

@Composable
fun ContenidoInicio(
    estado: EstadoBiblioteca,
    acciones: AccionesBiblioteca,
    onPlantillas: () -> Unit,
    onImportar: () -> Unit,
    onCerrarProblemas: () -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        item {
            Text("Configurador IA", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        }
        item { Text("Crea la guía de trabajo de tu IA y expórtala en un .zip listo para instalar.") }
        item {
            Button(
                onClick = acciones.nuevo,
                modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.xxl),
            ) {
                Text("Nueva configuración")
            }
        }
        item {
            OutlinedButton(onClick = onPlantillas, modifier = Modifier.fillMaxWidth()) {
                Text("Empezar desde una plantilla")
            }
        }
        item {
            TextButton(onClick = onImportar, enabled = !estado.importando, modifier = Modifier.fillMaxWidth()) {
                Text(if (estado.importando) "Importando…" else "Importar")
            }
        }
        if (estado.perfiles.isNotEmpty()) {
            item { Text("Últimas configuraciones", style = MaterialTheme.typography.titleMedium) }
            items(estado.perfiles.take(3), key = { it.perfil.id }) { resumen ->
                TarjetaEnBiblioteca(resumen, acciones)
            }
        }
    }
    if (estado.problemasImportacion.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onCerrarProblemas,
            title = { Text("No se pudo importar") },
            text = { Text(estado.problemasImportacion.joinToString("\n\n"), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = onCerrarProblemas) { Text("Aceptar") } },
        )
    }
}

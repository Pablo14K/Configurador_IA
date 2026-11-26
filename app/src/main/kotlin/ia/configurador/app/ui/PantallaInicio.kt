package ia.configurador.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.motor.importacion.ResultadoImportacion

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
        onImportar = { selector.launch(arrayOf("*/*")) },
        onCerrarProblemas = viewModel::cerrarProblemasImportacion,
        onImportarCompatible = viewModel::importarCompatible,
        titulosSeccion = viewModel.catalogo.secciones.associate { it.id to it.titulo },
    )
}

@Composable
fun ContenidoInicio(
    estado: EstadoBiblioteca,
    acciones: AccionesBiblioteca,
    onPlantillas: () -> Unit,
    onImportar: () -> Unit,
    onCerrarProblemas: () -> Unit = {},
    onImportarCompatible: () -> Unit = {},
    titulosSeccion: Map<String, String> = emptyMap(),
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
            TextButton(onClick = onImportar, enabled = !estado.importando && !estado.exportandoCopia, modifier = Modifier.fillMaxWidth()) {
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
        val puedeImportar = estado.puedeImportarCompatible
        AlertDialog(
            onDismissRequest = onCerrarProblemas,
            title = { Text(if (puedeImportar) "Revisa qué cambiará al importar" else "No se pudo importar el perfil") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    estado.problemasImportacion.forEach { problema ->
                        Text(if (puedeImportar) "• $problema" else problema)
                    }
                }
            },
            confirmButton = {
                if (puedeImportar) TextButton(onClick = onImportarCompatible) { Text("Importar igual") }
                else TextButton(onClick = onCerrarProblemas) { Text("Cerrar") }
            },
            dismissButton = {
                if (puedeImportar) TextButton(onClick = onCerrarProblemas) { Text("Cancelar") }
            },
        )
    }
    estado.guiaPendiente?.let {
        ResumenGuiaImportada(it, titulosSeccion, estado.importando, onCerrarProblemas, onImportarCompatible)
    }
}

@Composable
private fun ResumenGuiaImportada(
    resultado: ResultadoImportacion,
    titulos: Map<String, String>,
    importando: Boolean,
    onCancelar: () -> Unit,
    onConfirmar: () -> Unit,
) {
    val resumen = resultado.resumen
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Revisa la guía importada") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                item {
                    Text(resultado.perfil.nombre, style = MaterialTheme.typography.titleSmall)
                    Text("Reglas para guardar · ${resumen.reglasPorSeccion.values.sum()}")
                }
                items(resumen.reglasPorSeccion.entries.toList(), key = { it.key }) { (id, cantidad) ->
                    Text("${titulos[id] ?: id} · $cantidad")
                }
                item {
                    Text("Delegación · ${resumen.filasDelegacion} filas", style = MaterialTheme.typography.titleSmall)
                }
                items(resultado.perfil.delegacion) { fila ->
                    Column {
                        Text(fila.situacion, style = MaterialTheme.typography.titleSmall)
                        val detalle = listOf(fila.quien, fila.modelo, fila.razonamiento).filter(String::isNotBlank)
                        if (detalle.isNotEmpty()) Text(detalle.joinToString(" · "))
                        if (fila.nota.isNotBlank()) Text(fila.nota)
                    }
                }
                if (resumen.omisiones.isNotEmpty()) {
                    item { Text("Qué quedó fuera", style = MaterialTheme.typography.titleSmall) }
                    items(resumen.omisiones) { aviso -> Text("${aviso.mensaje} ${aviso.comoSeArregla}") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar, enabled = !importando) { Text("Guardar y abrir") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}

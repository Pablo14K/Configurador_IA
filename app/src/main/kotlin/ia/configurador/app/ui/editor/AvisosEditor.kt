package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.BannerConflicto
import ia.configurador.app.ui.componentes.BannerSugerencia
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.reglas.Sugerencia
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaAvisos(
    estado: EstadoEditor,
    acciones: AccionesEditor,
    activarReferencia: (String) -> Unit,
    onCerrar: () -> Unit,
) {
    val avisos = estado.exportacion?.avisos.orEmpty()
    val resuelta = estado.resuelta
    ModalBottomSheet(onDismissRequest = onCerrar) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.md),
        ) {
            Text("Avisos de la configuración", style = MaterialTheme.typography.titleLarge)
            if (resuelta?.conflictos.orEmpty().isEmpty() && resuelta?.faltantes.orEmpty().isEmpty() &&
                estado.sugerencias.isEmpty() && avisos.isEmpty()
            ) {
                Text(if (estado.calculando) "Revisando la configuración…" else "No hay avisos.")
            }
            ConflictosYFaltantes(estado, acciones, activarReferencia)
            estado.sugerencias.forEach { AvisoSugerencia(estado.catalogo, it, acciones, activarReferencia) }
            avisos.forEach { BannerAviso(it.mensaje, titulo = "Aviso de exportación") }
        }
    }
}

@Composable
internal fun ConflictosYFaltantes(
    estado: EstadoEditor,
    acciones: AccionesEditor,
    activarReferencia: (String) -> Unit,
) {
    val catalogo = estado.catalogo
    estado.resuelta?.conflictos.orEmpty().forEach { conflicto ->
        BannerConflicto(
            opcionA = catalogo.tituloReferencia(conflicto.a),
            opcionB = catalogo.tituloReferencia(conflicto.b),
            mensaje = conflicto.mensaje,
            onQuedarseConA = { acciones.resolverConflicto(conflicto, true) },
            onQuedarseConB = { acciones.resolverConflicto(conflicto, false) },
        )
    }
    estado.resuelta?.faltantes.orEmpty().forEach { faltante ->
        BannerAviso(
            faltante.mensaje, titulo = "Falta una opción",
            textoAccion = "Activar", onAccion = { activarReferencia(faltante.referencia) },
        )
    }
}

@Composable
internal fun AvisoSugerencia(
    catalogo: Catalogo,
    sugerencia: Sugerencia,
    acciones: AccionesEditor,
    activarReferencia: (String) -> Unit,
) {
    BannerSugerencia(
        titulo = catalogo.tituloReferencia(sugerencia.referencia),
        mensaje = sugerencia.mensaje,
        onActivar = { activarReferencia(sugerencia.referencia) },
        onDescartar = { acciones.descartarSugerencia(sugerencia) },
    )
}

internal fun Catalogo.opcionDeReferencia(referencia: String): Opcion? =
    modulos.firstNotNullOfOrNull { modulo -> modulo.opciones.find { it.id == referencia.substringBefore('=') } }

internal fun requiereTexto(opcion: Opcion): Boolean =
    opcion.tipo == TipoOpcion.TEXTO && (opcion.porDefecto as? JsonPrimitive)?.contentOrNull.isNullOrBlank()

private fun Catalogo.tituloReferencia(referencia: String): String {
    if (referencia.startsWith("herramienta:")) {
        return herramientas.find { it.id == referencia.substringAfter(':') }?.nombre ?: referencia
    }
    val opcion = opcionDeReferencia(referencia) ?: return referencia
    val valor = opcion.valores.find { it.id == referencia.substringAfter('=', "") }
    return if (valor == null) opcion.titulo else "${opcion.titulo} · ${valor.titulo}"
}

@Composable
internal fun DialogoActivarTexto(opcion: Opcion, onCerrar: () -> Unit, onActivar: (String) -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(opcion.titulo) },
        text = {
            OutlinedTextField(
                value = texto, onValueChange = { texto = it },
                label = { Text("Valor") }, placeholder = { Text(opcion.ejemplo.orEmpty()) },
                supportingText = { Text(opcion.ayuda) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onActivar(texto.trim()) }, enabled = texto.isNotBlank()) { Text("Activar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

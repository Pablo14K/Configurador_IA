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
import ia.configurador.app.estado.tituloReferencia
import ia.configurador.app.ui.componentes.TarjetaAviso
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.Conflicto
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.reglas.Sugerencia
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal val EstadoEditor.avisos: List<Aviso>
    get() = (exportacion?.avisos ?: resuelta?.avisos.orEmpty()) + avisosCombinacion

private val EstadoEditor.avisosCombinacion: List<Aviso>
    get() = choques.map {
        Aviso(Gravedad.INFORMACION, CategoriaAviso.COMBINACION, "Cambio de selección", it.mensaje,
            it.porque, it.comoSeArregla, LugarAviso.Opcion(it.opcionId))
    } + otrosCambios

private fun lugarReferencia(referencia: String): LugarAviso =
    if (referencia.startsWith("herramienta:")) LugarAviso.Herramienta(referencia.substringAfter(':'))
    else LugarAviso.Opcion(referencia.substringBefore('='))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaAvisos(
    estado: EstadoEditor,
    acciones: AccionesEditor,
    activarReferencia: (String) -> Unit,
    ir: (LugarAviso) -> Unit,
    resolver: (Conflicto, Boolean) -> Unit,
    onCerrar: () -> Unit,
    filtro: String? = null,
) {
    val combinacion = estado.avisosCombinacion
    val avisos = when (filtro) {
        null -> estado.avisos
        "" -> combinacion
        else -> estado.exportacion?.avisosPorArchivo?.get(filtro).orEmpty().map { it.aviso }.distinct()
    }
    ModalBottomSheet(onDismissRequest = onCerrar) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Text(when (filtro) {
                null -> "Avisos de la configuración"
                "" -> "Cambios en la configuración"
                else -> filtro
            }, style = MaterialTheme.typography.titleLarge)
            val quedanEnlaces = filtro == null && (
                !estado.resuelta?.conflictos.isNullOrEmpty() || !estado.resuelta?.faltantes.isNullOrEmpty() ||
                    estado.sugerencias.isNotEmpty()
                )
            if (avisos.isEmpty() && !quedanEnlaces) {
                Text(if (estado.calculando) "Revisando la configuración…" else "No hay avisos.")
            }
            for (gravedad in Gravedad.entries) {
                val grupo = avisos.filter { it.gravedad == gravedad }
                if (grupo.isEmpty()) continue
                EncabezadoAvisos(when (gravedad) {
                    Gravedad.ERROR -> "Errores"
                    Gravedad.ADVERTENCIA -> "Advertencias"
                    Gravedad.INFORMACION -> "Información"
                })
                grupo.forEach { aviso ->
                    TarjetaAviso(aviso, buildList {
                        aviso.lugar?.let { lugar -> add("Ir" to { ir(lugar) }) }
                        if (aviso in combinacion) {
                            estado.avisoAlMomento?.let { pendiente ->
                                add("Deshacer" to { acciones.deshacerAviso(pendiente.id); onCerrar() })
                            }
                        }
                    })
                }
            }
            if (filtro == null) {
                ConflictosYFaltantes(estado, acciones, activarReferencia, ir, resolver, conEncabezados = true)
                if (estado.sugerencias.isNotEmpty()) EncabezadoAvisos("Sugerencias")
                estado.sugerencias.forEach { AvisoSugerencia(estado.catalogo, it, acciones, activarReferencia, ir) }
            }
        }
    }
}

@Composable
private fun EncabezadoAvisos(titulo: String) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun ConflictosYFaltantes(
    estado: EstadoEditor,
    acciones: AccionesEditor,
    activarReferencia: (String) -> Unit,
    ir: (LugarAviso) -> Unit,
    resolver: (Conflicto, Boolean) -> Unit = acciones.resolverConflicto,
    conEncabezados: Boolean = false,
) {
    val catalogo = estado.catalogo
    val conflictos = estado.resuelta?.conflictos.orEmpty()
    val faltantes = estado.resuelta?.faltantes.orEmpty()
    if (conEncabezados && conflictos.isNotEmpty()) EncabezadoAvisos("Conflictos")
    conflictos.forEach { conflicto ->
        val a = catalogo.tituloReferencia(conflicto.a)
        val b = catalogo.tituloReferencia(conflicto.b)
        TarjetaAviso(
            Aviso(Gravedad.ERROR, CategoriaAviso.CONFLICTO, "Dos opciones chocan", conflicto.mensaje,
                conflicto.porque, conflicto.comoSeArregla),
            listOf(
                "Quedarme con «$a»" to { resolver(conflicto, true) },
                "Quedarme con «$b»" to { resolver(conflicto, false) },
                "Ir" to { ir(lugarReferencia(conflicto.a)) },
            ),
        )
    }
    if (conEncabezados && faltantes.isNotEmpty()) EncabezadoAvisos("Opciones necesarias")
    faltantes.forEach { faltante ->
        TarjetaAviso(
            Aviso(Gravedad.ADVERTENCIA, CategoriaAviso.FALTANTE, "Falta una opción", faltante.mensaje,
                faltante.porque, faltante.comoSeArregla),
            listOf(
                "Activar" to { activarReferencia(faltante.referencia) },
                "Ir" to { ir(lugarReferencia(faltante.referencia)) },
            ),
        )
    }
}

@Composable
internal fun AvisoSugerencia(
    catalogo: Catalogo,
    sugerencia: Sugerencia,
    acciones: AccionesEditor,
    activarReferencia: (String) -> Unit,
    ir: (LugarAviso) -> Unit,
) {
    TarjetaAviso(
        Aviso(Gravedad.INFORMACION, CategoriaAviso.SUGERENCIA, catalogo.tituloReferencia(sugerencia.referencia),
            sugerencia.mensaje, sugerencia.porque, sugerencia.comoSeArregla),
        listOf(
            "Activar" to { activarReferencia(sugerencia.referencia) },
            "Ir" to { ir(lugarReferencia(sugerencia.referencia)) },
            "Descartar" to { acciones.descartarSugerencia(sugerencia) },
        ),
    )
}

internal fun Catalogo.opcionDeReferencia(referencia: String): Opcion? =
    modulos.firstNotNullOfOrNull { modulo -> modulo.opciones.find { it.id == referencia.substringBefore('=') } }

internal fun requiereTexto(opcion: Opcion): Boolean =
    opcion.tipo == TipoOpcion.TEXTO && (opcion.porDefecto as? JsonPrimitive)?.contentOrNull.isNullOrBlank()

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

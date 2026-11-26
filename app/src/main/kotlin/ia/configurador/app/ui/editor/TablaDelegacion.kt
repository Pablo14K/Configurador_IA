package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Desplegable
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.FilaPlegable
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Modelo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.LugarAviso

@Composable
internal fun TablaDelegacion(estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor, enfoque: EnfoqueAviso?) {
    val herramientas = estado.catalogo.herramientas.filter { h -> perfil.herramientas.any { it.id == h.id } }
    val quienes = listOf("director" to "Director") + herramientas.map { it.id to it.nombre } + agentes.map { it to it }
    val modelosIa = estado.catalogo.ias.find { it.destino == perfil.destinoPrincipal }?.modelos.orEmpty()
    val filas = perfil.delegacion
    var abierta by rememberSaveable { mutableStateOf<Int?>(null) }
    Card(Modifier.fillMaxWidth().enfocarAviso(enfoque, LugarAviso.Campo("delegacion"))) {
        Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            Text("Qué se delega y a quién", style = MaterialTheme.typography.titleMedium)
            Text(
                "Le dice a la IA qué trabajo hace ella y cuál pasa a cada herramienta o agente, con qué modelo y nivel. Si la dejas vacía, el archivo se genera sin tabla.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = acciones.armarDelegacion, modifier = Modifier.heightIn(min = Espacio.toqueMinimo)) {
                Text("Armar la tabla con mis herramientas")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                TextButton(
                    onClick = {
                        acciones.cambiarDelegacion(filas + FilaDelegacion("", "director"))
                        abierta = filas.size
                    },
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) { Text("Agregar fila") }
                if (estado.delegacionSugerida.isNotEmpty()) {
                    TextButton(onClick = {
                        acciones.cargarDelegacionSugerida()
                        abierta = null
                    }, modifier = Modifier.heightIn(min = Espacio.toqueMinimo)) { Text("Cargar la tabla de la plantilla") }
                }
            }
            filas.forEachIndexed { indice, fila ->
                key(indice) {
                    val modelos = when (fila.quien) {
                        "director", in agentes -> modelosIa
                        else -> herramientas.find { it.id == fila.quien }?.modelos.orEmpty()
                    }
                    val quien = quienes.find { it.first == fila.quien }?.second ?: fila.quien.ifBlank { "Sin asignar" }
                    val modelo = modelos.find { it.id == fila.modelo }?.nombre ?: fila.modelo
                    val resumen = listOf(quien, modelo, fila.razonamiento).filter(String::isNotBlank).joinToString(" · ")
                    FilaPlegable(
                        titulo = fila.situacion.ifBlank { "Situación sin definir" },
                        resumen = "→ $resumen",
                        expandida = abierta == indice,
                        onCambio = { abierta = if (it) indice else null },
                    ) {
                        CamposFilaDelegacion(fila, quienes, modelos) { nueva ->
                            acciones.cambiarDelegacion(filas.toMutableList().apply { set(indice, nueva) })
                        }
                        AccionesFilaOrdenable("fila", indice, filas.lastIndex, mover = { desde, hacia ->
                            acciones.moverFilaDelegacion(desde, hacia)
                            abierta = hacia
                        }) {
                            acciones.cambiarDelegacion(filas.toMutableList().apply { removeAt(indice) })
                            abierta = null
                        }
                    }
                }
            }
        }
    }
}

private val agentes = listOf("Agente de lectura", "Agente de apoyo", "Agente ejecutor")

@Composable
private fun CamposFilaDelegacion(
    fila: FilaDelegacion,
    quienes: List<Pair<String, String>>,
    modelos: List<Modelo>,
    cambiar: (FilaDelegacion) -> Unit,
) {
    var quienLibre by rememberSaveable { mutableStateOf<String?>(null) }
    var modeloLibre by rememberSaveable { mutableStateOf<String?>(null) }
    val quien = quienes.find { it.first == fila.quien && quienLibre != fila.quien }
    val modelo = modelos.find { it.id == fila.modelo && modeloLibre != fila.modelo }
    CampoTexto("Situación", fila.situacion) { cambiar(fila.copy(situacion = it)) }
    Desplegable<String?>("Quién", quien?.second ?: "Otro…", quienes + (null to "Otro…")) { elegido ->
        quienLibre = if (elegido == null) fila.quien else null
        if (elegido != null) cambiar(fila.copy(quien = elegido))
    }
    if (quien == null) CampoTexto("Quién (otro)", fila.quien) {
        quienLibre = it
        cambiar(fila.copy(quien = it))
    }
    Desplegable<String?>("Modelo", modelo?.nombre ?: "Otro…", modelos.map { it.id to it.nombre } + (null to "Otro…")) { id ->
        val niveles = modelos.find { it.id == id }?.razonamientos
        val razonamiento = if (niveles == null || fila.razonamiento.isEmpty() || fila.razonamiento in niveles) {
            fila.razonamiento
        } else niveles.firstOrNull().orEmpty()
        modeloLibre = if (id == null) fila.modelo else null
        if (id != null) cambiar(fila.copy(modelo = id, razonamiento = razonamiento))
    }
    if (modelo == null) {
        CampoTexto("Modelo (otro)", fila.modelo) {
            modeloLibre = it
            cambiar(fila.copy(modelo = it))
        }
        CampoTexto("Razonamiento", fila.razonamiento) { cambiar(fila.copy(razonamiento = it)) }
    } else {
        val etiqueta = when (fila.razonamiento) {
            "" -> "Sin especificar"
            in modelo.razonamientos -> fila.razonamiento
            else -> "${fila.razonamiento} (no disponible)"
        }
        Desplegable("Razonamiento", etiqueta, listOf("" to "Sin especificar") + modelo.razonamientos.map { it to it }) {
            cambiar(fila.copy(razonamiento = it))
        }
    }
    CampoTexto("Nota", fila.nota) { cambiar(fila.copy(nota = it)) }
}


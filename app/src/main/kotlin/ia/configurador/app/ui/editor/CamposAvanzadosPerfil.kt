package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.motor.modelo.Modelo
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.LugarAviso

@Composable
internal fun CamposAvanzadosPerfil(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    revisionAvanzado: Int,
    enfoque: EnfoqueAviso?,
) {
    val variables = LugarAviso.Campo("variables")
    val prioridades = LugarAviso.Campo("prioridades")
    val delegacion = LugarAviso.Campo("delegacion")
    val (expandida, cambiarExpansion) = recordarExpansionAvanzada(
        estado.modoAvanzado, revisionAvanzado,
        forzar = enfoque?.takeIf { it.lugar in listOf(variables, prioridades, delegacion) }?.numero,
    )
    SeccionAvanzada(
        titulo = "Ajustes del perfil",
        descripcion = "Edita las variables y el texto que se incorpora al archivo de reglas.",
        cantidad = 3,
        activas = listOf(perfil.variables.isNotEmpty(), perfil.prioridades.isNotEmpty(), perfil.delegacion.isNotEmpty())
            .count { it },
        expandida = expandida,
        onCambioExpandida = cambiarExpansion,
    ) {
        EncabezadoCampo("Variables", enfoque, variables)
        perfil.variables.forEach { (clave, valor) ->
            key(clave) {
                CampoTexto("Valor de «$clave»", valor) { acciones.cambiarVariables(perfil.variables + (clave to it)) }
                TextButton(onClick = { acciones.cambiarVariables(perfil.variables - clave) }) { Text("Quitar «$clave»") }
            }
        }
        var clave by rememberSaveable { mutableStateOf("") }
        var valor by rememberSaveable { mutableStateOf("") }
        CampoTexto("Nombre de la variable", clave) { clave = it }
        CampoTexto("Valor", valor) { valor = it }
        TextButton(enabled = clave.isNotBlank() && clave.trim() !in perfil.variables, onClick = {
            acciones.cambiarVariables(perfil.variables + (clave.trim() to valor))
            clave = ""
            valor = ""
        }) { Text("Agregar variable") }

        HorizontalDivider()
        EncabezadoCampo("Prioridades", enfoque, prioridades)
        if (perfil.prioridades.isEmpty()) {
            OutlinedButton(onClick = acciones.cargarPrioridadesCatalogo) { Text("Empezar con el orden del catálogo") }
        }
        perfil.prioridades.forEachIndexed { indice, texto ->
            CampoTexto("Prioridad ${indice + 1}", texto) {
                acciones.cambiarPrioridades(perfil.prioridades.toMutableList().apply { set(indice, it) })
            }
            AccionesFilaOrdenable("prioridad", indice, perfil.prioridades.lastIndex, acciones.moverPrioridad) {
                acciones.cambiarPrioridades(perfil.prioridades.toMutableList().apply { removeAt(indice) })
            }
        }
        TextButton(onClick = { acciones.cambiarPrioridades(perfil.prioridades + "") }) { Text("Agregar prioridad") }

        HorizontalDivider()
        EncabezadoCampo("Qué se delega y a quién", enfoque, delegacion)
        FlowRow {
            TextButton(onClick = { acciones.cambiarDelegacion(perfil.delegacion + FilaDelegacion("", "director")) }) {
                Text("Agregar fila")
            }
            if (estado.delegacionSugerida.isNotEmpty()) {
                TextButton(onClick = acciones.cargarDelegacionSugerida) { Text("Cargar la tabla sugerida") }
            }
        }
        val herramientas = estado.catalogo.herramientas.filter { herramienta ->
            perfil.herramientas.any { it.id == herramienta.id }
        }
        val quienes = listOf("director" to "Director") + herramientas.map { it.id to it.nombre } +
            agentes.map { it to it }
        val modelosIa = estado.catalogo.ias.find { it.destino == perfil.destinoPrincipal }?.modelos.orEmpty()
        perfil.delegacion.forEachIndexed { indice, fila ->
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fila ${indice + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                AccionesFilaOrdenable("fila", indice, perfil.delegacion.lastIndex, acciones.moverFilaDelegacion) {
                    acciones.cambiarDelegacion(perfil.delegacion.toMutableList().apply { removeAt(indice) })
                }
            }
            val modelos = when (fila.quien) {
                "director", in agentes -> modelosIa
                else -> herramientas.find { it.id == fila.quien }?.modelos.orEmpty()
            }
            CamposFilaDelegacion(fila, quienes, modelos) { nueva ->
                acciones.cambiarDelegacion(perfil.delegacion.toMutableList().apply { set(indice, nueva) })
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

@Composable
private fun AccionesFilaOrdenable(
    tipo: String,
    indice: Int,
    ultimo: Int,
    mover: (Int, Int) -> Unit,
    quitar: () -> Unit,
) {
    val nombre = "$tipo ${indice + 1}"
    Row {
        IconButton(onClick = { mover(indice, indice - 1) }, enabled = indice > 0, modifier = Modifier.size(Espacio.toqueMinimo)) {
            Icon(Icons.Filled.ArrowUpward, contentDescription = "Subir $nombre")
        }
        IconButton(onClick = { mover(indice, indice + 1) }, enabled = indice < ultimo, modifier = Modifier.size(Espacio.toqueMinimo)) {
            Icon(Icons.Filled.ArrowDownward, contentDescription = "Bajar $nombre")
        }
        IconButton(onClick = quitar, modifier = Modifier.size(Espacio.toqueMinimo)) {
            Icon(Icons.Outlined.Delete, contentDescription = "Quitar $nombre")
        }
    }
}

@Composable
private fun EncabezadoCampo(titulo: String, enfoque: EnfoqueAviso?, lugar: LugarAviso) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.enfocarAviso(enfoque, lugar))
}

@Composable
private fun CampoTexto(etiqueta: String, valor: String, cambiar: (String) -> Unit) {
    OutlinedTextField(valor, cambiar, label = { Text(etiqueta) }, modifier = Modifier.fillMaxWidth())
}

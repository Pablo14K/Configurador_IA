package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.FilaPlegable
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.LugarAviso

@Composable
internal fun OrdenPrioridades(perfil: Perfil, acciones: AccionesEditor, enfoque: EnfoqueAviso?) {
    val lugar = LugarAviso.Campo("prioridades")
    var abierta by rememberSaveable { mutableStateOf(perfil.prioridades.isNotEmpty()) }
    LaunchedEffect(enfoque) { if (enfoque?.lugar == lugar) abierta = true }
    FilaPlegable(
        titulo = "Ordenar a mano", expandida = abierta, onCambio = { abierta = it },
        resumen = "Si dos instrucciones chocan, la IA sigue este orden de arriba hacia abajo. Si lo dejas vacío, se usa el orden elegido arriba.",
        modifier = Modifier.enfocarAviso(enfoque, lugar),
    ) {
        if (perfil.prioridades.none(String::isNotBlank)) {
            OutlinedButton(onClick = acciones.cargarPrioridadesCatalogo, modifier = Modifier.heightIn(min = Espacio.toqueMinimo)) {
                Text("Empezar con el orden sugerido")
            }
        }
        perfil.prioridades.forEachIndexed { indice, texto ->
            CampoTexto("Prioridad ${indice + 1}", texto) {
                acciones.cambiarPrioridades(perfil.prioridades.toMutableList().apply { set(indice, it) })
            }
            AccionesFilaOrdenable("prioridad", indice, perfil.prioridades.lastIndex, acciones.moverPrioridad) {
                acciones.cambiarPrioridades(perfil.prioridades.toMutableList().apply { removeAt(indice) })
            }
        }
        TextButton(
            onClick = { acciones.cambiarPrioridades(perfil.prioridades + "") },
            modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
        ) { Text("Agregar prioridad") }
    }
}

@Composable
internal fun AccionesFilaOrdenable(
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
internal fun CampoTexto(etiqueta: String, valor: String, cambiar: (String) -> Unit) {
    OutlinedTextField(valor, cambiar, label = { Text(etiqueta) }, modifier = Modifier.fillMaxWidth())
}

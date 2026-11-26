package ia.configurador.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import ia.configurador.app.ui.componentes.Espacio

@Composable
internal fun TituloPantalla(titulo: String) {
    Text(titulo, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun Interruptor(texto: String, activo: Boolean, onCambio: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.heightIn(min = Espacio.toqueMinimo)
            .toggleable(value = activo, role = Role.Switch, onValueChange = onCambio),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        Text(texto, Modifier.weight(1f))
        Switch(checked = activo, onCheckedChange = null)
    }
}

@Composable
internal fun Casilla(texto: String, activa: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)
            .toggleable(value = activa, role = Role.Checkbox, onValueChange = onCambio),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        Checkbox(checked = activa, onCheckedChange = null)
        Text(texto)
    }
}

@Composable
internal fun <T> Desplegable(
    titulo: String,
    seleccion: String,
    opciones: List<Pair<T, String>>,
    onSeleccionar: (T) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { abierto = true },
            enabled = opciones.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)
                .semantics { stateDescription = if (abierto) "Desplegado" else "Plegado" },
        ) {
            Text("$titulo · $seleccion", Modifier.weight(1f))
            Icon(Icons.Filled.ExpandMore, contentDescription = "Mostrar opciones de $titulo")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { (valor, texto) ->
                DropdownMenuItem(text = { Text(texto) }, onClick = {
                    abierto = false
                    onSeleccionar(valor)
                })
            }
        }
    }
}

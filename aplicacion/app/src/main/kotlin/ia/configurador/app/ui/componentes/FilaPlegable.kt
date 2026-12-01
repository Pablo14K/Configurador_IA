package ia.configurador.app.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

@Composable
internal fun FilaPlegable(
    titulo: String,
    expandida: Boolean,
    onCambio: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    resumen: String? = null,
    icono: ImageVector? = null,
    descripcion: String = "",
    insignia: (@Composable () -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = Formas.campo,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            val accion = if (expandida) "Plegar" else "Desplegar"
            Row(
                Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)
                    .clickable(role = Role.Button, onClickLabel = accion) { onCambio(!expandida) }
                    .semantics { stateDescription = if (expandida) "Desplegado" else "Plegado" }
                    .padding(Espacio.sm),
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icono != null) {
                    Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f)) {
                    Text(titulo, style = MaterialTheme.typography.titleSmall)
                    if (descripcion.isNotBlank()) {
                        Text(descripcion, style = MaterialTheme.typography.bodySmall)
                    }
                    if (resumen != null) {
                        Text(resumen, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (insignia != null) {
                        Column(Modifier.padding(top = Espacio.xs)) { insignia() }
                    }
                }
                Icon(Icons.Filled.ExpandMore, contentDescription = "$accion $titulo",
                    modifier = Modifier.rotate(if (expandida) 180f else 0f))
            }
            if (expandida) {
                HorizontalDivider()
                Column(Modifier.padding(Espacio.sm), verticalArrangement = Arrangement.spacedBy(Espacio.sm), content = contenido)
            }
        }
    }
}

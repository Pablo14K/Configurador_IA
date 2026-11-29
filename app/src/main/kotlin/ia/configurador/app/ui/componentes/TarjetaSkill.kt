package ia.configurador.app.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ia.configurador.motor.modelo.SkillCatalogada

/** Tarjeta del catálogo (pedido del usuario): título, descripción y «Categoría: …». Lo demás va en el aviso de descarga. */
@Composable
internal fun TarjetaSkill(
    skill: SkillCatalogada,
    categoria: String,
    compacta: Boolean,
    acciones: @Composable () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = Formas.tarjeta) {
        Column(
            Modifier.padding(if (compacta) Espacio.sm else Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            Text(skill.titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(skill.descripcion, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                Text("Categoría:", style = MaterialTheme.typography.labelLarge)
                Surface(shape = Formas.chip, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        categoria, Modifier.padding(horizontal = Espacio.sm, vertical = Espacio.xs),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            acciones()
        }
    }
}

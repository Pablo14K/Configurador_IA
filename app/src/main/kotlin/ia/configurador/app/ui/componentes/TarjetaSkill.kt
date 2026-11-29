package ia.configurador.app.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ia.configurador.motor.modelo.SkillCatalogada

@Composable
internal fun TarjetaSkill(
    skill: SkillCatalogada,
    categoria: String,
    ia: String?,
    compacta: Boolean,
    acciones: @Composable () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = Formas.tarjeta) {
        Column(
            Modifier.padding(if (compacta) Espacio.sm else Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            Text(skill.titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text("Repositorio: ${skill.nombreRepositorio}", style = MaterialTheme.typography.labelLarge)
            Text(
                skill.repositorio.substringBefore('/'),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(skill.descripcion, style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                Surface(shape = Formas.chip, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        categoria, Modifier.padding(horizontal = Espacio.sm, vertical = Espacio.xs),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(skill.licencia, Modifier.padding(vertical = Espacio.xs), style = MaterialTheme.typography.labelMedium)
                if (ia != null) Text(ia, Modifier.padding(vertical = Espacio.xs), style = MaterialTheme.typography.labelMedium)
            }
            if (skill.traeScripts) {
                Text("Trae scripts: revísalos", color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.labelLarge)
            }
            acciones()
        }
    }
}

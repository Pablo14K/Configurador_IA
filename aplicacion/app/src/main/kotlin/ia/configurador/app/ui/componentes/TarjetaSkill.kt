package ia.configurador.app.ui.componentes

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import ia.configurador.app.datos.cantidadCorta
import ia.configurador.app.datos.cantidadCompleta
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material.icons.outlined.Download
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ia.configurador.motor.modelo.SkillCatalogada

internal val SkillCatalogada.nombreFuente: String
    get() = when (fuente) {
        "gitlab" -> "GitLab"
        "codeberg" -> "Codeberg"
        "huggingface" -> "Hugging Face"
        else -> "GitHub"
    }

/**
 * Tarjeta del catálogo (pedido del usuario): título con la estrella de favoritos, descripción y «Categoría: …».
 * Lo demás va en el aviso de descarga.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TarjetaSkill(
    skill: SkillCatalogada,
    categoria: String,
    compacta: Boolean,
    favorita: Boolean = false,
    alternarFavorita: (() -> Unit)? = null,
    acciones: @Composable () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = Formas.tarjeta) {
        Column(
            Modifier.padding(if (compacta) Espacio.sm else Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    skill.titulo, Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (alternarFavorita != null) {
                    IconToggleButton(checked = favorita, onCheckedChange = { alternarFavorita() }) {
                        Icon(
                            if (favorita) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (favorita) "Quitar de favoritos" else "Agregar a favoritos",
                            tint = if (favorita) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text(skill.descripcion, style = MaterialTheme.typography.bodyMedium)
            // Si no entra todo en una línea, los números bajan juntos a la siguiente (nunca se cortan).
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Categoría:", style = MaterialTheme.typography.labelLarge)
                Surface(shape = Formas.chip, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        categoria, Modifier.padding(horizontal = Espacio.sm, vertical = Espacio.xs),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                MetricasSkill(skill)
            }
            acciones()
        }
    }
}

/** Estrellas del repositorio y descargas (pedido del usuario, 01/12/2026); lo que no se midió no se muestra. */
@Composable
private fun MetricasSkill(skill: SkillCatalogada) {
    val estrellas = skill.estrellas
    val descargas = skill.descargas
    if (estrellas == null && descargas == null) return
    val lectura = listOfNotNull(
        estrellas?.let { "${cantidadCompleta(it)} estrellas del repositorio" },
        descargas?.let { "${cantidadCompleta(it)} descargas" },
    ).joinToString(", ")
    Row(
        Modifier.clearAndSetSemantics { contentDescription = lectura },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
    ) {
        val estilo = MaterialTheme.typography.labelMedium
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        if (estrellas != null) {
            Icon(Icons.Outlined.StarBorder, contentDescription = null, Modifier.size(16.dp), tint = color)
            Text(cantidadCorta(estrellas), style = estilo, color = color, maxLines = 1, softWrap = false)
        }
        if (descargas != null) {
            Icon(Icons.Outlined.Download, contentDescription = null,
                Modifier.padding(start = if (estrellas != null) Espacio.xs else 0.dp).size(16.dp), tint = color)
            Text(cantidadCorta(descargas), style = estilo, color = color, maxLines = 1, softWrap = false)
        }
    }
}

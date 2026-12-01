package ia.configurador.app.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import ia.configurador.app.datos.FiltroSkills
import ia.configurador.app.datos.OrdenSkills
import ia.configurador.app.datos.PASOS_DESCARGAS
import ia.configurador.app.datos.PASOS_ESTRELLAS
import ia.configurador.app.datos.cantidadCompleta
import ia.configurador.app.datos.cantidadCorta
import ia.configurador.motor.modelo.CategoriaSkill
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Hoja «Filtros» del catálogo de skills (pedido del usuario, 01/12/2026): orden (por defecto «Recomendadas»), categorías,
 * mínimos de estrellas y descargas y sólo favoritas. Cada cambio se aplica enseguida con [alCambiar].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaFiltrosSkills(
    filtro: FiltroSkills,
    categorias: List<CategoriaSkill>,
    cantidadPorCategoria: Map<String, Int>,
    cantidadFavoritas: Int,
    resultados: Int,
    metricasAl: String?,
    alCambiar: (FiltroSkills) -> Unit,
    alCerrar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ContenidoFiltrosSkills(
            filtro, categorias, cantidadPorCategoria, cantidadFavoritas, resultados, metricasAl, alCambiar, alCerrar,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContenidoFiltrosSkills(
    filtro: FiltroSkills,
    categorias: List<CategoriaSkill>,
    cantidadPorCategoria: Map<String, Int>,
    cantidadFavoritas: Int,
    resultados: Int,
    metricasAl: String?,
    alCambiar: (FiltroSkills) -> Unit,
    alCerrar: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacio.lg)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Filtros", Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = { alCambiar(FiltroSkills()) }, enabled = filtro != FiltroSkills()) { Text("Restablecer") }
        }

        Seccion("Ordenar por")
        Column(Modifier.selectableGroup()) {
            for (orden in OrdenSkills.entries) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Espacio.toqueMinimo)
                        .selectable(filtro.orden == orden, role = Role.RadioButton) { alCambiar(filtro.copy(orden = orden)) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = filtro.orden == orden, onClick = null)
                    Column(Modifier.padding(start = Espacio.sm)) {
                        Text(orden.etiqueta + if (orden == OrdenSkills.RECOMENDADAS) " (por defecto)" else "",
                            style = MaterialTheme.typography.bodyLarge)
                        if (filtro.orden == orden) {
                            Text(orden.explicacion, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        HorizontalDivider()

        Seccion("Categorías")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
            FilterChip(
                selected = filtro.categorias.isEmpty(),
                onClick = { alCambiar(filtro.copy(categorias = emptySet())) },
                label = { Text("Todas") },
            )
            for (categoria in categorias) {
                val elegida = categoria.id in filtro.categorias
                FilterChip(
                    selected = elegida,
                    onClick = {
                        val nuevas = if (elegida) filtro.categorias - categoria.id else filtro.categorias + categoria.id
                        alCambiar(filtro.copy(categorias = nuevas))
                    },
                    label = { Text("${categoria.titulo} (${cantidadPorCategoria[categoria.id] ?: 0})") },
                )
            }
        }
        HorizontalDivider()

        DeslizadorMinimo(
            titulo = "Estrellas del repositorio",
            ayuda = "Personas que marcaron con una estrella el repositorio donde está la skill.",
            unidad = "estrellas",
            pasos = PASOS_ESTRELLAS,
            valor = filtro.minEstrellas,
            alCambiar = { alCambiar(filtro.copy(minEstrellas = it)) },
        )
        DeslizadorMinimo(
            titulo = "Descargas",
            ayuda = "Instalaciones registradas por skills.sh. Con un mínimo, quedan fuera las skills sin ese dato.",
            unidad = "descargas",
            pasos = PASOS_DESCARGAS,
            valor = filtro.minDescargas,
            alCambiar = { alCambiar(filtro.copy(minDescargas = it)) },
        )
        HorizontalDivider()

        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Espacio.toqueMinimo)
                .toggleable(filtro.soloFavoritas, role = Role.Switch) { alCambiar(filtro.copy(soloFavoritas = it)) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Star, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize),
                tint = MaterialTheme.colorScheme.primary)
            Text("Sólo favoritas ($cantidadFavoritas)", Modifier.weight(1f).padding(start = Espacio.sm),
                style = MaterialTheme.typography.bodyLarge)
            Switch(checked = filtro.soloFavoritas, onCheckedChange = null)
        }

        Text(
            textoFuente(metricasAl),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = alCerrar, Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)) {
            Text(if (resultados == 1) "Ver 1 skill" else "Ver $resultados skills")
        }
        Spacer(Modifier.size(Espacio.sm))
    }
}

@Composable
private fun Seccion(titulo: String) {
    Text(titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

/** Deslizador por pasos; durante el arrastre sólo cambia la etiqueta y al soltar se aplica el valor. */
@Composable
private fun DeslizadorMinimo(
    titulo: String,
    ayuda: String,
    unidad: String,
    pasos: List<Long>,
    valor: Long,
    alCambiar: (Long) -> Unit,
) {
    val indiceGuardado = pasos.indexOfLast { it <= valor }.coerceAtLeast(0)
    var posicion by remember(indiceGuardado) { mutableFloatStateOf(indiceGuardado.toFloat()) }
    val elegido = pasos[posicion.roundToInt().coerceIn(pasos.indices)]
    val texto = if (elegido == 0L) "Cualquier cantidad" else "Al menos ${cantidadCorta(elegido)}"
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(texto, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = posicion,
            onValueChange = { posicion = it },
            onValueChangeFinished = { alCambiar(pasos[posicion.roundToInt().coerceIn(pasos.indices)]) },
            valueRange = 0f..pasos.lastIndex.toFloat(),
            steps = (pasos.size - 2).coerceAtLeast(0),
            modifier = Modifier.semantics {
                contentDescription = "Mínimo de $unidad"
                stateDescription = if (elegido == 0L) "Cualquier cantidad" else "Al menos ${cantidadCompleta(elegido)} $unidad"
            },
        )
        Text(ayuda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun textoFuente(metricasAl: String?): String {
    val fecha = metricasAl?.let { runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("dd/MM/uuuu")) }.getOrNull() }
    val cuando = if (fecha != null) " al $fecha" else ""
    return "Estrellas de GitHub, GitLab, Codeberg y Hugging Face y descargas de skills.sh$cuando. Se actualizan al " +
        "deslizar la lista hacia abajo. Ningún sitio publica notas de 1 a 5: las estrellas son la cantidad de personas que " +
        "marcaron el repositorio."
}

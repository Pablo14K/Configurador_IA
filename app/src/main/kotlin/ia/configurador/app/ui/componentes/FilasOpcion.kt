package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.estado.alternarSugerenciaTexto
import ia.configurador.app.estado.tieneSugerencia
import ia.configurador.app.ui.tema.TemaConfigurador

/** Nivel de fuerza con el que se redacta una regla en la guía generada. */
enum class NivelObligacion(val etiqueta: String, val resumen: String) {
    SIEMPRE("Siempre", "Se aplica como regla fija"),
    PREFERENTEMENTE("Preferentemente", "Salvo que exista un motivo claro"),
    SI_CONVIENE("Si conviene", "Cuando aporte valor al caso"),
}

/** Valor elegible para opciones de selección única o múltiple. */
data class ValorOpcionUi(
    val id: String,
    val titulo: String,
    val ayuda: String = "",
)

/** Fila con interruptor (activada / desactivada). */
@Composable
fun FilaInterruptor(
    titulo: String,
    ayuda: String,
    activada: Boolean,
    onCambio: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    esAvanzada: Boolean = false,
    mostrarObligacion: Boolean = false,
    obligacion: NivelObligacion = NivelObligacion.SIEMPRE,
    onCambioObligacion: (NivelObligacion) -> Unit = {},
    habilitada: Boolean = true,
) {
    ContenedorFilaOpcion(
        titulo = titulo,
        ayuda = ayuda,
        esAvanzada = esAvanzada,
        mostrarObligacion = mostrarObligacion,
        obligacion = obligacion,
        onCambioObligacion = onCambioObligacion,
        habilitada = habilitada,
        modifier = modifier,
        modificadorCabecera = Modifier
            .clip(Formas.campo)
            .toggleable(
                value = activada,
                enabled = habilitada,
                role = Role.Switch,
                onValueChange = onCambio,
            ),
        controlCabecera = {
            Switch(
                checked = activada,
                onCheckedChange = null,
                enabled = habilitada,
                modifier = Modifier.semantics {
                    contentDescription = if (activada) {
                        "$titulo activada"
                    } else {
                        "$titulo desactivada"
                    }
                },
            )
        },
    )
}

/**
 * Fila de elección única. Muestra botones segmentados cuando hay 2 o 3 opciones cortas
 * y una lista con botones de radio en los demás casos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilaUnica(
    titulo: String,
    ayuda: String,
    valores: List<ValorOpcionUi>,
    seleccionadoId: String?,
    onSeleccionar: (String) -> Unit,
    modifier: Modifier = Modifier,
    esAvanzada: Boolean = false,
    mostrarObligacion: Boolean = false,
    obligacion: NivelObligacion = NivelObligacion.SIEMPRE,
    onCambioObligacion: (NivelObligacion) -> Unit = {},
    habilitada: Boolean = true,
) {
    val usarSegmentados = valores.size in 2..3 &&
        valores.all { it.titulo.length <= 14 } &&
        valores.sumOf { it.titulo.length } <= 34

    ContenedorFilaOpcion(
        titulo = titulo,
        ayuda = ayuda,
        esAvanzada = esAvanzada,
        mostrarObligacion = mostrarObligacion,
        obligacion = obligacion,
        onCambioObligacion = onCambioObligacion,
        habilitada = habilitada,
        modifier = modifier,
    ) {
        if (usarSegmentados) {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    valores.forEachIndexed { indice, valor ->
                        SegmentedButton(
                            selected = valor.id == seleccionadoId,
                            onClick = { onSeleccionar(valor.id) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = indice,
                                count = valores.size,
                            ),
                            enabled = habilitada,
                            label = {
                                Text(
                                    text = valor.titulo,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
                val ayudaSeleccionada = valores
                    .firstOrNull { it.id == seleccionadoId }
                    ?.ayuda
                    .orEmpty()
                if (ayudaSeleccionada.isNotBlank()) {
                    Text(
                        text = ayudaSeleccionada,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                valores.forEach { valor ->
                    val seleccionado = valor.id == seleccionadoId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Espacio.toqueMinimo)
                            .clip(Formas.campo)
                            .selectable(
                                selected = seleccionado,
                                enabled = habilitada,
                                role = Role.RadioButton,
                                onClick = { onSeleccionar(valor.id) },
                            )
                            .padding(horizontal = Espacio.sm, vertical = Espacio.xs),
                        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = seleccionado,
                            onClick = null,
                            enabled = habilitada,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = valor.titulo,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (seleccionado) FontWeight.Medium else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (valor.ayuda.isNotBlank()) {
                                Text(
                                    text = valor.ayuda,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fila de elección múltiple mediante chips que bajan de renglón según el ancho. */
@Composable
fun FilaMultiple(
    titulo: String,
    ayuda: String,
    valores: List<ValorOpcionUi>,
    seleccionadosIds: List<String>,
    onCambio: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    esAvanzada: Boolean = false,
    mostrarObligacion: Boolean = false,
    obligacion: NivelObligacion = NivelObligacion.SIEMPRE,
    onCambioObligacion: (NivelObligacion) -> Unit = {},
    habilitada: Boolean = true,
) {
    ContenedorFilaOpcion(
        titulo = titulo,
        ayuda = ayuda,
        esAvanzada = esAvanzada,
        mostrarObligacion = mostrarObligacion,
        obligacion = obligacion,
        onCambioObligacion = onCambioObligacion,
        habilitada = habilitada,
        modifier = modifier,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            valores.forEach { valor ->
                val seleccionado = valor.id in seleccionadosIds
                FilterChip(
                    selected = seleccionado,
                    onClick = {
                        val actualizados = if (seleccionado) {
                            seleccionadosIds - valor.id
                        } else {
                            seleccionadosIds + valor.id
                        }
                        onCambio(actualizados)
                    },
                    enabled = habilitada,
                    label = { Text(valor.titulo) },
                    leadingIcon = if (seleccionado) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

/** Fila numérica con botones − y +, límites mínimo/máximo y unidad opcional. */
@Composable
fun FilaNumero(
    titulo: String,
    ayuda: String,
    valor: Int,
    minimo: Int,
    maximo: Int,
    onCambio: (Int) -> Unit,
    modifier: Modifier = Modifier,
    unidad: String = "",
    paso: Int = 1,
    esAvanzada: Boolean = false,
    mostrarObligacion: Boolean = false,
    obligacion: NivelObligacion = NivelObligacion.SIEMPRE,
    onCambioObligacion: (NivelObligacion) -> Unit = {},
    habilitada: Boolean = true,
) {
    val incremento = paso.coerceAtLeast(1)

    ContenedorFilaOpcion(
        titulo = titulo,
        ayuda = ayuda,
        esAvanzada = esAvanzada,
        mostrarObligacion = mostrarObligacion,
        obligacion = obligacion,
        onCambioObligacion = onCambioObligacion,
        habilitada = habilitada,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = { onCambio((valor - incremento).coerceAtLeast(minimo)) },
                    enabled = habilitada && valor > minimo,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Disminuir $titulo",
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = Espacio.sm),
                ) {
                    Text(
                        text = if (unidad.isNotBlank()) "$valor $unidad" else valor.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                FilledTonalIconButton(
                    onClick = { onCambio((valor + incremento).coerceAtMost(maximo)) },
                    enabled = habilitada && valor < maximo,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Aumentar $titulo",
                    )
                }
            }

            Text(
                text = "Rango permitido: $minimo a $maximo" +
                    if (unidad.isNotBlank()) " $unidad" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Fila de entrada de texto libre con el ejemplo como texto de guía. */
@Composable
fun FilaTexto(
    titulo: String,
    ayuda: String,
    valor: String,
    ejemplo: String,
    onCambio: (String) -> Unit,
    modifier: Modifier = Modifier,
    unaLinea: Boolean = false,
    esAvanzada: Boolean = false,
    mostrarObligacion: Boolean = false,
    obligacion: NivelObligacion = NivelObligacion.SIEMPRE,
    onCambioObligacion: (NivelObligacion) -> Unit = {},
    habilitada: Boolean = true,
    sugerencias: List<String> = emptyList(),
    onAlternarSugerencia: (String) -> Unit = { onCambio(alternarSugerenciaTexto(valor, it)) },
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
        if (esAvanzada) Text("Avanzada", style = MaterialTheme.typography.labelSmall)
        CampoOpcionTexto(titulo, ayuda, valor, ejemplo, sugerencias, onCambio, onAlternarSugerencia, unaLinea, habilitada)
        if (mostrarObligacion) SelectorObligacion(obligacion, habilitada, onCambioObligacion)
    }
}

@Composable
internal fun CampoOpcionTexto(
    titulo: String,
    ayuda: String,
    texto: String,
    ejemplo: String,
    sugerencias: List<String>,
    onCambio: (String) -> Unit,
    onAlternarSugerencia: (String) -> Unit,
    unaLinea: Boolean = false,
    habilitada: Boolean = true,
) {
    Text(
        titulo,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.clearAndSetSemantics {},
    )
    OutlinedTextField(
        value = texto,
        onValueChange = onCambio,
        enabled = habilitada,
        singleLine = unaLinea,
        maxLines = if (unaLinea) 1 else 4,
        shape = Formas.campo,
        placeholder = if (ejemplo.isNotBlank()) { { Text(ejemplo) } } else null,
        supportingText = if (ayuda.isNotBlank()) { { Text(ayuda) } } else null,
        trailingIcon = if (texto.isNotEmpty() && habilitada) {
            {
                IconButton(onClick = { onCambio("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Limpiar campo $titulo")
                }
            }
        } else null,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = titulo },
    )
    if (sugerencias.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            for (sugerencia in sugerencias) {
                val elegida = tieneSugerencia(texto, sugerencia)
                FilterChip(
                    selected = elegida,
                    onClick = { onAlternarSugerencia(sugerencia) },
                    label = { Text(sugerencia) },
                    leadingIcon = if (elegida) { { Icon(Icons.Filled.Check, contentDescription = null) } } else null,
                    enabled = habilitada,
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                )
            }
        }
    }
}

@Composable
private fun ContenedorFilaOpcion(
    titulo: String,
    ayuda: String,
    esAvanzada: Boolean,
    mostrarObligacion: Boolean,
    obligacion: NivelObligacion,
    onCambioObligacion: (NivelObligacion) -> Unit,
    habilitada: Boolean,
    modifier: Modifier = Modifier,
    modificadorCabecera: Modifier = Modifier,
    controlCabecera: (@Composable () -> Unit)? = null,
    cuerpo: (@Composable () -> Unit)? = null,
) {
    var ayudaVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Espacio.toqueMinimo),
            horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(modificadorCabecera)
                    .padding(vertical = Espacio.xs),
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = if (habilitada) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                    )
                    if (esAvanzada) {
                        Surface(
                            shape = Formas.pildora,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "Avanzada",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(
                                    horizontal = Espacio.sm,
                                    vertical = 2.dp,
                                ),
                            )
                        }
                    }
                }

                if (controlCabecera != null) {
                    controlCabecera()
                }
            }

            if (ayuda.isNotBlank()) {
                IconButton(onClick = { ayudaVisible = !ayudaVisible }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = if (ayudaVisible) {
                            "Ocultar ayuda sobre $titulo"
                        } else {
                            "¿Qué hace esto? Ayuda sobre $titulo"
                        },
                        tint = if (ayudaVisible) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = ayudaVisible && ayuda.isNotBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                shape = Formas.campo,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Espacio.sm),
                    horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                    )
                    Text(
                        text = ayuda,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (cuerpo != null) {
            cuerpo()
        }

        if (mostrarObligacion) {
            SelectorObligacion(
                obligacion = obligacion,
                habilitada = habilitada,
                onCambioObligacion = onCambioObligacion,
            )
        }
    }
}

@Composable
private fun SelectorObligacion(
    obligacion: NivelObligacion,
    habilitada: Boolean,
    onCambioObligacion: (NivelObligacion) -> Unit,
) {
    var menuAbierto by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .heightIn(min = Espacio.toqueMinimo)
                .clip(Formas.pildora)
                .clickable(
                    enabled = habilitada,
                    role = Role.Button,
                    onClickLabel = "Cambiar obligación de la regla",
                    onClick = { menuAbierto = true },
                )
                .padding(vertical = Espacio.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Text(
                text = "Obligación:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = Formas.pildora,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = Espacio.sm,
                        end = Espacio.xs,
                        top = Espacio.xs,
                        bottom = Espacio.xs,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    Text(
                        text = obligacion.etiqueta,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuAbierto,
            onDismissRequest = { menuAbierto = false },
        ) {
            NivelObligacion.entries.forEach { nivel ->
                val seleccionado = nivel == obligacion
                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = nivel.etiqueta,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Text(
                                text = nivel.resumen,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    trailingIcon = if (seleccionado) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Seleccionado",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        menuAbierto = false
                        onCambioObligacion(nivel)
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaFilasOpcion() {
    TemaConfigurador(colorDinamico = false) {
        var revisionActiva by remember { mutableStateOf(true) }
        var obligacionRevision by remember { mutableStateOf(NivelObligacion.SIEMPRE) }
        var estiloComunicacion by remember { mutableStateOf("silencioso") }
        var cuandoPreguntar by remember { mutableStateOf("bloqueante") }
        var noSeDelega by remember { mutableStateOf(listOf("diseno", "delicado")) }
        var umbralTokens by remember { mutableIntStateOf(200) }
        var archivosPrivados by remember { mutableStateOf("") }

        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.md),
            ) {
                FilaInterruptor(
                    titulo = "Revisión adversarial obligatoria",
                    ayuda = "Exige revisar el diff completo en busca de errores antes de entregar.",
                    activada = revisionActiva,
                    onCambio = { revisionActiva = it },
                    mostrarObligacion = true,
                    obligacion = obligacionRevision,
                    onCambioObligacion = { obligacionRevision = it },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaUnica(
                    titulo = "Estilo de comunicación",
                    ayuda = "Define si la IA trabaja en silencio o narra sus avances.",
                    valores = listOf(
                        ValorOpcionUi("silencioso", "Silencioso", "Solo avisa al esperar herramientas."),
                        ValorOpcionUi("resumido", "Resumido"),
                        ValorOpcionUi("narrado", "Narrado"),
                    ),
                    seleccionadoId = estiloComunicacion,
                    onSeleccionar = { estiloComunicacion = it },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaUnica(
                    titulo = "Cuándo preguntar antes de actuar",
                    ayuda = "Controla el nivel de autonomía cuando aparece una duda.",
                    valores = listOf(
                        ValorOpcionUi(
                            id = "siempre",
                            titulo = "Ante cualquier duda relevante",
                            ayuda = "Frena y consulta antes de elegir entre dos caminos.",
                        ),
                        ValorOpcionUi(
                            id = "bloqueante",
                            titulo = "Solo si la duda es bloqueante",
                            ayuda = "Decide lo menor e informa al final.",
                        ),
                    ),
                    seleccionadoId = cuandoPreguntar,
                    onSeleccionar = { cuandoPreguntar = it },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaMultiple(
                    titulo = "Lo que no se delega nunca",
                    ayuda = "Estas tareas permanecen siempre bajo control del director.",
                    valores = listOf(
                        ValorOpcionUi("diseno", "Diseño"),
                        ValorOpcionUi("delicado", "Lo delicado"),
                        ValorOpcionUi("diffs", "Leer diffs"),
                        ValorOpcionUi("commit", "Commit y entrega"),
                    ),
                    seleccionadosIds = noSeDelega,
                    onCambio = { noSeDelega = it },
                    esAvanzada = true,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaNumero(
                    titulo = "Umbral de aviso de contexto",
                    ayuda = "Avisa antes de gastar cuando el contexto supera este tamaño.",
                    valor = umbralTokens,
                    minimo = 50,
                    maximo = 500,
                    paso = 25,
                    unidad = "mil tokens",
                    onCambio = { umbralTokens = it },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaTexto(
                    titulo = "Archivos que no se leen",
                    ayuda = "Lista rutas o patrones que la IA debe evitar abrir.",
                    valor = archivosPrivados,
                    ejemplo = ".env, secretos.env, volcados de la base",
                    onCambio = { archivosPrivados = it },
                )
            }
        }
    }
}

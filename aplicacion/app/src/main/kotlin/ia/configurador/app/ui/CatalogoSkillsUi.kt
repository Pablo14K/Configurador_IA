package ia.configurador.app.ui

import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ExperimentalMaterial3Api
import ia.configurador.app.ui.componentes.HojaFiltrosSkills
import ia.configurador.app.datos.filtrarSkills
import ia.configurador.app.datos.FiltroSkills
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import ia.configurador.app.datos.CatalogoSkillsActivo
import ia.configurador.app.datos.FalloDescargaSkill
import ia.configurador.app.datos.RedSkills
import ia.configurador.app.datos.buscarSkills
import ia.configurador.app.datos.CatalogoSinMemoria
import ia.configurador.app.datos.SinListaDeSkills
import ia.configurador.app.datos.catalogoSkillsConIndice
import ia.configurador.app.datos.descargarSkill
import ia.configurador.app.ui.componentes.BarraDesplazamientoRapido
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.EstadoVacio
import ia.configurador.app.ui.componentes.TarjetaSkill
import ia.configurador.app.ui.componentes.nombreFuente
import ia.configurador.app.ui.efectos.BarraCargaViva
import ia.configurador.app.ui.efectos.IndicadorCarga
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.SkillCatalogada
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

@Composable
internal fun recordarCarpetaCatalogoSkills(): File {
    val archivos = LocalContext.current.filesDir
    return remember(archivos) { File(archivos, "catalogo-skills") }
}

@Composable
internal fun recordarCatalogoSkillsActivo(carpeta: File, revision: Int): State<Result<CatalogoSkillsActivo>?> =
    produceState(null, carpeta, revision) {
        // El índice de búsqueda se arma acá, fuera del hilo de la pantalla: con muchas skills, la lista abre sin trabarse.
        value = withContext(Dispatchers.IO) { catalogoSkillsConIndice(carpeta) }
    }

@Composable
internal fun recordarCatalogoSkills(): State<Result<CatalogoSkills>?> {
    val activo = recordarCatalogoSkillsActivo(recordarCarpetaCatalogoSkills(), 0)
    return remember(activo) { derivedStateOf { activo.value?.map { it.catalogo } } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListaSkills(
    catalogo: Result<CatalogoSkills>?,
    modifier: Modifier = Modifier,
    compacta: Boolean = false,
    resumen: (@Composable () -> Unit)? = null,
    /** Con esto, deslizar la lista hacia abajo desde arriba la actualiza (pedido del usuario, 01/12/2026). */
    actualizando: Boolean = false,
    alActualizar: (() -> Unit)? = null,
    acciones: @Composable (SkillCatalogada) -> Unit,
) {
    var consulta by rememberSaveable { mutableStateOf("") }
    // Filtro de la sesión (vive en AjustesViewModel, no se guarda en el teléfono); sin proveedor, queda en esta pantalla.
    val preferenciaFiltro = LocalFiltroSkills.current
    var filtro by remember(preferenciaFiltro.filtro) { mutableStateOf(preferenciaFiltro.filtro) }
    val cambiarFiltro: (FiltroSkills) -> Unit = { nuevo ->
        filtro = nuevo
        preferenciaFiltro.cambiar(nuevo)
    }
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    val favoritas = LocalFavoritasSkills.current
    val foco = LocalFocusManager.current
    val datos = catalogo?.getOrNull()
    val cantidades = remember(datos) { datos?.skills.orEmpty().groupingBy { it.categoria }.eachCount() }
    val categorias = remember(datos) { datos?.categorias.orEmpty().associate { it.id to it.titulo } }
    val coincidencias = remember(datos, consulta, filtro, favoritas.ids) {
        datos?.filtrarSkills(consulta, filtro, favoritas.ids).orEmpty()
    }

    val estadoLista = rememberLazyListState()
    val estadoTirar = rememberPullToRefreshState()
    // Barra lateral de desplazamiento rápido (pedido del usuario), con la categoría de la skill a la vista.
    PullToRefreshBox(
        isRefreshing = actualizando,
        onRefresh = { alActualizar?.invoke() },
        // Para TalkBack y teclado, que no pueden hacer el gesto: la misma acción en el menú de acciones.
        modifier = if (alActualizar != null) modifier.semantics {
            customActions = listOf(CustomAccessibilityAction("Actualizar la lista") { alActualizar(); true })
        } else modifier,
        state = estadoTirar,
        enabled = alActualizar != null,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = estadoTirar,
                isRefreshing = actualizando,
                modifier = Modifier.align(Alignment.TopCenter).semantics {
                    if (actualizando) {
                        contentDescription = "Actualizando la lista de skills"
                        liveRegion = LiveRegionMode.Polite
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                color = MaterialTheme.colorScheme.primary,
            )
        },
    ) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = estadoLista,
        contentPadding = PaddingValues(horizontal = Espacio.md, vertical = Espacio.sm),
        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        item {
            Text(
                if (compacta) "Catálogo de skills" else "Skills de terceros",
                Modifier.semantics { heading() },
                style = if (compacta) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (datos != null) {
            if (resumen != null) item { resumen() }
            item {
                OutlinedTextField(
                    consulta, { consulta = it }, Modifier.fillMaxWidth(),
                    label = { Text("Buscar skills") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (consulta.isEmpty()) null else {
                        {
                            IconButton(onClick = { consulta = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                )
            }
            item {
                // Un solo botón «Filtros» en lugar de los chips (pedido del usuario, 01/12/2026).
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${if (coincidencias.size == 1) "1 skill" else "${coincidencias.size} skills"} · ${filtro.orden.etiqueta}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BadgedBox(badge = { if (filtro.activos > 0) Badge { Text("${filtro.activos}") } }) {
                        FilledTonalButton(
                            onClick = { mostrarFiltros = true },
                            modifier = Modifier.semantics {
                                if (filtro.activos > 0) stateDescription = "${filtro.activos} cambiados"
                            },
                        ) {
                            Icon(Icons.Outlined.FilterList, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
                            Spacer(Modifier.width(Espacio.sm))
                            Text("Filtros")
                        }
                    }
                }
            }
            if (coincidencias.isEmpty()) item {
                when {
                    filtro.soloFavoritas && favoritas.ids.none { id -> datos.skills.any { it.id == id } } && consulta.isBlank() ->
                        EstadoVacio(Icons.Outlined.StarBorder, "Aún no tienes favoritos",
                            "Toca la estrella de una skill para guardarla aquí.",
                            textoAccion = "Quitar filtros", onAccion = { cambiarFiltro(filtro.copy(soloFavoritas = false)) })
                    filtro.recortan -> EstadoVacio(Icons.Outlined.FilterList, "Ninguna skill cumple los filtros",
                        "Prueba otra búsqueda o afloja los filtros.",
                        textoAccion = "Quitar filtros",
                        onAccion = { cambiarFiltro(FiltroSkills(orden = filtro.orden)) })
                    else -> EstadoVacio(Icons.Outlined.Search, "No se encontraron skills", "Prueba otra búsqueda.")
                }
            }
            items(coincidencias, key = { it.id }) { skill ->
                TarjetaSkill(
                    skill, categorias.getValue(skill.categoria), compacta,
                    favorita = skill.id in favoritas.ids, alternarFavorita = { favoritas.alternar(skill.id) },
                ) { acciones(skill) }
            }
        } else if (catalogo == null) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    IndicadorCarga()
                    Text("Cargando el catálogo")
                }
            }
        } else {
            item {
                val error = catalogo.exceptionOrNull()
                if (error is SinListaDeSkills) {
                    // La app no trae la lista adentro (pedido del usuario, 06/12/2026): se baja del repositorio al deslizar.
                    EstadoVacio(Icons.Outlined.CloudDownload, "Todavía no hay lista de skills",
                        if (alActualizar != null) "Desliza la lista hacia abajo para traerla del repositorio de la app. Necesita Internet."
                        else "Abre la pestaña Skills y desliza la lista hacia abajo para traerla del repositorio de la app.")
                } else if (error is CatalogoSinMemoria) {
                    EstadoVacio(Icons.Outlined.Extension, "El catálogo no entra en la memoria",
                        "Este teléfono no tiene memoria libre suficiente para abrir la lista. Cierra otras apps y vuelve a abrir esta.")
                } else {
                    EstadoVacio(Icons.Outlined.Extension, "No se pudo abrir el catálogo",
                        "La lista guardada no se pudo leer. Vuelve a traerla deslizando hacia abajo la lista de la pestaña Skills.")
                }
            }
        }
    }
    if (mostrarFiltros && datos != null) {
        HojaFiltrosSkills(
            filtro = filtro,
            categorias = datos.categorias,
            cantidadPorCategoria = cantidades,
            cantidadFavoritas = datos.skills.count { it.id in favoritas.ids },
            resultados = coincidencias.size,
            metricasAl = datos.metricasAl,
            alCambiar = cambiarFiltro,
            alCerrar = { mostrarFiltros = false },
        )
    }
    BarraDesplazamientoRapido(
        estadoLista, Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        etiqueta = { indice ->
            val encabezados = if (resumen == null) 3 else 4
            coincidencias.getOrNull(indice - encabezados)?.let { categorias[it.categoria] }
        },
    )
    }
}

internal data class ProgresoSkill(val titulo: String, val descargados: Int, val total: Int)

internal class CargaSkill(private val red: RedSkills) {
    var progreso by mutableStateOf<ProgresoSkill?>(null)
        private set
    private var tarea: Job? = null

    suspend fun bajar(skill: SkillCatalogada): LecturaSkills {
        if (tarea != null) throw FalloDescargaSkill("Ya hay una descarga en curso. Espera a que termine y vuelve a intentarlo.")
        val trabajo = currentCoroutineContext().job
        tarea = trabajo
        return try {
            descargarSkill(red, skill) { actual, total -> progreso = ProgresoSkill(skill.titulo, actual, total) }
                .also { trabajo.ensureActive() }
        } finally {
            tarea = null
            progreso = null
        }
    }

    fun cancelar() {
        tarea?.cancel()
    }
}

@Composable
internal fun ProgresoDescargaSkill(carga: CargaSkill, alCancelar: () -> Unit) {
    val progreso = carga.progreso ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Espacio.md, vertical = Espacio.sm)) {
            Text(
                if (progreso.descargados == progreso.total) "Verificando «${progreso.titulo}»…"
                else "Descargando «${progreso.titulo}» (${progreso.descargados} de ${progreso.total} archivos)",
                style = MaterialTheme.typography.bodyMedium,
            )
            BarraCargaViva(
                progreso = progreso.descargados.toFloat() / progreso.total.coerceAtLeast(1),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = {
                carga.cancelar()
                alCancelar()
            }, modifier = Modifier.align(Alignment.End)) {
                Text("Cancelar descarga")
            }
        }
    }
}

@Composable
internal fun MensajeCatalogoSkill(mensaje: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(mensaje, Modifier.fillMaxWidth().padding(Espacio.md).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium)
    }
}

/** Skills favoritas (se guardan con los ajustes): la estrella de cada tarjeta llama a [alternar]. */
internal data class FavoritasSkills(val ids: Set<String> = emptySet(), val alternar: (String) -> Unit = {})

internal val LocalFavoritasSkills = compositionLocalOf { FavoritasSkills() }

/** Filtro del catálogo de esta sesión; [cambiar] lo reemplaza. */
internal data class PreferenciaFiltroSkills(val filtro: FiltroSkills = FiltroSkills(), val cambiar: (FiltroSkills) -> Unit = {})

internal val LocalFiltroSkills = compositionLocalOf { PreferenciaFiltroSkills() }

/** Preferencia «Avisar que se necesita Internet» (Ajustes); la casilla «No volver a mostrar» llama a [ocultar]. */
internal data class PreferenciaAvisoSkills(val mostrar: Boolean = true, val ocultar: () -> Unit = {})

internal val LocalAvisoSkills = compositionLocalOf { PreferenciaAvisoSkills() }

private data class PedidoDescarga(
    val texto: String,
    val accion: String,
    val traeScripts: Boolean = false,
    val evadeDeteccion: Boolean = false,
    val seguir: () -> Unit,
)

/**
 * Antes de bajar una skill: avisa que hace falta Internet (con «No volver a mostrar») y, si trae scripts, que hay que
 * revisarlos. Devuelve la función que pide permiso y, al aceptar, sigue con la descarga.
 */
@Composable
internal fun recordarAvisoDescargaSkill(): (SkillCatalogada, Boolean, () -> Unit) -> Unit {
    val pedir = recordarAvisoDescarga()
    return remember(pedir) {
        { skill, agregar, seguir ->
            val archivos = skill.archivos.size
            val accion = if (agregar) "Agregar" else "Descargar"
            val texto = "Para ${accion.lowercase()} «${skill.titulo}», la app se conecta a ${skill.nombreFuente}, baja " +
                (if (archivos == 1) "su archivo" else "sus $archivos archivos") +
                " (${tamanoLegible(skill.archivos.sumOf { it.tam })}) y comprueba que " +
                (if (archivos == 1) "sea el mismo que se revisó." else "sean los mismos que se revisaron.")
            pedir(PedidoDescarga(texto, accion, skill.traeScripts, skill.evadeDeteccion, seguir))
        }
    }
}

@Composable
internal fun recordarAvisoDescargaSkill(texto: String, accion: String): (() -> Unit) -> Unit {
    val pedir = recordarAvisoDescarga()
    return remember(pedir, texto, accion) { { seguir -> pedir(PedidoDescarga(texto, accion, seguir = seguir)) } }
}

@Composable
private fun recordarAvisoDescarga(): (PedidoDescarga) -> Unit {
    val preferencia = LocalAvisoSkills.current
    var pendiente by remember { mutableStateOf<PedidoDescarga?>(null) }
    pendiente?.let { pedido ->
        DialogoAvisoDescarga(pedido, preferencia.mostrar, cancelar = { pendiente = null }) { noMostrar ->
            pendiente = null
            if (noMostrar) preferencia.ocultar()
            pedido.seguir()
        }
    }
    return remember(preferencia) {
        { pedido ->
            if (preferencia.mostrar || pedido.traeScripts) pendiente = pedido else pedido.seguir()
        }
    }
}

@Composable
private fun DialogoAvisoDescarga(
    pedido: PedidoDescarga,
    avisoInternet: Boolean,
    cancelar: () -> Unit,
    seguir: (noMostrar: Boolean) -> Unit,
) {
    var noMostrar by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = cancelar,
        icon = { Icon(if (avisoInternet) Icons.Outlined.Wifi else Icons.Outlined.Code, contentDescription = null) },
        title = { Text(if (avisoInternet) "Se necesita Internet" else "Esta skill trae scripts") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                if (avisoInternet) Text(pedido.texto)
                if (pedido.evadeDeteccion) Text(
                    "Busca que el texto no parezca escrito por IA. Aunque exista una skill para esto, no sirve como " +
                        "garantía: los detectores pueden seguir marcándolo.",
                )
                if (pedido.traeScripts) Text(
                    "Trae scripts: revísalos antes de usarla.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.labelLarge,
                )
                if (avisoInternet) Row(
                    Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)
                        .toggleable(noMostrar, role = Role.Checkbox) { noMostrar = it },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                ) {
                    Checkbox(noMostrar, onCheckedChange = null)
                    Text("No volver a mostrar")
                }
            }
        },
        confirmButton = { TextButton(onClick = { seguir(noMostrar) }) { Text(pedido.accion) } },
        dismissButton = { TextButton(onClick = cancelar) { Text("Cancelar") } },
    )
}

/** Sin conexión: explica que no se puede seguir con la descarga y ofrece reintentar. */
@Composable
internal fun DialogoSinConexion(titulo: String, reintentar: () -> Unit, cerrar: () -> Unit) =
    DialogoSinConexionConTexto(
        "No se puede seguir con la descarga de «$titulo» porque el teléfono no tiene conexión.",
        reintentar, cerrar,
    )

@Composable
internal fun DialogoSinConexionConTexto(explicacion: String, reintentar: () -> Unit, cerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = cerrar,
        icon = { Icon(Icons.Outlined.WifiOff, contentDescription = null) },
        title = { Text("Sin conexión a Internet") },
        text = {
            Text(
                "$explicacion " +
                    "Conéctate a una red Wi-Fi o a los datos móviles y vuelve a intentarlo.",
            )
        },
        confirmButton = { TextButton(onClick = reintentar) { Text("Reintentar") } },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cerrar") } },
    )
}

internal fun tamanoLegible(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.forLanguageTag("es"), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "${(bytes + 1023) / 1024} KB"
    else -> "$bytes bytes"
}

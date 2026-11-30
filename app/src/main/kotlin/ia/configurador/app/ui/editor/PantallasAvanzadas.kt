package ia.configurador.app.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.TarjetaAviso
import ia.configurador.app.ui.efectos.IndicadorCarga
import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ListaSecciones(
    estado: EstadoEditor,
    perfil: Perfil,
    editar: (String) -> Unit,
    volverAlGenerado: (String) -> Unit,
    volver: () -> Unit,
) {
    val titulos = titulosSecciones(estado, perfil)
    BackHandler(onBack = volver)
    Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground, topBar = { BarraPantallaAvanzada("Editar secciones", volver) }) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            if (titulos.isEmpty()) Text("El destino principal no tiene secciones para editar.")
            for ((id, titulo) in titulos) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                        Text(titulo, style = MaterialTheme.typography.titleMedium)
                        val editada = id in perfil.ediciones
                        if (editada) Text("Editada a mano", color = MaterialTheme.colorScheme.primary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                            TextButton(onClick = { editar(id) }, enabled = !estado.calculando) { Text("Editar") }
                            if (editada) TextButton(onClick = { volverAlGenerado(id) }) { Text("Volver al generado") }
                        }
                    }
                }
            }
        }
    }
}

internal fun titulosSecciones(estado: EstadoEditor, perfil: Perfil): Map<String, String> = buildMap {
    estado.resuelta?.secciones.orEmpty().forEach { put(it.seccion.id, it.seccion.titulo) }
    for (id in perfil.ediciones.keys) {
        if (id !in this) put(id, estado.catalogo.secciones.find { it.id == id }?.titulo ?: id)
    }
}

@Composable
internal fun EditarSeccion(
    id: String,
    titulo: String,
    acciones: AccionesEditor,
    volver: () -> Unit,
) {
    var borrador by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var errorCarga by remember(id) { mutableStateOf(false) }
    var aviso by remember(id) { mutableStateOf<Aviso?>(null) }
    LaunchedEffect(id) {
        if (borrador == null) {
            try {
                borrador = acciones.textoSeccion(id)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                errorCarga = true
            }
        }
    }
    EditorTextoCompleto(
        titulo = titulo, etiqueta = "Texto de la sección", texto = borrador, volver = volver,
        cambiar = {
            borrador = it
            aviso = null
        },
        avisos = listOfNotNull(aviso), errorCarga = errorCarga, etiquetaAplicar = "Guardar",
        aplicar = { texto ->
            val rechazo = acciones.guardarEdicion(id, texto)
            aviso = rechazo
            rechazo == null
        },
    )
}

@Composable
internal fun EditarJson(
    perfil: Perfil,
    avisos: List<Aviso>,
    acciones: AccionesEditor,
    mensajes: SnackbarHostState,
    volver: () -> Unit,
) {
    var texto by rememberSaveable(perfil.id) { mutableStateOf(Motor.perfilAJson(perfil)) }
    EditorTextoCompleto(
        titulo = "JSON del perfil", etiqueta = "JSON", texto = texto, volver = volver,
        cambiar = {
            texto = it
            acciones.limpiarAvisosJson()
        },
        avisos = avisos, etiquetaAplicar = "Aplicar",
        aplicar = acciones.aplicarJson, monoespaciado = true,
        copiar = { acciones.copiar("perfil.configia.json", texto) }, mensajes = mensajes,
    )
}

@Composable
private fun EditorTextoCompleto(
    titulo: String,
    etiqueta: String,
    texto: String?,
    volver: () -> Unit,
    cambiar: (String) -> Unit,
    avisos: List<Aviso>,
    etiquetaAplicar: String,
    aplicar: suspend (String) -> Boolean,
    errorCarga: Boolean = false,
    monoespaciado: Boolean = false,
    copiar: (() -> Unit)? = null,
    mensajes: SnackbarHostState? = null,
) {
    var aplicando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val foco = LocalFocusManager.current
    BackHandler { if (!aplicando) volver() }
    Scaffold(
        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize().imePadding(),
        snackbarHost = { if (mensajes != null) SnackbarHost(mensajes) },
        topBar = { BarraPantallaAvanzada(titulo, volver, !aplicando, copiar) },
        bottomBar = {
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = Espacio.md, vertical = Espacio.xs),
                horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = {
                        foco.clearFocus()
                        aplicando = true
                        alcance.launch {
                            try {
                                if (texto != null && aplicar(texto)) volver()
                            } finally {
                                aplicando = false
                            }
                        }
                    },
                    enabled = texto != null && !aplicando,
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) { Text(etiquetaAplicar) }
            }
        },
    ) { relleno ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(relleno).padding(horizontal = Espacio.md)) {
            val alto = (maxHeight - Espacio.md).coerceAtLeast(180.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                when {
                    errorCarga -> BannerAviso("Vuelve a la lista e intenta abrir la sección otra vez.",
                        titulo = "No se pudo cargar el texto generado")
                    texto == null -> IndicadorCarga()
                    else -> OutlinedTextField(
                        texto, cambiar, label = { Text(etiqueta) }, enabled = !aplicando,
                        textStyle = MaterialTheme.typography.bodyMedium.let {
                            if (monoespaciado) it.copy(fontFamily = FontFamily.Monospace) else it
                        },
                        modifier = Modifier.fillMaxWidth().height(if (avisos.isEmpty()) alto else alto.coerceAtMost(280.dp)),
                    )
                }
                if (avisos.isNotEmpty()) {
                    val traerAviso = remember { BringIntoViewRequester() }
                    Column(
                        Modifier.bringIntoViewRequester(traerAviso),
                        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                    ) {
                        avisos.forEach { TarjetaAviso(it) }
                    }
                    LaunchedEffect(avisos) { traerAviso.bringIntoView() }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraPantallaAvanzada(
    titulo: String,
    volver: () -> Unit,
    habilitada: Boolean = true,
    copiar: (() -> Unit)? = null,
) {
    TopAppBar(
        title = { Text(titulo) },
        navigationIcon = {
            IconButton(onClick = volver, enabled = habilitada) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        },
        actions = {
            if (copiar != null) IconButton(onClick = copiar) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar JSON")
            }
        },
    )
}

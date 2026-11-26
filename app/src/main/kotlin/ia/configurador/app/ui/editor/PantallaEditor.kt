package ia.configurador.app.ui.editor

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.datos.guardarZip
import ia.configurador.app.datos.prepararZipCompartido
import ia.configurador.app.estado.EditorViewModel
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.estado.nombreArchivoZip
import ia.configurador.app.ui.Interruptor
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.BarraPasos
import ia.configurador.app.ui.componentes.ChipContadorAvisos
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.pasosAsistentePredeterminados
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun PantallaEditor(viewModel: EditorViewModel, onSalir: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val mensajes = remember { SnackbarHostState() }
    var exportando by remember { mutableStateOf(false) }
    var saliendo by remember { mutableStateOf(false) }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    fun salir() {
        if (saliendo) return
        saliendo = true
        alcance.launch {
            viewModel.guardarAhora()?.join()
            if (viewModel.estado.value.errorGuardado == null) onSalir()
            else {
                saliendo = false
                confirmarSalida = true
            }
        }
    }

    BackHandler { salir() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.guardarAhora() }

    val crearDocumento = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        alcance.launch {
            exportando = true
            val mensaje = try {
                val archivos = viewModel.estado.first { !it.calculando }.exportacion?.archivos.orEmpty()
                check(archivos.isNotEmpty())
                guardarZip(contexto.contentResolver, uri, archivos)
                "ZIP guardado."
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                "No se pudo guardar el ZIP."
            } finally {
                exportando = false
            }
            mensajes.showSnackbar(mensaje)
        }
    }

    ContenidoEditor(
        estado,
        AccionesEditor(
            salir = ::salir, irAlPaso = viewModel::irAlPaso, deshacer = viewModel::deshacer,
            rehacer = viewModel::rehacer, cambiarModoAvanzado = viewModel::cambiarModoAvanzado,
            cambiarNombre = viewModel::cambiarNombre, cambiarDescripcion = viewModel::cambiarDescripcion,
            elegirIa = viewModel::elegirIa, alternarDestinoExtra = viewModel::alternarDestinoExtra,
            alternarObjetivo = viewModel::alternarObjetivo, cambiarOpcion = viewModel::cambiarOpcion,
            cambiarObligacion = viewModel::cambiarObligacion, resolverConflicto = viewModel::resolverConflicto,
            activarReferencia = viewModel::activarReferencia, descartarSugerencia = viewModel::descartarSugerencia,
            agregarRegla = viewModel::agregarRegla, editarRegla = viewModel::editarRegla, borrarRegla = viewModel::borrarRegla,
            alternarHerramienta = viewModel::alternarHerramienta, cambiarInstalacion = viewModel::cambiarInstalacion,
            cambiarModoHerramienta = viewModel::cambiarModoHerramienta, cambiarModeloFijo = viewModel::cambiarModeloFijo,
            cambiarRazonamientoFijo = viewModel::cambiarRazonamientoFijo, cambiarModeloUso = viewModel::cambiarModeloUso,
            cambiarRazonamientoUso = viewModel::cambiarRazonamientoUso,
            cambiarFormatoInstalador = viewModel::cambiarFormatoInstalador,
            cambiarIncluirPerfil = viewModel::cambiarIncluirPerfil, cambiarIncluirPorques = viewModel::cambiarIncluirPorques,
            cambiarNombreZip = viewModel::cambiarNombreZip, alternarArchivo = viewModel::alternarArchivo,
            copiar = { ruta, texto ->
                val mensaje = try {
                    val portapapeles = checkNotNull(contexto.getSystemService(ClipboardManager::class.java))
                    val dato = ClipData.newPlainText(ruta, texto)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        dato.description.extras = PersistableBundle().apply {
                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                        }
                    }
                    portapapeles.setPrimaryClip(dato)
                    "Archivo copiado."
                } catch (_: Exception) {
                    "No se pudo copiar."
                }
                alcance.launch { mensajes.showSnackbar(mensaje) }
            },
            guardarZip = {
                val actual = viewModel.estado.value
                val perfil = actual.perfil
                if (perfil != null && perfil.nombre.isNotBlank() && !actual.calculando &&
                    !actual.exportacion?.archivos.isNullOrEmpty() && !exportando
                ) {
                    try {
                        crearDocumento.launch(perfil.nombreArchivoZip())
                    } catch (_: Exception) {
                        alcance.launch { mensajes.showSnackbar("No se pudo abrir el selector de archivos.") }
                    }
                }
            },
            compartirZip = {
                val actual = viewModel.estado.value
                val nombre = actual.perfil?.takeIf { it.nombre.isNotBlank() }?.nombreArchivoZip()
                val archivos = actual.exportacion?.archivos.orEmpty()
                if (nombre != null && archivos.isNotEmpty() && !actual.calculando && !exportando) {
                    exportando = true
                    alcance.launch {
                        val mensaje = try {
                            val zip = prepararZipCompartido(contexto.cacheDir, nombre, archivos)
                            val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", zip)
                            val envio = Intent(Intent.ACTION_SEND).apply {
                                type = "application/zip"
                                clipData = ClipData.newRawUri(nombre, uri)
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            contexto.startActivity(Intent.createChooser(envio, "Compartir configuración"))
                            "ZIP listo para compartir."
                        } catch (cancelacion: CancellationException) {
                            throw cancelacion
                        } catch (_: Exception) {
                            "No se pudo compartir el ZIP."
                        } finally {
                            exportando = false
                        }
                        mensajes.showSnackbar(mensaje)
                    }
                }
            },
            reintentarGuardado = { viewModel.guardarAhora() },
        ),
        mensajes = mensajes, exportando = exportando,
    )
    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("No se pudieron guardar los cambios") },
            text = { Text("Si sales, es posible que se pierdan tus últimas ediciones.") },
            confirmButton = { TextButton(onClick = onSalir) { Text("Salir") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Seguir editando") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContenidoEditor(
    estado: EstadoEditor,
    acciones: AccionesEditor,
    mensajes: SnackbarHostState = remember { SnackbarHostState() },
    exportando: Boolean = false,
) {
    var hojaAvisos by rememberSaveable { mutableStateOf(false) }
    var referenciaPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var revisionAvanzado by rememberSaveable { mutableIntStateOf(0) }
    val pasos = rememberSaveableStateHolder()
    val perfil = estado.perfil
    val activarReferencia: (String) -> Unit = { referencia ->
        val opcion = estado.catalogo.opcionDeReferencia(referencia)
        if (opcion != null && requiereTexto(opcion)) referenciaPendiente = referencia
        else acciones.activarReferencia(referencia, null)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        snackbarHost = { SnackbarHost(mensajes) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(perfil?.nombre?.ifBlank { "Nueva configuración" } ?: "Configuración",
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        IconButton(onClick = acciones.salir) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Salir del editor")
                        }
                    },
                    actions = {
                        IconButton(onClick = acciones.deshacer, enabled = estado.puedeDeshacer) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer")
                        }
                        IconButton(onClick = acciones.rehacer, enabled = estado.puedeRehacer) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Rehacer")
                        }
                    },
                )
                if (perfil != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Espacio.md),
                        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Interruptor("Avanzado", estado.modoAvanzado, { activar ->
                            revisionAvanzado++
                            acciones.cambiarModoAvanzado(activar)
                        }, Modifier.weight(1f))
                        ChipContadorAvisos(
                            cantidadConflictos = estado.resuelta?.conflictos.orEmpty().size,
                            cantidadAvisos = estado.resuelta?.faltantes.orEmpty().size +
                                estado.sugerencias.size + estado.exportacion?.avisos.orEmpty().size,
                            onClick = { hojaAvisos = true },
                        )
                        TextButton(onClick = { acciones.irAlPaso(4) }) { Text("Vista previa") }
                    }
                    BarraPasos(pasosAsistentePredeterminados((0 until estado.paso).toSet()), estado.paso, acciones.irAlPaso)
                    HorizontalDivider()
                }
            }
        },
        bottomBar = {
            if (perfil != null) {
                Column {
                    HorizontalDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Espacio.md, vertical = Espacio.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = {
                            if (estado.paso == 0) acciones.salir() else acciones.irAlPaso(estado.paso - 1)
                        }) { Text("Atrás") }
                        Button(onClick = {
                            if (estado.paso == 5) acciones.salir() else acciones.irAlPaso(estado.paso + 1)
                        }) { Text(if (estado.paso == 5) "Listo" else "Siguiente") }
                    }
                }
            }
        },
    ) { relleno ->
        Column(Modifier.fillMaxSize().padding(relleno)) {
            when {
                estado.errorCarga != null -> BannerAviso(estado.errorCarga, Modifier.padding(Espacio.md))
                perfil == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> {
                    estado.errorGuardado?.let {
                        BannerAviso(it, Modifier.padding(Espacio.sm), textoAccion = "Reintentar", onAccion = acciones.reintentarGuardado)
                    }
                    estado.errorCalculo?.let { BannerAviso(it, Modifier.padding(Espacio.sm)) }
                    if (estado.calculando && estado.paso >= 4) LinearProgressIndicator(Modifier.fillMaxWidth())
                    pasos.SaveableStateProvider(estado.paso) {
                        if (estado.paso == 4) {
                            PasoVistaPrevia(estado, acciones, Modifier.weight(1f))
                        } else {
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Espacio.md),
                                verticalArrangement = Arrangement.spacedBy(Espacio.md),
                            ) {
                                when (estado.paso) {
                                    0 -> PasoIa(estado, perfil, acciones, revisionAvanzado)
                                    1 -> PasoObjetivo(estado, perfil, acciones)
                                    2 -> PasoModulos(estado, perfil, acciones, revisionAvanzado, activarReferencia)
                                    3 -> PasoHerramientas(estado, perfil, acciones, revisionAvanzado)
                                    5 -> PasoExportar(estado, perfil, acciones, revisionAvanzado, exportando)
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (hojaAvisos) {
        HojaAvisos(estado, acciones, activarReferencia = {
            if (estado.catalogo.opcionDeReferencia(it)?.let(::requiereTexto) == true) hojaAvisos = false
            activarReferencia(it)
        }, onCerrar = { hojaAvisos = false })
    }
    referenciaPendiente?.let { referencia ->
        estado.catalogo.opcionDeReferencia(referencia)?.let { opcion ->
            DialogoActivarTexto(opcion, onCerrar = { referenciaPendiente = null }, onActivar = {
                acciones.activarReferencia(referencia, it)
                referenciaPendiente = null
            })
        }
    }
}

@Composable
internal fun recordarExpansionAvanzada(
    modoAvanzado: Boolean,
    revisionAvanzado: Int,
    conAviso: Boolean = false,
): Pair<Boolean, (Boolean) -> Unit> = key(modoAvanzado, revisionAvanzado) {
    var expandida by rememberSaveable { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(conAviso) {
        // La resolución puede llegar después de que aparezca el paso.
        if (conAviso && expandida == null) expandida = true
    }
    Pair(expandida ?: (modoAvanzado || conAviso), { expandida = it })
}

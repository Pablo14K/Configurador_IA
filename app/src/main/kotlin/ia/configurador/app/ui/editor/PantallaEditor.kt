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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.datos.guardarZip
import ia.configurador.app.datos.motivoEscritura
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
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import android.content.ActivityNotFoundException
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
    var eligiendoDestino by rememberSaveable { mutableStateOf(false) }
    var saliendo by remember { mutableStateOf(false) }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }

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
        eligiendoDestino = false
        if (uri == null) {
            alcance.launch { mensajes.showSnackbar("Cancelaste el guardado del ZIP. Pulsa «Guardar .zip» para intentarlo de nuevo.") }
            return@rememberLauncherForActivityResult
        }
        alcance.launch {
            exportando = true
            val mensaje = try {
                val archivos = viewModel.estado.first { !it.calculando }.exportacion?.archivos.orEmpty()
                if (archivos.isEmpty()) "El ZIP quedó sin archivos. Incluye al menos uno en Exportar y vuelve a guardar."
                else {
                    guardarZip(contexto.contentResolver, uri, archivos)
                    "ZIP guardado."
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                motivoEscritura(error, compartiendo = false)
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
            deshacerAviso = viewModel::deshacerAviso, borrarPerfilDanado = { confirmarBorrado = true },
            cambiarVariables = viewModel::cambiarVariables, cambiarPrioridades = viewModel::cambiarPrioridades,
            cambiarDelegacion = viewModel::cambiarDelegacion, moverPrioridad = viewModel::moverPrioridad,
            moverFilaDelegacion = viewModel::moverFilaDelegacion, cargarPrioridadesCatalogo = viewModel::cargarPrioridadesCatalogo,
            cargarDelegacionSugerida = viewModel::cargarDelegacionSugerida, textoSeccion = viewModel::textoSeccion,
            guardarEdicion = viewModel::guardarEdicion, volverAlGenerado = viewModel::volverAlGenerado,
            aplicarJson = viewModel::aplicarJson, limpiarAvisosJson = viewModel::limpiarAvisosJson,
            quitarOpcion = viewModel::quitarOpcion, cambiarPorque = viewModel::cambiarPorque, cambiarNotas = viewModel::cambiarNotas,
            limpiarAvisoRegla = viewModel::limpiarAvisoRegla,
            rehacer = viewModel::rehacer, cambiarModoAvanzado = viewModel::cambiarModoAvanzado,
            cambiarNombre = viewModel::cambiarNombre, cambiarDescripcion = viewModel::cambiarDescripcion,
            elegirIa = viewModel::elegirIa, alternarDestinoExtra = viewModel::alternarDestinoExtra,
            alternarObjetivo = viewModel::alternarObjetivo, cambiarOpcion = viewModel::cambiarOpcion,
            cambiarObligacion = viewModel::cambiarObligacion, resolverConflicto = viewModel::resolverConflicto,
            activarReferencia = viewModel::activarReferencia, descartarSugerencia = viewModel::descartarSugerencia,
            agregarRegla = viewModel::agregarRegla, editarRegla = viewModel::editarRegla, borrarRegla = viewModel::borrarRegla,
            alternarHerramienta = viewModel::alternarHerramienta, cambiarInstalacion = viewModel::cambiarInstalacion,
            cambiarModoHerramienta = viewModel::cambiarModoHerramienta, cambiarModeloFijo = viewModel::cambiarModeloFijo,
            cambiarCasoUso = viewModel::cambiarCasoUso, cambiarNotaUso = viewModel::cambiarNotaUso,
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
                    "El portapapeles no aceptó el texto. Selecciónalo en la vista previa y usa «Copiar»."
                }
                alcance.launch { mensajes.showSnackbar(mensaje) }
            },
            guardarZip = {
                val actual = viewModel.estado.value
                val perfil = actual.perfil
                if (perfil != null && perfil.nombre.isNotBlank() && !actual.calculando &&
                    !actual.exportacion?.archivos.isNullOrEmpty() && !exportando && !eligiendoDestino
                ) {
                    try {
                        eligiendoDestino = true
                        crearDocumento.launch(perfil.nombreArchivoZip())
                    } catch (_: Exception) {
                        eligiendoDestino = false
                        alcance.launch {
                            mensajes.showSnackbar("Android no pudo abrir el selector de archivos. Puedes usar «Compartir» para enviar el ZIP.")
                        }
                    }
                }
            },
            compartirZip = {
                val actual = viewModel.estado.value
                val nombre = actual.perfil?.takeIf { it.nombre.isNotBlank() }?.nombreArchivoZip()
                val archivos = actual.exportacion?.archivos.orEmpty()
                if (nombre != null && archivos.isNotEmpty() && !actual.calculando && !exportando && !eligiendoDestino) {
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
                        } catch (_: ActivityNotFoundException) {
                            "No hay una app disponible para recibir el ZIP. Puedes guardarlo desde Exportar."
                        } catch (error: Exception) {
                            motivoEscritura(error, compartiendo = true)
                        } finally {
                            exportando = false
                        }
                        mensajes.showSnackbar(mensaje)
                    }
                }
            },
            reintentarGuardado = { viewModel.guardarAhora() },
        ),
        mensajes = mensajes, exportando = exportando || eligiendoDestino,
    )
    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar el perfil dañado?") },
            text = { Text("Se borrará el archivo del dispositivo. Si tienes una copia, puedes importarla desde Inicio.") },
            confirmButton = { TextButton(onClick = {
                confirmarBorrado = false
                alcance.launch { if (viewModel.borrarPerfilDanado()) onSalir() }
            }) { Text("Borrar perfil") } },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } },
        )
    }
    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("No se pudieron guardar los cambios") },
            text = { Text(estado.errorGuardado.orEmpty() + " Si sales, podrías perder tus últimas ediciones.") },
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
    var listaSecciones by rememberSaveable { mutableStateOf(false) }
    var seccionEditada by rememberSaveable { mutableStateOf<String?>(null) }
    var jsonAbierto by rememberSaveable { mutableStateOf(false) }
    var menuEditor by remember { mutableStateOf(false) }
    var filtroAvisos by rememberSaveable { mutableStateOf<String?>(null) }
    var enfoque by remember { mutableStateOf<EnfoqueAviso?>(null) }
    var numeroEnfoque by remember { mutableIntStateOf(0) }
    val avisos = estado.avisos
    val conflictos = estado.resuelta?.conflictos.orEmpty().size
    val faltantes = estado.resuelta?.faltantes.orEmpty().size
    val gravedad = when {
        conflictos > 0 || avisos.any { it.gravedad == Gravedad.ERROR } -> Gravedad.ERROR
        faltantes > 0 || avisos.any { it.gravedad == Gravedad.ADVERTENCIA } -> Gravedad.ADVERTENCIA
        avisos.isNotEmpty() || estado.sugerencias.isNotEmpty() -> Gravedad.INFORMACION
        else -> null
    }
    fun abrirAvisos(filtro: String? = null) {
        filtroAvisos = filtro
        hojaAvisos = true
    }
    val ir: (LugarAviso) -> Unit = { lugar ->
        hojaAvisos = false
        enfoque = EnfoqueAviso(lugar, ++numeroEnfoque)
        acciones.irAlPaso(lugar.pasoEditor)
        if (lugar is LugarAviso.Seccion) {
            listaSecciones = true
            seccionEditada = lugar.seccionId
        }
    }
    var referenciaPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var revisionAvanzado by rememberSaveable { mutableIntStateOf(0) }
    val pasos = rememberSaveableStateHolder()
    val perfil = estado.perfil
    if (perfil != null) {
        if (jsonAbierto) {
            EditarJson(perfil, estado.avisosJson, acciones, mensajes) {
                jsonAbierto = false
                acciones.limpiarAvisosJson()
            }
            return
        }
        if (listaSecciones) {
            val id = seccionEditada
            if (id == null) {
                pasos.SaveableStateProvider("secciones") {
                    ListaSecciones(estado, perfil, { seccionEditada = it }, acciones.volverAlGenerado) {
                        listaSecciones = false
                    }
                }
            } else {
                EditarSeccion(id, titulosSecciones(estado, perfil)[id] ?: id, acciones) { seccionEditada = null }
            }
            return
        }
    }
    val activarReferencia: (String) -> Unit = { referencia ->
        val opcion = estado.catalogo.opcionDeReferencia(referencia)
        if (opcion != null && requiereTexto(opcion)) referenciaPendiente = referencia
        else acciones.activarReferencia(referencia, null)
    }

    val aviso = estado.avisoAlMomento
    val mensajesAccion = remember { SnackbarHostState() }
    LaunchedEffect(aviso?.id) {
        if (aviso != null) {
            val resultado = mensajesAccion.showSnackbar(
                aviso.texto, actionLabel = "Deshacer", duration = SnackbarDuration.Long,
            )
            if (resultado == SnackbarResult.ActionPerformed) acciones.deshacerAviso(aviso.id)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        snackbarHost = {
            Column {
                SnackbarHost(mensajes)
                SnackbarHost(mensajesAccion) { dato ->
                    Snackbar(
                        modifier = Modifier.padding(Espacio.sm),
                        actionOnNewLine = true,
                        action = {
                            Row {
                                if (aviso?.verCambios == true) TextButton(onClick = {
                                    dato.dismiss()
                                    abrirAvisos("")
                                }) { Text("Ver", color = MaterialTheme.colorScheme.inversePrimary) }
                                TextButton(onClick = dato::performAction) {
                                    Text("Deshacer", color = MaterialTheme.colorScheme.inversePrimary)
                                }
                            }
                        },
                    ) { Text(dato.visuals.message) }
                }
            }
        },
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
                        if (perfil != null && estado.modoAvanzado) {
                            Box {
                                IconButton(onClick = { menuEditor = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones")
                                }
                                DropdownMenu(expanded = menuEditor, onDismissRequest = { menuEditor = false }) {
                                    DropdownMenuItem(text = { Text("JSON del perfil") }, onClick = {
                                        menuEditor = false
                                        jsonAbierto = true
                                    })
                                }
                            }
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
                            cantidadConflictos = conflictos,
                            cantidadAvisos = faltantes + estado.sugerencias.size + avisos.size,
                            onClick = { abrirAvisos() },
                            gravedad = gravedad,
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
                estado.errorCarga != null -> BannerAviso(
                    estado.errorCarga, Modifier.padding(Espacio.md), titulo = "No se pudo abrir el perfil",
                    textoAccion = if (estado.perfilDanado) "Borrar perfil" else "Volver",
                    onAccion = if (estado.perfilDanado) acciones.borrarPerfilDanado else acciones.salir,
                )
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
                            PasoVistaPrevia(estado, acciones, Modifier.weight(1f), enfoque, ::abrirAvisos) {
                                listaSecciones = true
                            }
                        } else {
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Espacio.md),
                                verticalArrangement = Arrangement.spacedBy(Espacio.md),
                            ) {
                                when (estado.paso) {
                                    0 -> PasoIa(estado, perfil, acciones, revisionAvanzado, enfoque)
                                    1 -> PasoObjetivo(estado, perfil, acciones)
                                    2 -> PasoModulos(estado, perfil, acciones, revisionAvanzado, activarReferencia, enfoque, ir)
                                    3 -> PasoHerramientas(estado, perfil, acciones, revisionAvanzado, enfoque)
                                    5 -> PasoExportar(estado, perfil, acciones, revisionAvanzado, exportando, enfoque)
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
        }, ir = ir, resolver = { conflicto, conservar ->
            hojaAvisos = false
            acciones.resolverConflicto(conflicto, conservar)
        }, onCerrar = { hojaAvisos = false }, filtro = filtroAvisos)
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
    forzar: Int? = null,
): Pair<Boolean, (Boolean) -> Unit> = key(modoAvanzado, revisionAvanzado) {
    var expandida by rememberSaveable { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(conAviso) {
        // La resolución puede llegar después de que aparezca el paso.
        if (conAviso && expandida == null) expandida = true
    }
    LaunchedEffect(forzar) { if (forzar != null) expandida = true }
    Pair(expandida ?: (modoAvanzado || conAviso), { expandida = it })
}


internal data class EnfoqueAviso(val lugar: LugarAviso, val numero: Int)

private val LugarAviso.pasoEditor: Int
    get() = when (this) {
        is LugarAviso.Opcion -> 2
        is LugarAviso.Seccion -> 4
        is LugarAviso.Herramienta -> 3
        is LugarAviso.Archivo -> 4
        is LugarAviso.Campo -> when (nombre) {
            "nombre", "descripcion", "destinoPrincipal", "destinosExtra" -> 0
            "nombreZip" -> 5
            else -> 2
        }
    }

@Composable
internal fun Modifier.enfocarAviso(enfoque: EnfoqueAviso?, lugar: LugarAviso): Modifier {
    val solicitado = enfoque?.takeIf { it.lugar == lugar } ?: return this
    val requester = remember { BringIntoViewRequester() }
    var colocado by remember(solicitado) { mutableStateOf(false) }
    LaunchedEffect(solicitado, colocado) {
        if (colocado) requester.bringIntoView()
    }
    return bringIntoViewRequester(requester).onGloballyPositioned { colocado = true }
}

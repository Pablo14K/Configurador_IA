package ia.configurador.app.ui.editor

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.datos.motivoEscritura
import ia.configurador.app.datos.prepararZipCompartido
import ia.configurador.app.estado.EditorViewModel
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.estado.nombreArchivoZip
import ia.configurador.app.estado.tituloReferencia
import ia.configurador.app.ui.DescargaNoDisponible
import ia.configurador.app.ui.Interruptor
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.BarraDesplazamientoRapido
import ia.configurador.app.ui.componentes.BarraPasos
import ia.configurador.app.ui.componentes.BarraPasosVertical
import ia.configurador.app.ui.componentes.ChipContadorAvisos
import ia.configurador.app.ui.componentes.EncabezadoInmersivo
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.EspacioEncabezado
import ia.configurador.app.ui.componentes.TamanoVentana
import ia.configurador.app.ui.componentes.anchoLegible
import ia.configurador.app.ui.componentes.pasosAsistentePredeterminados
import ia.configurador.app.ui.componentes.rememberEstadoEncabezadoInmersivo
import ia.configurador.app.ui.componentes.rememberTamanoVentana
import ia.configurador.app.ui.efectos.BarraCargaViva
import ia.configurador.app.ui.efectos.CambioDePaso
import ia.configurador.app.ui.efectos.IndicadorCarga
import ia.configurador.app.ui.prepararDescarga
import ia.configurador.app.ui.recordarDescargaZip
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun PantallaEditor(viewModel: EditorViewModel, onIrAInicio: () -> Unit, onSalir: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var exportando by remember { mutableStateOf(false) }
    var errorEscrituraZip by remember { mutableStateOf<String?>(null) }
    val mensajes = remember { SnackbarHostState() }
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

    val descarga = recordarDescargaZip(mensajes) {
        val actual = viewModel.estado.first { !it.calculando }
        val perfil = actual.perfil ?: throw DescargaNoDisponible("Vuelve a abrir la configuración y prueba otra vez.")
        actual.errorCalculo?.let { throw DescargaNoDisponible(it) }
        prepararDescarga(perfil, actual.exportacion)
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
            armarDelegacion = viewModel::armarDelegacion, alternarSugerenciaOpcion = viewModel::alternarSugerenciaOpcion,
            guardarEdicion = viewModel::guardarEdicion, volverAlGenerado = viewModel::volverAlGenerado,
            aplicarJson = viewModel::aplicarJson, limpiarAvisosJson = viewModel::limpiarAvisosJson,
            quitarOpcion = viewModel::quitarOpcion, cambiarPorque = viewModel::cambiarPorque, cambiarNotas = viewModel::cambiarNotas,
            limpiarAvisoRegla = viewModel::limpiarAvisoRegla,
            rehacer = viewModel::rehacer, cambiarModoAvanzado = viewModel::cambiarModoAvanzado,
            cambiarNombre = viewModel::cambiarNombre, cambiarDescripcion = viewModel::cambiarDescripcion,
            elegirIa = viewModel::elegirIa, alternarDestinoExtra = viewModel::alternarDestinoExtra,
            alternarObjetivo = viewModel::alternarObjetivo, cambiarOpcion = viewModel::cambiarOpcion,
            subirSkills = viewModel::subirSkills, agregarSkillCatalogo = viewModel::agregarSkillCatalogo,
            incluirSkill = viewModel::incluirSkill, quitarSkill = viewModel::quitarSkill,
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
            alternarArchivo = viewModel::alternarArchivo,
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
                viewModel.mostrarMensaje(mensaje)
            },
            guardarZip = {
                viewModel.estado.value.perfil?.let {
                    errorEscrituraZip = null
                    descarga.iniciar(it.id)
                }
            },
            hacerloMasTarde = {
                if (!saliendo) {
                    saliendo = true
                    alcance.launch {
                        viewModel.guardarAhora()?.join()
                        if (viewModel.estado.value.errorGuardado == null) onIrAInicio()
                        else saliendo = false
                    }
                }
            },
            compartirZip = {
                val actual = viewModel.estado.value
                val nombre = actual.perfil?.takeIf { it.nombre.isNotBlank() }?.nombreArchivoZip()
                val archivos = actual.exportacion?.archivos.orEmpty()
                if (nombre != null && archivos.isNotEmpty() && !actual.calculando && !exportando && !descarga.ocupada) {
                    errorEscrituraZip = null
                    exportando = true
                    alcance.launch {
                        try {
                            val zip = prepararZipCompartido(contexto.cacheDir, nombre, archivos)
                            val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", zip)
                            val envio = Intent(Intent.ACTION_SEND).apply {
                                type = "application/zip"
                                clipData = ClipData.newRawUri(nombre, uri)
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            contexto.startActivity(Intent.createChooser(envio, "Compartir configuración"))
                            viewModel.mostrarMensaje("ZIP listo para compartir.")
                        } catch (cancelacion: CancellationException) {
                            throw cancelacion
                        } catch (_: ActivityNotFoundException) {
                            errorEscrituraZip = "No hay una app disponible para recibir el ZIP. Puedes guardarlo con «Descargar .zip»."
                        } catch (error: Exception) {
                            errorEscrituraZip = motivoEscritura(error, compartiendo = true)
                        } finally {
                            exportando = false
                        }
                    }
                }
            },
            reintentarGuardado = { viewModel.guardarAhora() },
        ),
        mensajes = mensajes, exportando = exportando || descarga.ocupada,
        errorEscrituraZip = errorEscrituraZip, guardandoParaSalir = saliendo,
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
    errorEscrituraZip: String? = null,
    guardandoParaSalir: Boolean = false,
) {
    var cierre by rememberSaveable { mutableStateOf(false) }
    var hojaAvisos by rememberSaveable { mutableStateOf(false) }
    var listaSecciones by rememberSaveable { mutableStateOf(false) }
    var seccionEditada by rememberSaveable { mutableStateOf<String?>(null) }
    var jsonAbierto by rememberSaveable { mutableStateOf(false) }
    var menuEditor by remember { mutableStateOf(false) }
    var filtroAvisos by rememberSaveable { mutableStateOf<String?>(null) }
    var enfoque by remember { mutableStateOf<EnfoqueAviso?>(null) }
    var numeroEnfoque by rememberSaveable { mutableIntStateOf(0) }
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
    var origenPendiente by rememberSaveable { mutableStateOf("") }
    var revisionAvanzado by rememberSaveable { mutableIntStateOf(0) }
    val pasos = rememberSaveableStateHolder()
    val perfil = estado.perfil
    val aviso = estado.avisoAlMomento
    LaunchedEffect(aviso?.id) {
        if (aviso != null) {
            val resultado = mensajes.showSnackbar(
                aviso.texto,
                actionLabel = if (aviso.puedeDeshacer) "Deshacer" else null,
                duration = if (aviso.puedeDeshacer) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (resultado == SnackbarResult.ActionPerformed) acciones.deshacerAviso(aviso.id)
        }
    }
    if (perfil != null) {
        if (cierre) {
            BackHandler { if (!guardandoParaSalir) cierre = false }
            PantallaCierre(estado, perfil, acciones, mensajes, exportando, errorEscrituraZip, guardandoParaSalir) {
                cierre = false
            }
            return
        }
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
    val activarReferencia: (String, String) -> Unit = { referencia, origen ->
        val opcion = estado.catalogo.opcionDeReferencia(referencia)
        if (opcion != null && requiereTexto(opcion)) {
            referenciaPendiente = referencia
            origenPendiente = estado.catalogo.tituloReferencia(origen.substringBefore('='))
        } else acciones.activarReferencia(referencia, null)
    }

    val encabezado = rememberEstadoEncabezadoInmersivo()
    // Tablet u horizontal amplio: los pasos van en una columna a la izquierda (diseño adaptable, pedido del usuario).
    val pasosAlCostado = rememberTamanoVentana() == TamanoVentana.EXPANDIDO
    LaunchedEffect(estado.paso) { encabezado.mostrar() }
    Scaffold(
        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize().imePadding(),
        snackbarHost = { SnackbarHost(mensajes) },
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
                        Button(
                            enabled = estado.paso != 5 || perfil.nombre.isNotBlank(),
                            onClick = { if (estado.paso == 5) cierre = true else acciones.irAlPaso(estado.paso + 1) },
                        ) { Text(if (estado.paso == 5) "Listo" else "Siguiente") }
                    }
                }
            }
        },
    ) { relleno ->
        // Encabezado inmersivo (pedido del usuario): flota sobre el contenido, se esconde al bajar y vuelve al subir.
        // En la vista previa queda fijo, porque esa pantalla tiene su propio desplazamiento interno.
        Box(
            Modifier.fillMaxSize().padding(bottom = relleno.calculateBottomPadding())
                .then(if (estado.paso != 4) Modifier.nestedScroll(encabezado.conexion) else Modifier),
        ) {
            Row(Modifier.fillMaxSize()) {
            if (pasosAlCostado && perfil != null) {
                Column(Modifier.width(260.dp).fillMaxHeight()) {
                    EspacioEncabezado(encabezado)
                    BarraPasosVertical(
                        pasosAsistentePredeterminados((0 until estado.paso).toSet()), estado.paso, acciones.irAlPaso,
                        Modifier.padding(horizontal = Espacio.sm),
                    )
                }
            }
            Column(Modifier.weight(1f).fillMaxSize()) {
                when {
                    estado.errorCarga != null -> {
                        EspacioEncabezado(encabezado)
                        BannerAviso(
                            estado.errorCarga, Modifier.padding(Espacio.md), titulo = "No se pudo abrir el perfil",
                            textoAccion = if (estado.perfilDanado) "Borrar perfil" else "Volver",
                            onAccion = if (estado.perfilDanado) acciones.borrarPerfilDanado else acciones.salir,
                        )
                    }
                    perfil == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IndicadorCarga()
                    }
                    else -> CambioDePaso(estado.paso, Modifier.fillMaxSize()) { paso ->
                        pasos.SaveableStateProvider(paso) {
                            val banners: @Composable () -> Unit = {
                                estado.errorGuardado?.let {
                                    BannerAviso(it, Modifier.padding(Espacio.sm), textoAccion = "Reintentar", onAccion = acciones.reintentarGuardado)
                                }
                                if (paso == 1) estado.errorObjetivo?.let {
                                    BannerAviso(it, Modifier.padding(Espacio.sm), titulo = "No se pudo aplicar el objetivo")
                                }
                                if (paso >= 2) {
                                    val error = estado.errorCalculo
                                    if (error != null) BannerAviso(
                                        error, Modifier.padding(Espacio.sm), titulo = "No se pudo exportar la configuración",
                                    )
                                }
                                if (estado.calculando && paso >= 4) BarraCargaViva(progreso = null, modifier = Modifier.fillMaxWidth())
                            }
                            if (paso == 4) {
                                Column(Modifier.fillMaxSize()) {
                                    EspacioEncabezado(encabezado)
                                    banners()
                                    PasoVistaPrevia(estado, acciones, Modifier.weight(1f), enfoque, ::abrirAvisos) {
                                        listaSecciones = true
                                    }
                                }
                            } else {
                                val desplazamiento = rememberScrollState()
                                Box(Modifier.fillMaxSize()) {
                                    Column(Modifier.fillMaxSize().verticalScroll(desplazamiento)) {
                                        EspacioEncabezado(encabezado)
                                        banners()
                                        Column(
                                            Modifier.anchoLegible().padding(Espacio.md),
                                            verticalArrangement = Arrangement.spacedBy(Espacio.md),
                                        ) {
                                            when (paso) {
                                                0 -> PasoIa(estado, perfil, acciones, revisionAvanzado, enfoque)
                                                1 -> PasoObjetivo(estado, perfil, acciones)
                                                2 -> PasoModulos(estado, perfil, acciones, revisionAvanzado, activarReferencia, enfoque, ir)
                                                3 -> PasoHerramientas(estado, perfil, acciones, revisionAvanzado, enfoque)
                                                5 -> PasoExportar(estado, perfil, acciones, revisionAvanzado, enfoque)
                                                else -> Unit
                                            }
                                        }
                                    }
                                    BarraDesplazamientoRapido(desplazamiento, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                                }
                            }
                        }
                    }
                }
            }
            }
            EncabezadoInmersivo(encabezado) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent,
                        ),
                        windowInsets = WindowInsets(0),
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
                        if (!pasosAlCostado) {
                            BarraPasos(pasosAsistentePredeterminados((0 until estado.paso).toSet()), estado.paso, acciones.irAlPaso)
                        }
                    }
            }
        }
    }
    if (hojaAvisos) {
        HojaAvisos(estado, acciones, activarReferencia = { referencia, origen ->
            if (estado.catalogo.opcionDeReferencia(referencia)?.let(::requiereTexto) == true) hojaAvisos = false
            activarReferencia(referencia, origen)
        }, ir = ir, resolver = { conflicto, conservar ->
            hojaAvisos = false
            acciones.resolverConflicto(conflicto, conservar)
        }, onCerrar = { hojaAvisos = false }, filtro = filtroAvisos)
    }
    referenciaPendiente?.let { referencia ->
        estado.catalogo.opcionDeReferencia(referencia)?.let { opcion ->
            DialogoActivarTexto(opcion, origenPendiente, onCerrar = { referenciaPendiente = null }, onActivar = {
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
            "nombre", "descripcion", "destinoPrincipal", "destinosExtra", "variables" -> 0
            "delegacion" -> 3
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

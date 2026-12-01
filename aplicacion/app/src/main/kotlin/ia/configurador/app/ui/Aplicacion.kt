package ia.configurador.app.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ia.configurador.app.Catalogos
import ia.configurador.app.Contenedor
import ia.configurador.app.datos.PerfilDanado
import ia.configurador.app.datos.Tema
import ia.configurador.app.datos.ValoresAjustes
import ia.configurador.app.datos.actividad
import ia.configurador.app.estado.AjustesViewModel
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.estado.EditorViewModel
import ia.configurador.app.ui.componentes.BarraPrincipalViva
import ia.configurador.app.ui.componentes.Bienvenida
import ia.configurador.app.ui.componentes.EstadoVacio
import ia.configurador.app.ui.componentes.RielPrincipalVivo
import ia.configurador.app.ui.componentes.TamanoVentana
import ia.configurador.app.ui.componentes.rememberTamanoVentana
import ia.configurador.app.ui.editor.PantallaEditor
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.efectos.IndicadorCarga
import ia.configurador.app.ui.efectos.entradaAlVolver
import ia.configurador.app.ui.efectos.entradaPantalla
import ia.configurador.app.ui.efectos.salidaAlVolver
import ia.configurador.app.ui.efectos.salidaPantalla
import ia.configurador.app.ui.legal.DocumentoLegal
import ia.configurador.app.ui.legal.PantallaAceptacion
import ia.configurador.app.ui.legal.PantallaDocumentoLegal
import ia.configurador.app.ui.legal.VERSION_LEGAL
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Catalogo
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable data object Inicio
@Serializable data object Biblioteca
@Serializable data object Skills
@Serializable data object Plantillas
@Serializable data object Ajustes
@Serializable data object ModelosPropios
/** Términos y condiciones o Política de privacidad, para releerlos desde Ajustes. */
@Serializable data class Legal(val documento: String)
@Serializable data class Editor(val perfilId: String? = null, val plantillaId: String? = null)

@Composable
internal fun Aplicacion(contenedor: Contenedor, version: String) {
    val ajustes: AjustesViewModel = viewModel { AjustesViewModel(contenedor.ajustes, version, contenedor.modelos) }
    val preferencias by ajustes.estado.collectAsStateWithLifecycle()
    val valores = preferencias ?: ValoresAjustes()
    val carga by contenedor.catalogo.collectAsStateWithLifecycle()
    val oscuro = when (valores.tema) {
        Tema.SISTEMA -> isSystemInDarkTheme()
        Tema.CLARO -> false
        Tema.OSCURO -> true
    }
    TemaConfigurador(
        oscuro = oscuro, colorDinamico = valores.colorDinamico,
        visual = valores.temaVisual, animaciones = valores.animaciones,
    ) {
      Box(Modifier.fillMaxSize()) {
        // El fondo vivo del modo (partículas, glifos, brasas o aurora) queda detrás de todas las pantallas.
        FondoVivo(Modifier.fillMaxSize())
        val resultado = carga
        val catalogo = resultado?.getOrNull()
        when {
            resultado?.isFailure == true -> Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) { relleno ->
                Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.Center) {
                    EstadoVacio(Icons.Outlined.FolderOpen, "No se pudo cargar el catálogo", "Cierra y vuelve a abrir la app.")
                }
            }
            catalogo == null || preferencias == null -> Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) { relleno ->
                Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.Center) {
                    IndicadorCarga()
                }
            }
            !valores.bienvenidaVista -> Bienvenida(
                temaActual = valores.temaVisual, alElegirTema = ajustes::cambiarTemaVisual,
                onTerminar = ajustes::terminarBienvenida,
            )
            valores.versionLegalAceptada < VERSION_LEGAL -> {
                val contexto = LocalContext.current
                PantallaAceptacion(onAceptar = ajustes::aceptarDocumentosLegales, onSalir = { contexto.actividad()?.finish() })
            }
            else -> Navegacion(contenedor, catalogo, ajustes, valores)
        }
      }
    }
}

@Composable
private fun Navegacion(
    contenedor: Contenedor,
    catalogos: Catalogos,
    ajustes: AjustesViewModel,
    valores: ValoresAjustes,
) {
    val catalogo = catalogos.combinado
    val almacenBiblioteca: AlmacenBiblioteca = viewModel { AlmacenBiblioteca() }
    almacenBiblioteca.actualizar(catalogo)
    val biblioteca: BibliotecaViewModel = viewModel(viewModelStoreOwner = almacenBiblioteca) {
        BibliotecaViewModel(catalogo, contenedor.perfiles)
    }
    val navegacion = rememberNavController()
    val entrada by navegacion.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val pantallaCompleta = destino?.hasRoute<Editor>() == true || destino?.hasRoute<ModelosPropios>() == true ||
        destino?.hasRoute<Legal>() == true
    val mensajes = remember { SnackbarHostState() }
    val descarga = recordarDescargaZip(mensajes) { id ->
        val perfil = try {
            contenedor.perfiles.abrir(id)
        } catch (_: PerfilDanado) {
            throw DescargaNoDisponible("El perfil está dañado. Importa una copia y vuelve a descargar.")
        } ?: throw DescargaNoDisponible("La configuración ya no está disponible. Vuelve a Guardadas y elige otra.")
        val adjuntos = contenedor.perfiles.leerTerceros(perfil)
        val exportacion = withContext(Dispatchers.Default) {
            Motor.exportar(catalogo, perfil, LocalDate.now().toString(), adjuntos)
        }
        prepararDescarga(perfil, exportacion)
    }

    fun cambiarSeccion(seccion: SeccionPrincipal) {
        navegacion.navigate(seccion.ruta) {
            popUpTo(navegacion.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val acciones = AccionesBiblioteca(
        nuevo = { navegacion.navigate(Editor()) },
        abrir = { navegacion.navigate(Editor(perfilId = it)) },
        descargar = descarga.iniciar,
        duplicar = { biblioteca.duplicar(it) },
        renombrar = { id, nombre -> biblioteca.renombrar(id, nombre) },
        borrar = { biblioteca.borrar(it) },
        buscar = biblioteca::buscar,
    )

    val catalogosActuales by rememberUpdatedState(catalogos)
    val bibliotecaActual by rememberUpdatedState(biblioteca)
    val accionesActuales by rememberUpdatedState(acciones)
    val avanzadoPorDefecto by rememberUpdatedState(valores.modoAvanzado)

    LaunchedEffect(biblioteca, destino) {
        biblioteca.mensajes.collectLatest { mensaje ->
            if (destino?.hasRoute<Biblioteca>() != true && destino?.hasRoute<Inicio>() != true) return@collectLatest
            val borrado = mensaje.perfilBorrado
            val resultado = mensajes.showSnackbar(
                mensaje.texto,
                actionLabel = if (borrado != null) "Deshacer" else null,
                withDismissAction = borrado != null,
                duration = if (borrado != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (resultado == SnackbarResult.ActionPerformed && borrado != null) biblioteca.deshacerBorrado(borrado)
        }
    }
    LaunchedEffect(ajustes, destino) {
        ajustes.mensajes.collectLatest {
            if (destino?.hasRoute<Ajustes>() == true) mensajes.showSnackbar(it)
        }
    }

    val animar = LocalEstiloVisual.current.animaciones
    val tamanoVentana = rememberTamanoVentana()
    val seccionElegida = SeccionPrincipal.entries.find { seccion -> destino?.hasRoute(seccion.ruta::class) == true }
        ?: SeccionPrincipal.INICIO
    val visual = LocalEstiloVisual.current.visual
    val avisoSkills = remember(valores.avisoInternetSkills, ajustes) {
        PreferenciaAvisoSkills(valores.avisoInternetSkills) { ajustes.cambiarAvisoInternetSkills(false) }
    }
    val favoritasSkills = remember(valores.skillsFavoritas, ajustes) {
        FavoritasSkills(valores.skillsFavoritas, ajustes::alternarSkillFavorita)
    }
    val filtroSesion by ajustes.filtroSkills.collectAsStateWithLifecycle()
    val filtroSkills = remember(filtroSesion, ajustes) {
        PreferenciaFiltroSkills(filtroSesion, ajustes::cambiarFiltroSkills)
    }
    CompositionLocalProvider(
        LocalAvisoSkills provides avisoSkills, LocalFavoritasSkills provides favoritasSkills,
        LocalFiltroSkills provides filtroSkills,
    ) {
        Scaffold(
            containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                // En teléfono vertical, barra inferior; en tablet u horizontal, el riel lateral (más abajo).
                if (!pantallaCompleta && tamanoVentana == TamanoVentana.COMPACTO) BarraPrincipalViva(seccionElegida, ::cambiarSeccion)
            },
            snackbarHost = { if (!pantallaCompleta) SnackbarHost(mensajes) },
        ) { relleno ->
          Row(Modifier.fillMaxSize()) {
            if (!pantallaCompleta && tamanoVentana != TamanoVentana.COMPACTO) {
                RielPrincipalVivo(seccionElegida, ::cambiarSeccion, Modifier.fillMaxHeight())
            }
            NavHost(
                navController = navegacion,
                startDestination = Inicio,
                // Cada tema tiene su forma de cambiar de pantalla (encaje, barrido de terminal, fundido cálido, destello).
                enterTransition = { if (animar) entradaPantalla(visual) else EnterTransition.None },
                exitTransition = { if (animar) salidaPantalla(visual) else ExitTransition.None },
                popEnterTransition = { if (animar) entradaAlVolver(visual) else EnterTransition.None },
                popExitTransition = { if (animar) salidaAlVolver(visual) else ExitTransition.None },
                modifier = Modifier.weight(1f).fillMaxHeight().padding(relleno).consumeWindowInsets(relleno),
            ) {
                composable<Inicio> { PantallaInicio(bibliotecaActual, accionesActuales) { cambiarSeccion(SeccionPrincipal.PLANTILLAS) } }
                composable<Biblioteca> { PantallaBiblioteca(bibliotecaActual, accionesActuales) }
                composable<Skills> { PantallaSkills(contenedor.perfiles, mensajes) }
                composable<Plantillas> { PantallaPlantillas(bibliotecaActual) { navegacion.navigate(Editor(plantillaId = it)) } }
                composable<Ajustes> {
                    PantallaAjustes(ajustes, abrirLegal = { navegacion.navigate(Legal(it.name)) }) {
                        navegacion.navigate(ModelosPropios)
                    }
                }
                composable<Legal> { entrada ->
                    val documento = DocumentoLegal.entries.firstOrNull { it.name == entrada.toRoute<Legal>().documento }
                        ?: DocumentoLegal.TERMINOS
                    PantallaDocumentoLegal(documento) { navegacion.popBackStack() }
                }
                composable<ModelosPropios> {
                    PantallaModelosPropios(
                        catalogosActuales.incluido, catalogosActuales.propios,
                        AccionesModelos(ajustes::guardarModelo, ajustes::borrarModelo, ajustes::restaurarModelo),
                    ) { navegacion.popBackStack() }
                }
                composable<Editor> { entradaEditor ->
                    val ruta = entradaEditor.toRoute<Editor>()
                    val editor: EditorViewModel = viewModel(viewModelStoreOwner = entradaEditor) {
                        EditorViewModel(
                            catalogosActuales.combinado, contenedor.perfiles, contenedor.alcance,
                            perfilId = ruta.perfilId, plantillaId = ruta.plantillaId,
                            modoAvanzado = avanzadoPorDefecto,
                            restauracion = createSavedStateHandle(),
                            origenPlantillas = contenedor.origenPlantillas,
                        )
                    }
                    PantallaEditor(
                        editor,
                        onIrAInicio = { navegacion.popBackStack<Inicio>(inclusive = false) },
                        onSalir = { navegacion.popBackStack() },
                    )
                }
            }
          }
        }
    }
}

private class AlmacenBiblioteca : ViewModel(), ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
    private var catalogo: Catalogo? = null

    fun actualizar(catalogo: Catalogo) {
        if (this.catalogo == catalogo) return
        viewModelStore.clear()
        this.catalogo = catalogo
    }

    override fun onCleared() = viewModelStore.clear()
}

internal enum class SeccionPrincipal(val ruta: Any, val titulo: String, val icono: ImageVector) {
    INICIO(Inicio, "Inicio", Icons.Outlined.Home),
    BIBLIOTECA(Biblioteca, "Guardadas", Icons.Outlined.FolderOpen),
    SKILLS(Skills, "Skills", Icons.Outlined.Extension),
    PLANTILLAS(Plantillas, "Plantillas", Icons.Outlined.Dashboard),
    AJUSTES(Ajustes, "Ajustes", Icons.Outlined.Settings),
}

@Composable
internal fun BarraPrincipal(elegida: SeccionPrincipal, onSeleccionar: (SeccionPrincipal) -> Unit) {
    NavigationBar {
        SeccionPrincipal.entries.forEach { seccion ->
            NavigationBarItem(
                selected = seccion == elegida,
                onClick = { onSeleccionar(seccion) },
                icon = { Icon(seccion.icono, contentDescription = null) },
                label = { Text(seccion.titulo) },
            )
        }
    }
}


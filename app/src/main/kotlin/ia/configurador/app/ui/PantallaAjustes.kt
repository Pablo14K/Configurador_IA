package ia.configurador.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.datos.EstadoPermisos
import ia.configurador.app.datos.PERMISO_ALMACENAMIENTO
import ia.configurador.app.datos.Tema
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.datos.ValoresAjustes
import ia.configurador.app.datos.abrirPermisosDeLaApp
import ia.configurador.app.estado.AjustesViewModel
import ia.configurador.app.ui.componentes.BarraDesplazamientoRapido
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.anchoLegible
import ia.configurador.app.ui.legal.DocumentoLegal
import ia.configurador.app.ui.legal.VERSION_LEGAL
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.SelectorTemaVisual

data class AccionesAjustes(
    val cambiarTema: (Tema) -> Unit = {},
    val cambiarColorDinamico: (Boolean) -> Unit = {},
    val cambiarTemaVisual: (TemaVisual) -> Unit = {},
    val cambiarAnimaciones: (Boolean) -> Unit = {},
    val cambiarModoAvanzado: (Boolean) -> Unit = {},
    val cambiarAvisoInternetSkills: (Boolean) -> Unit = {},
    val abrirModelos: () -> Unit = {},
    val verBienvenida: () -> Unit = {},
    val abrirLegal: (DocumentoLegal) -> Unit = {},
    val pedirAlmacenamiento: () -> Unit = {},
    val abrirPermisosAndroid: () -> Unit = {},
)

@Composable
fun PantallaAjustes(viewModel: AjustesViewModel, abrirLegal: (DocumentoLegal) -> Unit = {}, abrirModelos: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var permisos by remember { mutableStateOf(EstadoPermisos.de(contexto)) }
    // Al volver de los ajustes de Android, el permiso pudo cambiar.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permisos = EstadoPermisos.de(contexto) }
    val pedirAlmacenamiento = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permisos = EstadoPermisos.de(contexto, recienNegado = !concedido)
    }
    estado?.let {
        ContenidoAjustes(it, viewModel.version, permisos = permisos, acciones = AccionesAjustes(
            cambiarTema = { tema -> viewModel.cambiarTema(tema) },
            cambiarColorDinamico = { activar -> viewModel.cambiarColorDinamico(activar) },
            cambiarTemaVisual = { visual -> viewModel.cambiarTemaVisual(visual) },
            cambiarAnimaciones = { activar -> viewModel.cambiarAnimaciones(activar) },
            cambiarModoAvanzado = { activar -> viewModel.cambiarModoAvanzado(activar) },
            cambiarAvisoInternetSkills = { activar -> viewModel.cambiarAvisoInternetSkills(activar) },
            abrirModelos = abrirModelos,
            verBienvenida = viewModel::verBienvenidaOtraVez,
            abrirLegal = abrirLegal,
            pedirAlmacenamiento = { pedirAlmacenamiento.launch(PERMISO_ALMACENAMIENTO) },
            abrirPermisosAndroid = { contexto.abrirPermisosDeLaApp() },
        ))
    }
}

@Composable
fun ContenidoAjustes(
    estado: ValoresAjustes,
    version: String,
    acciones: AccionesAjustes,
    permisos: EstadoPermisos = EstadoPermisos(),
) {
    val desplazamiento = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(desplazamiento).anchoLegible(720.dp).padding(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        TituloPantalla("Ajustes")
        Text("Apariencia", style = MaterialTheme.typography.titleMedium)
        SelectorTemaVisual(
            actual = estado.temaVisual, oscuro = LocalEstiloVisual.current.oscuro, alElegir = acciones.cambiarTemaVisual,
            modifier = Modifier.fillMaxWidth(),
        )
        Desplegable("Claro u oscuro", estado.tema.etiqueta, Tema.entries.map { it to it.etiqueta }, acciones.cambiarTema)
        Interruptor(
            "Animaciones vivas (fondos, partículas y cargas)", estado.animaciones, acciones.cambiarAnimaciones,
            Modifier.fillMaxWidth(),
        )
        if (estado.temaVisual == TemaVisual.NORMAL) {
            Interruptor("Color dinámico (colores de tu teléfono)", estado.colorDinamico, acciones.cambiarColorDinamico, Modifier.fillMaxWidth())
        }
        HorizontalDivider()
        Interruptor("Modo avanzado por defecto", estado.modoAvanzado, acciones.cambiarModoAvanzado, Modifier.fillMaxWidth())
        Interruptor(
            "Avisar que se necesita Internet antes de descargar una skill", estado.avisoInternetSkills,
            acciones.cambiarAvisoInternetSkills, Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = acciones.abrirModelos, modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
        ) { Text("Modelos propios") }
        HorizontalDivider()
        SeccionPermisos(permisos, acciones)
        HorizontalDivider()
        Text("Acerca de", style = MaterialTheme.typography.titleMedium)
        Text("Versión $version")
        Text("La app solo se conecta a GitHub cuando descargas una skill del catálogo. Lo que escribes queda en el teléfono.")
        TextButton(
            onClick = acciones.verBienvenida, modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
        ) { Text("Ver la bienvenida otra vez") }
        HorizontalDivider()
        Text("Legal", style = MaterialTheme.typography.titleMedium)
        Text(
            if (estado.versionLegalAceptada > 0 && estado.fechaLegalAceptada.isNotBlank())
                "Aceptaste los Términos y condiciones y la Política de privacidad (versión ${estado.versionLegalAceptada}) " +
                    "el ${fechaLegible(estado.fechaLegalAceptada)}."
            else "Términos y condiciones y Política de privacidad (versión $VERSION_LEGAL).",
            style = MaterialTheme.typography.bodyMedium,
        )
        for (documento in DocumentoLegal.entries) {
            OutlinedButton(
                onClick = { acciones.abrirLegal(documento) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
            ) { Text(documento.titulo) }
        }
    }
    BarraDesplazamientoRapido(desplazamiento, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

/** «2026-11-30» → «30/11/2026». */
private fun fechaLegible(iso: String): String =
    iso.split('-').takeIf { it.size == 3 }?.let { (a, m, d) -> "$d/$m/$a" } ?: iso

@Composable
private fun SeccionPermisos(permisos: EstadoPermisos, acciones: AccionesAjustes) {
    Text("Permisos", style = MaterialTheme.typography.titleMedium)
    Text(
        "La app sólo pide lo que necesita. Puedes revisarlos o cambiarlos también en los ajustes de Android.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FilaPermiso(
        Icons.Outlined.Public, "Internet", "Concedido al instalar",
        "Sólo para descargar skills del catálogo desde GitHub. Android lo concede al instalar la app y no se puede " +
            "quitar por separado; si no quieres que se use, no descargues skills.",
    )
    when {
        !permisos.almacenamientoNecesario -> FilaPermiso(
            Icons.Outlined.FolderOpen, "Almacenamiento", "No hace falta",
            "En tu versión de Android, la app guarda los .zip en Descargas sin pedir permiso.",
        )
        permisos.almacenamientoConcedido -> FilaPermiso(
            Icons.Outlined.FolderOpen, "Almacenamiento", "Concedido",
            "Para guardar los .zip directamente en la carpeta Descargas.",
        )
        else -> FilaPermiso(
            Icons.Outlined.FolderOpen, "Almacenamiento", "No concedido",
            if (permisos.denegadoSiempre) "Android ya no vuelve a mostrar el pedido. Para darlo, toca «Abrir los permisos de " +
                "la app en Android» y activa Almacenamiento. Mientras tanto, la app te deja elegir dónde guardar cada .zip."
            else "Sin este permiso, la app te pide elegir dónde guardar cada .zip. Con él, los guarda directo en Descargas.",
        ) {
            if (!permisos.denegadoSiempre) Button(
                onClick = acciones.pedirAlmacenamiento, modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
            ) { Text("Permitir") }
        }
    }
    OutlinedButton(
        onClick = acciones.abrirPermisosAndroid, modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
    ) { Text("Abrir los permisos de la app en Android") }
}

@Composable
private fun FilaPermiso(
    icono: ImageVector,
    titulo: String,
    estado: String,
    detalle: String,
    accion: @Composable () -> Unit = {},
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Espacio.sm), verticalAlignment = Alignment.Top) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
            Text("$titulo · $estado", style = MaterialTheme.typography.titleSmall)
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            accion()
        }
    }
}

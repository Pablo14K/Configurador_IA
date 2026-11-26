package ia.configurador.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.estado.ResumenPerfil
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.EstadoVacio
import ia.configurador.app.ui.componentes.TarjetaPerfil
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class AccionesBiblioteca(
    val nuevo: () -> Unit = {},
    val abrir: (String) -> Unit = {},
    val exportar: (String) -> Unit = {},
    val duplicar: (String) -> Unit = {},
    val renombrar: (String, String) -> Unit = { _, _ -> },
    val borrar: (String) -> Unit = {},
    val buscar: (String) -> Unit = {},
)

@Composable
fun PantallaBiblioteca(viewModel: BibliotecaViewModel, acciones: AccionesBiblioteca) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContenidoBiblioteca(estado, acciones)
}

@Composable
fun ContenidoBiblioteca(estado: EstadoBiblioteca, acciones: AccionesBiblioteca) {
    val consulta = estado.consulta.trim()
    val visibles = estado.perfiles.filter {
        it.perfil.nombre.contains(consulta, ignoreCase = true) ||
            it.iaPrincipal.contains(consulta, ignoreCase = true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        item { TituloPantalla("Mis configuraciones") }
        if (estado.perfiles.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = estado.consulta,
                    onValueChange = acciones.buscar,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Buscar configuraciones") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                )
            }
        }
        items(estado.perfilesDanados) { id ->
            BannerAviso(
                "Hay un archivo guardado que la app no puede leer. Ábrelo para ver cómo retirarlo.",
                titulo = "Perfil dañado", textoAccion = "Revisar archivo", onAccion = { acciones.abrir(id) },
            )
        }
        when {
            estado.cargando -> item { CircularProgressIndicator() }
            estado.perfiles.isEmpty() && estado.perfilesDanados.isEmpty() -> item {
                EstadoVacio(
                    Icons.Outlined.FolderOpen, "Aún no tienes configuraciones",
                    "Crea tu primera guía de trabajo.",
                    textoAccion = "Nueva configuración", onAccion = acciones.nuevo,
                )
            }
            visibles.isEmpty() && estado.perfiles.isNotEmpty() -> item {
                EstadoVacio(Icons.Outlined.Search, "Sin resultados", "Prueba con otro nombre o IA.")
            }
            else -> items(visibles, key = { it.perfil.id }) { TarjetaEnBiblioteca(it, acciones) }
        }
    }
}

@Composable
internal fun TarjetaEnBiblioteca(resumen: ResumenPerfil, acciones: AccionesBiblioteca) {
    val perfil = resumen.perfil
    val nombre = perfil.nombre.ifBlank { "Configuración sin nombre" }
    val fecha = runCatching { LocalDate.parse(perfil.modificadoEl).format(FORMATO_FECHA) }
        .getOrDefault(perfil.modificadoEl)
    var renombrando by rememberSaveable { mutableStateOf(false) }
    var nuevoNombre by rememberSaveable { mutableStateOf("") }
    TarjetaPerfil(
        nombre = nombre, iaPrincipal = resumen.iaPrincipal, fechaModificacion = fecha,
        cantidadReglas = resumen.cantidadReglas, onClick = { acciones.abrir(perfil.id) },
        onDuplicar = { acciones.duplicar(perfil.id) }, onExportar = { acciones.exportar(perfil.id) },
        onRenombrar = { nuevoNombre = perfil.nombre; renombrando = true },
        onBorrar = { acciones.borrar(perfil.id) },
    )
    if (renombrando) {
        AlertDialog(
            onDismissRequest = { renombrando = false },
            title = { Text("Renombrar configuración") },
            text = {
                OutlinedTextField(
                    value = nuevoNombre, onValueChange = { nuevoNombre = it },
                    label = { Text("Nombre") }, singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { acciones.renombrar(perfil.id, nuevoNombre.trim()); renombrando = false },
                    enabled = nuevoNombre.isNotBlank(),
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { renombrando = false }) { Text("Cancelar") } },
        )
    }
}

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu")

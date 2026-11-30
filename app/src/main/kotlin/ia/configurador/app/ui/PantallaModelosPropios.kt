package ia.configurador.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import ia.configurador.app.datos.DatosModelosPropios
import ia.configurador.app.datos.GrupoModelos
import ia.configurador.app.datos.ModeloPropio
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Modelo
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.launch

internal data class AccionesModelos(
    val guardar: suspend (GrupoModelos, ModeloPropio?, ModeloPropio) -> String? = { _, _, _ -> null },
    val borrar: suspend (GrupoModelos, ModeloPropio) -> String? = { _, _ -> null },
    val restaurar: suspend (GrupoModelos, ModeloPropio, Int) -> String? = { _, _, _ -> null },
)

private data class ProveedorModelos(
    val grupo: GrupoModelos,
    val nombre: String,
    val incluidos: List<Modelo>,
    val verificadoEl: String,
)

@Composable
internal fun PantallaModelosPropios(
    incluido: Catalogo,
    datos: Result<DatosModelosPropios>,
    acciones: AccionesModelos,
    volver: () -> Unit,
) {
    val mensajes = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val lista = rememberSaveableStateHolder()
    var grupoId by rememberSaveable { mutableStateOf<String?>(null) }
    var esHerramienta by rememberSaveable { mutableStateOf(false) }
    var modeloId by rememberSaveable { mutableStateOf<String?>(null) }
    var borrando by remember { mutableStateOf(false) }
    val actuales = datos.getOrNull()
    val proveedores = remember(incluido) {
        incluido.herramientas.map { ProveedorModelos(GrupoModelos(it.id, true), it.nombre, it.modelos, it.verificadoEl) } +
            incluido.ias.map { ProveedorModelos(GrupoModelos(it.id, false), it.nombre, it.modelos, it.verificadoEl) }
    }
    val editando = proveedores.find { it.grupo == GrupoModelos(grupoId.orEmpty(), esHerramienta) }
    if (editando != null && actuales != null) {
        val anterior = actuales.de(editando.grupo).find { it.modelo.id == modeloId }
        FormularioModelo(editando.nombre, anterior, guardar = { acciones.guardar(editando.grupo, anterior, it) }) {
            grupoId = null
            modeloId = null
        }
        return
    }

    fun abrir(grupo: GrupoModelos, modelo: ModeloPropio?) {
        grupoId = grupo.id
        esHerramienta = grupo.esHerramienta
        modeloId = modelo?.modelo?.id
    }

    Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground, topBar = { BarraModelos("Modelos propios", volver) }, snackbarHost = { SnackbarHost(mensajes) }) { relleno ->
        lista.SaveableStateProvider("proveedores") {
            Column(
                Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                if (actuales == null) BannerAviso(
                    "Vuelve a abrir la app para intentar leer el archivo de nuevo.",
                    titulo = "No se pudieron cargar los modelos propios",
                )
                for (esGrupoHerramienta in listOf(true, false)) {
                    Text(if (esGrupoHerramienta) "Herramientas" else "IAs principales", style = MaterialTheme.typography.titleLarge)
                    for (proveedor in proveedores.filter { it.grupo.esHerramienta == esGrupoHerramienta }) {
                        val grupo = proveedor.grupo
                        key(grupo) {
                            GrupoDeModelos(
                                proveedor, actuales?.de(grupo).orEmpty(),
                                habilitado = actuales != null && !borrando,
                                agregar = { abrir(grupo, null) },
                                editar = { abrir(grupo, it) },
                                borrar = { modelo, indice ->
                                    borrando = true
                                    alcance.launch {
                                        val error = try {
                                            acciones.borrar(grupo, modelo)
                                        } finally {
                                            borrando = false
                                        }
                                        if (error != null) mensajes.showSnackbar(error)
                                        else {
                                            val accion = mensajes.showSnackbar(
                                                "Se borró «${modelo.modelo.nombre}».", actionLabel = "Deshacer",
                                                withDismissAction = true, duration = SnackbarDuration.Long,
                                            )
                                            if (accion == SnackbarResult.ActionPerformed) {
                                                acciones.restaurar(grupo, modelo, indice)?.let { mensajes.showSnackbar(it) }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrupoDeModelos(
    proveedor: ProveedorModelos,
    propios: List<ModeloPropio>,
    habilitado: Boolean,
    agregar: () -> Unit,
    editar: (ModeloPropio) -> Unit,
    borrar: (ModeloPropio, Int) -> Unit,
) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)
                .clickable(role = Role.Button, onClick = { abierto = !abierto })
                .semantics { stateDescription = if (abierto) "Desplegado" else "Plegado" }
                .padding(horizontal = Espacio.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(proveedor.nombre, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(
                if (abierto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (abierto) "Plegar ${proveedor.nombre}" else "Desplegar ${proveedor.nombre}",
            )
        }
        if (abierto) Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            Text("Propios", style = MaterialTheme.typography.titleSmall)
            for ((indice, propio) in propios.withIndex()) {
                DetalleModelo(propio.modelo, propio.verificadoEl)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    TextButton(onClick = { editar(propio) }, enabled = habilitado) { Text("Editar") }
                    TextButton(onClick = { borrar(propio, indice) }, enabled = habilitado) { Text("Borrar") }
                }
            }
            TextButton(onClick = agregar, enabled = habilitado) { Text("Agregar modelo") }
            HorizontalDivider()
            Text("Catálogo", style = MaterialTheme.typography.titleSmall)
            if (proveedor.incluidos.isEmpty()) Text("Esta IA no trae modelos de catálogo.")
            proveedor.incluidos.forEach { DetalleModelo(it, proveedor.verificadoEl) }
        }
    }
}

@Composable
private fun DetalleModelo(modelo: Modelo, verificadoEl: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(modelo.nombre, style = MaterialTheme.typography.bodyLarge)
        Text(modelo.id, style = MaterialTheme.typography.bodySmall)
        val detalles = listOfNotNull(
            modelo.razonamientos.joinToString(" · ").ifEmpty { null },
            modelo.contexto?.let { "$it tokens de contexto" },
        )
        if (detalles.isNotEmpty()) Text(detalles.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        modelo.nota?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        Text("Verificado el $verificadoEl", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FormularioModelo(
    proveedor: String,
    anterior: ModeloPropio?,
    guardar: suspend (ModeloPropio) -> String?,
    volver: () -> Unit,
) {
    val modelo = anterior?.modelo
    var id by rememberSaveable { mutableStateOf(modelo?.id.orEmpty()) }
    var nombre by rememberSaveable { mutableStateOf(modelo?.nombre.orEmpty()) }
    var contexto by rememberSaveable { mutableStateOf(modelo?.contexto?.toString().orEmpty()) }
    var nota by rememberSaveable { mutableStateOf(modelo?.nota.orEmpty()) }
    var fecha by rememberSaveable { mutableStateOf(anterior?.verificadoEl ?: LocalDate.now().toString()) }
    var niveles by rememberSaveable { mutableStateOf(ArrayList(modelo?.razonamientos.orEmpty())) }
    var nivel by rememberSaveable { mutableStateOf("") }
    var guardando by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val alcance = rememberCoroutineScope()

    BackHandler { if (!guardando) volver() }
    Scaffold(
        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.imePadding(),
        topBar = { BarraModelos(if (anterior == null) "Agregar modelo" else "Editar modelo", volver, !guardando) },
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Text(proveedor, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(id, { id = it }, label = { Text("Identificador") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Niveles de razonamiento", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                for (elegido in niveles) {
                    InputChip(
                        selected = false, enabled = !guardando, label = { Text(elegido) },
                        onClick = { niveles = ArrayList(niveles - elegido) },
                        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Quitar nivel $elegido") },
                        modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                    )
                }
            }
            OutlinedTextField(nivel, { nivel = it }, label = { Text("Nuevo nivel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextButton(enabled = nivel.isNotBlank() && nivel.trim() !in niveles && !guardando, onClick = {
                niveles = ArrayList(niveles + nivel.trim())
                nivel = ""
            }) { Text("Agregar nivel") }
            OutlinedTextField(
                contexto, { contexto = it }, label = { Text("Ventana de contexto (tokens)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(nota, { nota = it }, label = { Text("Nota") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                fecha, { fecha = it }, label = { Text("Fecha de verificación") }, singleLine = true,
                supportingText = { Text("AAAA-MM-DD") }, modifier = Modifier.fillMaxWidth(),
            )
            error?.let { BannerAviso(it, titulo = "Revisa el modelo") }
            Button(enabled = !guardando, onClick = {
                val tokens = contexto.trim().toIntOrNull()
                val fechaValida = try {
                    LocalDate.parse(fecha.trim()).toString()
                } catch (_: DateTimeParseException) {
                    null
                }
                error = when {
                    id.isBlank() || nombre.isBlank() -> "Escribe el identificador y el nombre del modelo."
                    niveles.isEmpty() -> "Agrega al menos un nivel de razonamiento."
                    nivel.isNotBlank() -> "Agrega el nuevo nivel o borra el texto del campo «Nuevo nivel»."
                    contexto.isNotBlank() && (tokens == null || tokens <= 0) -> "Escribe una cantidad de tokens mayor que cero o deja vacío ese campo."
                    fechaValida == null -> "Escribe una fecha válida en formato AAAA-MM-DD."
                    else -> null
                }
                if (error == null && fechaValida != null) {
                    val nuevo = ModeloPropio(
                        Modelo(id.trim(), nombre.trim(), niveles.toList(), tokens, nota.trim().ifEmpty { null }),
                        fechaValida,
                    )
                    guardando = true
                    alcance.launch {
                        try {
                            error = guardar(nuevo)
                            if (error == null) volver()
                        } finally {
                            guardando = false
                        }
                    }
                }
            }) { Text("Guardar modelo") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraModelos(titulo: String, volver: () -> Unit, habilitada: Boolean = true) {
    TopAppBar(title = { Text(titulo) }, navigationIcon = {
        IconButton(onClick = volver, enabled = habilitada) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
    })
}

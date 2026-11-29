package ia.configurador.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import ia.configurador.app.datos.FalloDescargaSkill
import ia.configurador.app.datos.RedSkills
import ia.configurador.app.datos.buscarSkills
import ia.configurador.app.datos.catalogoSkillsLocal
import ia.configurador.app.datos.descargarSkill
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.EstadoVacio
import ia.configurador.app.ui.componentes.TarjetaSkill
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.SkillCatalogada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

@Composable
internal fun recordarCatalogoSkills(): State<Result<CatalogoSkills>?> = produceState(null) {
    value = withContext(Dispatchers.IO) { catalogoSkillsLocal }
}

@Composable
internal fun ListaSkills(
    catalogo: Result<CatalogoSkills>?,
    nombresIa: Map<String, String>,
    modifier: Modifier = Modifier,
    compacta: Boolean = false,
    acciones: @Composable (SkillCatalogada) -> Unit,
) {
    var consulta by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<String?>(null) }
    val foco = LocalFocusManager.current
    val datos = catalogo?.getOrNull()
    val coincidencias = remember(datos, consulta, categoria) { datos?.buscarSkills(consulta, categoria).orEmpty() }
    val cantidades = remember(datos) { datos?.skills.orEmpty().groupingBy { it.categoria }.eachCount() }
    val categorias = remember(datos) { datos?.categorias.orEmpty().associate { it.id to it.titulo } }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = Espacio.md, vertical = Espacio.sm),
        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                Text(
                    if (compacta) "Catálogo de skills" else "Skills de terceros",
                    Modifier.semantics { heading() },
                    style = if (compacta) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (compacta) "Agregar una skill usa Internet."
                    else "Skills públicas de GitHub, revisadas por seguridad. Ver la lista no usa Internet; descargar sí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (datos != null) {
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    item {
                        FilterChip(categoria == null, { categoria = null }, { Text("Todas (${datos.skills.size})") })
                    }
                    items(datos.categorias, key = { it.id }) { opcion ->
                        val cantidad = cantidades[opcion.id] ?: 0
                        FilterChip(categoria == opcion.id, { categoria = if (categoria == opcion.id) null else opcion.id },
                            { Text("${opcion.titulo} ($cantidad)") })
                    }
                }
            }
            if (coincidencias.isEmpty()) item {
                EstadoVacio(Icons.Outlined.Search, "No se encontraron skills", "Prueba otra búsqueda o categoría.")
            }
            items(coincidencias, key = { it.id }) { skill ->
                TarjetaSkill(skill, categorias.getValue(skill.categoria),
                    skill.ia.takeUnless { it == "general" }?.let { nombresIa[it] ?: it }, compacta) { acciones(skill) }
            }
        } else if (catalogo == null) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text("Cargando el catálogo")
                }
            }
        } else {
            item {
                EstadoVacio(Icons.Outlined.Extension, "No se pudo abrir el catálogo",
                    "El catálogo incluido no se pudo leer. Actualiza la app y vuelve a intentarlo.")
            }
        }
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
            LinearProgressIndicator(
                progress = { progreso.descargados.toFloat() / progreso.total.coerceAtLeast(1) },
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

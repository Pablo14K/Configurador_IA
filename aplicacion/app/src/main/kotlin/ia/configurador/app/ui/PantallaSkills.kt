package ia.configurador.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.CatalogoSkillsActivo
import ia.configurador.app.datos.FalloDescargaSkill
import ia.configurador.app.datos.ImportacionInvalida
import ia.configurador.app.datos.PerfilDanado
import ia.configurador.app.datos.RedSkills
import ia.configurador.app.datos.RedSkillsGitHub
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.ResultadoCatalogo
import ia.configurador.app.datos.SinConexionSkill
import ia.configurador.app.datos.buscarCatalogoNuevo
import ia.configurador.app.datos.catalogoSkillsLocal
import ia.configurador.app.datos.estaAgregada
import ia.configurador.app.datos.volverAlCatalogoIncluido
import ia.configurador.app.datos.zipSkill
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.nombreFuente
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.SkillCatalogada
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Qué reintentar cuando no hubo conexión: descargar el .zip (sin perfil) o agregar la skill a [perfil]. */
private data class ReintentoSkill(val skill: SkillCatalogada, val perfil: Perfil? = null)

@Composable
internal fun PantallaSkills(
    repositorio: RepositorioPerfiles,
    mensajes: SnackbarHostState,
    red: RedSkills = RedSkillsGitHub,
) {
    val carpetaCatalogo = recordarCarpetaCatalogoSkills()
    var revisionCatalogo by remember { mutableStateOf(0) }
    val catalogoActivo by recordarCatalogoSkillsActivo(carpetaCatalogo, revisionCatalogo)
    val catalogo = catalogoActivo?.map { it.catalogo }
    val carga = remember(red) { CargaSkill(red) }
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val pedirAviso = recordarAvisoDescargaSkill()
    val pedirAvisoCatalogo = recordarAvisoDescargaSkill(
        "Para buscar un catálogo nuevo, la app se conecta a GitHub, descarga el catálogo y lo valida antes de guardarlo.",
        "Buscar catálogo nuevo",
    )
    var perfilEnCurso by remember { mutableStateOf(false) }
    var idParaAgregar by rememberSaveable { mutableStateOf<String?>(null) }
    var sinConexion by remember { mutableStateOf<ReintentoSkill?>(null) }
    var catalogoSinConexion by remember { mutableStateOf(false) }
    var comprobandoCatalogo by remember { mutableStateOf(false) }

    fun avisar(texto: String) {
        alcance.launch { mensajes.showSnackbar(texto, duration = SnackbarDuration.Long) }
    }

    val descarga = recordarDescargaZip(
        mensajes,
        errorSelector = "Android no pudo abrir el selector de archivos. Vuelve a intentar la descarga.",
    ) { id ->
        val datos = catalogo ?: withContext(Dispatchers.IO) { catalogoSkillsLocal(carpetaCatalogo).map { it.catalogo } }
        val skill = datos.getOrNull()?.skills?.firstOrNull { it.id == id }
            ?: throw DescargaNoDisponible("Vuelve a la lista de skills e inicia la descarga otra vez.")
        try {
            zipSkill(skill, carga.bajar(skill).skills.single())
        } catch (_: SinConexionSkill) {
            sinConexion = ReintentoSkill(skill)
            throw DescargaYaAvisada()
        } catch (error: FalloDescargaSkill) {
            throw DescargaNoDisponible(error.message.orEmpty())
        }
    }

    val ocupada = descarga.ocupada || perfilEnCurso || comprobandoCatalogo

    fun buscarCatalogo() {
        val actual = catalogo?.getOrNull() ?: return
        if (ocupada) {
            avisar("Espera a que termine la descarga en curso y vuelve a deslizar la lista.")
            return
        }
        comprobandoCatalogo = true
        alcance.launch {
            try {
                when (val resultado = buscarCatalogoNuevo(red, actual, carpetaCatalogo)) {
                    is ResultadoCatalogo.Actualizado -> {
                        revisionCatalogo++
                        val nuevas = when {
                            resultado.nuevas == 1 -> " (1 nueva)"
                            resultado.nuevas > 1 -> " (${resultado.nuevas} nuevas)"
                            else -> ""
                        }
                        avisar("Lista actualizada: ${resultado.cantidad} skills$nuevas.")
                    }
                    is ResultadoCatalogo.YaEsElUltimo -> avisar("Ya tienes la lista más nueva.")
                    ResultadoCatalogo.SinConexion -> catalogoSinConexion = true
                    is ResultadoCatalogo.Invalido -> avisar(resultado.motivo)
                }
            } finally {
                comprobandoCatalogo = false
            }
        }
    }

    fun volverAlIncluido() {
        if (ocupada) return
        comprobandoCatalogo = true
        alcance.launch {
            try {
                withContext(Dispatchers.IO) { volverAlCatalogoIncluido(carpetaCatalogo) }
                revisionCatalogo++
                avisar("Se restauró el catálogo incluido.")
            } catch (_: IOException) {
                avisar("No se pudo restaurar el catálogo incluido. Vuelve a intentarlo.")
            } catch (_: SecurityException) {
                avisar("Android no permitió restaurar el catálogo incluido. Vuelve a intentarlo.")
            } finally {
                comprobandoCatalogo = false
            }
        }
    }

    fun agregarA(perfil: Perfil, skill: SkillCatalogada) {
        if (ocupada) return
        perfilEnCurso = true
        alcance.launch {
            try {
                val leida = carga.bajar(skill).skills.single()
                avisar(repositorio.agregarSkillCatalogo(perfil.id, skill, leida))
            } catch (_: SinConexionSkill) {
                sinConexion = ReintentoSkill(skill, perfil)
            } catch (error: FalloDescargaSkill) {
                avisar(error.message.orEmpty())
            } catch (error: ImportacionInvalida) {
                avisar("No se agregó la skill. ${error.message} Quita alguna skill y vuelve a intentarlo.")
            } catch (_: PerfilDanado) {
                avisar("No se agregó la skill. La configuración está dañada. Elige otra de Guardadas.")
            } catch (_: IOException) {
                avisar("No se pudo guardar la skill. Comprueba que haya espacio y vuelve a intentarlo.")
            } catch (_: SecurityException) {
                avisar("No se pudo guardar la skill. Android bloqueó el acceso al almacenamiento. Vuelve a intentarlo.")
            } finally {
                perfilEnCurso = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ProgresoDescargaSkill(carga) { avisar("Descarga cancelada.") }
        ListaSkills(catalogo, Modifier.weight(1f), actualizando = comprobandoCatalogo, alActualizar = ::buscarCatalogo, resumen = {
            catalogoActivo?.getOrNull()?.let { activo ->
                ResumenCatalogoSkills(
                    activo, habilitado = !ocupada, comprobando = comprobandoCatalogo,
                    buscar = { pedirAvisoCatalogo(::buscarCatalogo) }, restaurar = ::volverAlIncluido,
                )
            }
        }) { skill ->
            AccionesTarjetaSkill(
                fuente = skill.nombreFuente,
                habilitadas = !ocupada,
                descargar = { pedirAviso(skill, false) { descarga.iniciar(skill.id) } },
                agregar = { pedirAviso(skill, true) { idParaAgregar = skill.id } },
                verEnFuente = {
                    try {
                        contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(skill.enlace)))
                    } catch (_: ActivityNotFoundException) {
                        avisar("No se pudo abrir ${skill.nombreFuente}. Instala un navegador y vuelve a intentarlo.")
                    } catch (_: SecurityException) {
                        avisar("Android no permitió abrir ${skill.nombreFuente}. Abre el repositorio desde tu navegador.")
                    }
                },
            )
        }
    }
    val seleccion = catalogo?.getOrNull()?.skills?.firstOrNull { it.id == idParaAgregar }
    if (seleccion != null) {
        ElegirConfiguracionSkill(seleccion, repositorio, cerrar = { idParaAgregar = null }) { perfil ->
            idParaAgregar = null
            agregarA(perfil, seleccion)
        }
    }
    sinConexion?.let { reintento ->
        DialogoSinConexion(reintento.skill.titulo, cerrar = { sinConexion = null }, reintentar = {
            sinConexion = null
            val perfil = reintento.perfil
            if (perfil == null) descarga.iniciar(reintento.skill.id) else agregarA(perfil, reintento.skill)
        })
    }
    if (catalogoSinConexion) {
        DialogoSinConexionConTexto(
            "No se puede buscar un catálogo nuevo porque el teléfono no tiene conexión.",
            cerrar = { catalogoSinConexion = false },
            reintentar = {
                catalogoSinConexion = false
                buscarCatalogo()
            },
        )
    }
}

private val formatoFechaCatalogo = DateTimeFormatter.ofPattern("dd/MM/uuuu")

private fun fechaCatalogo(fecha: String): String = try {
    LocalDate.parse(fecha).format(formatoFechaCatalogo)
} catch (_: DateTimeParseException) {
    fecha
}

@Composable
private fun ResumenCatalogoSkills(
    activo: CatalogoSkillsActivo,
    habilitado: Boolean,
    comprobando: Boolean,
    buscar: () -> Unit,
    restaurar: () -> Unit,
) {
    Column {
        val edicion = if (activo.catalogo.edicion > 0) " (edición ${activo.catalogo.edicion})" else ""
        Text(
            "Catálogo del ${fechaCatalogo(activo.catalogo.revisadoEl)}$edicion · ${activo.catalogo.skills.size} skills",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Desliza la lista hacia abajo para traer las skills más nuevas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            TextButton(onClick = buscar, enabled = habilitado) { Text("Buscar catálogo nuevo") }
            if (activo.descargado) {
                TextButton(onClick = restaurar, enabled = habilitado) { Text("Volver al catálogo incluido") }
            }
        }
        if (comprobando) {
            Text(
                "Actualizando el catálogo…", Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun AccionesTarjetaSkill(
    fuente: String, habilitadas: Boolean, descargar: () -> Unit, agregar: () -> Unit, verEnFuente: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
        Button(onClick = descargar, enabled = habilitadas) { Text("Descargar") }
        TextButton(onClick = verEnFuente) { Text("Ver en $fuente") }
    }
    FilledTonalButton(onClick = agregar, enabled = habilitadas) { Text("Agregar a una configuración") }
}

@Composable
private fun ElegirConfiguracionSkill(
    skill: SkillCatalogada,
    repositorio: RepositorioPerfiles,
    cerrar: () -> Unit,
    elegir: (Perfil) -> Unit,
) {
    val resultado by produceState<Result<List<Perfil>>?>(null, repositorio) {
        value = try {
            Result.success(repositorio.listar())
        } catch (error: IOException) {
            Result.failure(error)
        } catch (error: SecurityException) {
            Result.failure(error)
        }
    }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Agregar a una configuración") },
        text = {
            val perfiles = resultado?.getOrNull().orEmpty()
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                Text("Elige dónde agregar «${skill.titulo}».")
                when {
                    resultado == null -> Text("Cargando Guardadas…")
                    resultado?.isFailure == true -> Text("No se pudieron leer las configuraciones. Cierra y vuelve a intentarlo.")
                    perfiles.isEmpty() -> Text("Aún no tienes configuraciones guardadas. Crea una desde Inicio.")
                    else -> for (perfil in perfiles) {
                        val agregada = skill.estaAgregada(perfil)
                        TextButton(onClick = { elegir(perfil) }, enabled = !agregada, modifier = Modifier.fillMaxWidth()) {
                            Text(if (agregada) "${perfil.nombre} · Agregada" else perfil.nombre,
                                style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } },
    )
}

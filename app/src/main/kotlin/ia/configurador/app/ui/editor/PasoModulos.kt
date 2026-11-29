package ia.configurador.app.ui.editor

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Desplegable
import ia.configurador.app.ui.Interruptor
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.Formas
import ia.configurador.app.ui.componentes.TarjetaAviso
import ia.configurador.app.ui.componentes.FilaInterruptor
import ia.configurador.app.ui.componentes.FilaMultiple
import ia.configurador.app.ui.componentes.FilaNumero
import ia.configurador.app.ui.componentes.FilaPlegable
import ia.configurador.app.ui.componentes.FilaTexto
import ia.configurador.app.ui.componentes.FilaUnica
import ia.configurador.app.ui.componentes.InsigniaConflictos
import ia.configurador.app.ui.componentes.NivelObligacion
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.app.ui.componentes.TarjetaModulo
import ia.configurador.app.ui.componentes.ValorOpcionUi
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Modulo
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.LugarAviso
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn

@Composable
internal fun PasoModulos(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    revisionAvanzado: Int,
    activarReferencia: (String, String) -> Unit,
    enfoque: EnfoqueAviso?,
    ir: (LugarAviso) -> Unit,
) {
    ConflictosYFaltantes(estado, acciones, activarReferencia, ir)
    val conflictos = estado.resuelta?.conflictos.orEmpty()
    val idsConProblemas = buildSet {
        conflictos.forEach {
            add(it.a.substringBefore('='))
            add(it.b.substringBefore('='))
        }
        estado.resuelta?.faltantes.orEmpty().forEach {
            add(it.origen.substringBefore('='))
            add(it.referencia.substringBefore('='))
        }
    }
    val idsConAvisos = buildSet {
        addAll(idsConProblemas)
        estado.sugerencias.forEach {
            add(it.origen.substringBefore('='))
            add(it.referencia.substringBefore('='))
        }
    }
    val modulos = remember(estado.catalogo) { estado.catalogo.modulos.sortedBy { it.orden } }
    val activasPorModulo = modulos.associate { modulo ->
        modulo.id to modulo.opciones.filter { opcionActiva(it, perfil.selecciones[it.id] ?: it.porDefecto) }
    }
    val opcionEnfocada = (enfoque?.lugar as? LugarAviso.Opcion)?.opcionId
    val reglasEnfocadas = enfoque?.lugar == LugarAviso.Campo("reglasPropias")
    val prioridadesEnfocadas = enfoque?.lugar == LugarAviso.Campo("prioridades")
    val moduloEnfocado = when {
        opcionEnfocada != null -> modulos.find { modulo -> modulo.opciones.any { it.id == opcionEnfocada } }?.id
        reglasEnfocadas -> "propias"
        prioridadesEnfocadas -> "prioridades"
        else -> null
    }
    val primerModulo = modulos.firstOrNull()?.id
    val mostrarModulos: @Composable (List<Modulo>) -> Unit = { lista ->
        for (modulo in lista) {
            key(modulo.id) {
                val (avanzadas, basicas) = modulo.opciones.partition { it.avanzada }
                val activas = activasPorModulo.getValue(modulo.id)
                val ids = modulo.opciones.map { it.id }.toSet()
                val cantidadConflictos = conflictos.count { it.a.substringBefore('=') in ids || it.b.substringBefore('=') in ids }
                var expandida by rememberSaveable { mutableStateOf(modulo.id == primerModulo) }
                val enfocaModulo = enfoque?.takeIf { modulo.id == moduloEnfocado }
                LaunchedEffect(enfocaModulo) { if (enfocaModulo != null) expandida = true }
                val (expandidaAvanzada, cambiarExpansionAvanzada) = recordarExpansionAvanzada(
                    estado.modoAvanzado, revisionAvanzado, avanzadas.any { it.id in idsConAvisos },
                    forzar = enfoque?.takeIf { avanzadas.any { opcion -> opcion.id == opcionEnfocada } }?.numero,
                )
                TarjetaModulo(
                    titulo = if (modulo.id == "prioridades") "Qué manda ante un conflicto" else modulo.titulo,
                    descripcion = modulo.descripcion, icono = iconoCatalogo(modulo.icono),
                    opcionesActivas = activas.size,
                    cantidadConflictos = cantidadConflictos,
                    expandida = expandida, onCambioExpandida = { expandida = it },
                ) {
                    basicas.forEach { opcion ->
                        key(opcion.id) { OpcionConAviso(opcion, perfil, estado.modoAvanzado, acciones, enfoque) }
                    }
                    if (modulo.id == "propias") ReglasPropias(estado, perfil, acciones, enfoque)
                    if (modulo.id == "prioridades") OrdenPrioridades(perfil, acciones, enfoque)
                    if (avanzadas.isNotEmpty()) {
                        SeccionAvanzada(
                            descripcion = "Ajustes de umbrales, archivos y comandos.",
                            cantidad = avanzadas.size,
                            activas = activas.count { it.avanzada },
                            expandida = expandidaAvanzada,
                            onCambioExpandida = cambiarExpansionAvanzada,
                        ) {
                            avanzadas.forEach { opcion ->
                                key(opcion.id) {
                                    OpcionConAviso(opcion, perfil, estado.modoAvanzado, acciones, enfoque) {
                                        if (opcion.id == "terceros.lista") SkillsSubidas(estado, perfil, acciones)
                                    }
                                }
                            }
                        }
                    }
                }
                estado.sugerencias.filter { it.origen.substringBefore('=') in ids }.forEach { sugerencia ->
                    AvisoSugerencia(estado.catalogo, sugerencia, acciones, activarReferencia, ir)
                }
            }
        }
    }
    if (estado.catalogo.categorias.isEmpty()) {
        mostrarModulos(modulos)
    } else {
        val grupos = remember(estado.catalogo) { estado.catalogo.agruparPorCategoria(modulos, Modulo::categoria) }
        val estadoTarjetas = rememberSaveableStateHolder()
        for ((categoria, lista) in grupos) {
            key(categoria.id) {
                val activas = lista.sumOf { activasPorModulo.getValue(it.id).size }
                val ids = lista.flatMap { modulo -> modulo.opciones.map { it.id } }.toSet()
                val cantidadConflictos = conflictos.count { it.a.substringBefore('=') in ids || it.b.substringBefore('=') in ids }
                val abiertaInicialmente = activas > 0 || ids.any { it in idsConProblemas }
                var abierta by rememberSaveable { mutableStateOf<Boolean?>(null) }
                var ultimoEnfoque by rememberSaveable { mutableIntStateOf(0) }
                val enfocaGrupo = enfoque?.takeIf { lista.any { modulo -> modulo.id == moduloEnfocado } }
                LaunchedEffect(abiertaInicialmente, estado.calculando) {
                    // La primera resolución puede llegar después de mostrar el paso.
                    if (!estado.calculando && abierta == null) abierta = abiertaInicialmente
                }
                LaunchedEffect(enfocaGrupo) {
                    if (enfocaGrupo != null && enfocaGrupo.numero != ultimoEnfoque) {
                        abierta = true
                        ultimoEnfoque = enfocaGrupo.numero
                    }
                }
                val total = if (lista.size == 1) "1 módulo" else "${lista.size} módulos"
                val opciones = if (activas == 1) "1 opción activa" else "$activas opciones activas"
                FilaPlegable(
                    titulo = categoria.titulo, resumen = "$total · $opciones",
                    expandida = abierta ?: abiertaInicialmente, onCambio = { abierta = it },
                    insignia = if (cantidadConflictos > 0) ({ InsigniaConflictos(cantidadConflictos) }) else null,
                ) {
                    estadoTarjetas.SaveableStateProvider(categoria.id) { mostrarModulos(lista) }
                }
            }
        }
    }
    if (opcionEnfocada != null && opcionEnfocada in perfil.selecciones &&
        estado.catalogo.opcionDeReferencia(opcionEnfocada) == null
    ) {
        Column(Modifier.enfocarAviso(enfoque, LugarAviso.Opcion(opcionEnfocada))) {
            Text("Opción no disponible")
            TextButton(onClick = { acciones.quitarOpcion(opcionEnfocada) }) { Text("Quitar del perfil") }
        }
    }
    if (modulos.none { it.id == "propias" }) ReglasPropias(estado, perfil, acciones, enfoque)
    if (modulos.none { it.id == "prioridades" }) OrdenPrioridades(perfil, acciones, enfoque)
}

private fun opcionActiva(opcion: Opcion, valor: JsonElement): Boolean {
    val primitivo = valor as? JsonPrimitive
    return when (opcion.tipo) {
        TipoOpcion.INTERRUPTOR -> primitivo?.booleanOrNull == true
        TipoOpcion.UNICA, TipoOpcion.TEXTO -> !primitivo?.contentOrNull.isNullOrEmpty()
        TipoOpcion.MULTIPLE -> (valor as? JsonArray)?.isNotEmpty() == true
        TipoOpcion.NUMERO -> primitivo?.intOrNull != null
    }
}

@Composable
private fun OpcionConAviso(
    opcion: Opcion, perfil: Perfil, modoAvanzado: Boolean, acciones: AccionesEditor, enfoque: EnfoqueAviso?,
    debajo: @Composable () -> Unit = {},
) {
    val lugar = LugarAviso.Opcion(opcion.id)
    val mostrarPorque = perfil.porques.containsKey(opcion.id)
    Column(Modifier.enfocarAviso(enfoque, lugar)) {
        FilaOpcion(opcion, perfil, modoAvanzado || enfoque?.lugar == lugar, acciones)
        debajo()
        if (mostrarPorque) OutlinedTextField(
            perfil.porques[opcion.id].orEmpty(), { acciones.cambiarPorque(opcion.id, it) },
            label = { Text("Porqué personalizado") }, modifier = Modifier.fillMaxWidth(),
        )
    }
}

private object AbrirSkills : ActivityResultContracts.OpenMultipleDocuments() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

@Composable
private fun SkillsSubidas(estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor) {
    val resolver = LocalContext.current.contentResolver
    var verCatalogo by rememberSaveable { mutableStateOf(false) }
    val selector = rememberLauncherForActivityResult(AbrirSkills) { archivos -> acciones.subirSkills(resolver, archivos) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
        // Pedido del usuario: el botón de subir tiene que diferenciarse de los chips de sugerencias de arriba.
        HorizontalDivider(Modifier.padding(top = Espacio.xs))
        Text(
            "¿Ya tienes tus skills en un archivo? Súbelas y van dentro del .zip.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(
            onClick = { selector.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "text/*")) },
            enabled = !estado.subiendoSkills,
            modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
        ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null)
            Spacer(Modifier.width(Espacio.sm))
            Text(if (estado.subiendoSkills) "Leyendo archivos…" else "Subir skills (.zip, .md o .txt)")
        }
        FilledTonalButton(
            onClick = { verCatalogo = true },
            enabled = !estado.subiendoSkills,
            modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null)
            Spacer(Modifier.width(Espacio.sm))
            Text("Buscar en el catálogo")
        }
        for (skill in perfil.skillsTerceros) {
            key(skill.nombre) {
                Surface(
                    Modifier.fillMaxWidth(), shape = Formas.tarjeta,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                        Text(skill.nombre, style = MaterialTheme.typography.titleSmall)
                        if (skill.descripcion.isNotBlank()) Text(skill.descripcion, style = MaterialTheme.typography.bodyMedium)
                        Text(if (skill.archivos.size == 1) "1 archivo" else "${skill.archivos.size} archivos",
                            style = MaterialTheme.typography.labelMedium)
                        if (skill.traeScripts) Text("Trae scripts: revísalos", color = MaterialTheme.colorScheme.tertiary)
                        Interruptor("Incluir en el zip", skill.incluirEnZip,
                            { acciones.incluirSkill(skill.nombre, it) }, Modifier.fillMaxWidth())
                        TextButton(onClick = { acciones.quitarSkill(skill.nombre) }) { Text("Quitar") }
                    }
                }
            }
        }
        estado.avisosSkills.forEach { TarjetaAviso(it) }
    }
    if (verCatalogo) {
        val nombresIa = remember(estado.catalogo) { estado.catalogo.ias.associate { it.destino to it.nombre } }
        HojaCatalogoSkills(perfil, nombresIa, acciones.agregarSkillCatalogo, cerrar = { verCatalogo = false })
    }
}

@Composable
private fun FilaOpcion(opcion: Opcion, perfil: Perfil, modoAvanzado: Boolean, acciones: AccionesEditor) {
    val valor = perfil.selecciones[opcion.id] ?: opcion.porDefecto
    val primitivo = valor as? JsonPrimitive
    val valores = opcion.valores.map { ValorOpcionUi(it.id, it.titulo, it.ayuda) }
    val obligacion = (perfil.obligaciones[opcion.id] ?: opcion.obligacion).toNivel()
    val cambiarObligacion: (NivelObligacion) -> Unit = { acciones.cambiarObligacion(opcion.id, it.toObligacion()) }
    val cambiar: (JsonElement) -> Unit = { acciones.cambiarOpcion(opcion.id, it) }
    val ejemplo = opcion.reglas.firstOrNull()?.texto
        ?: opcion.valores.firstNotNullOfOrNull { it.reglas.firstOrNull()?.texto }
    val ayuda = listOfNotNull(opcion.ayuda, ejemplo?.let { "Ejemplo de regla · $it" }).joinToString("\n\n")
    when (opcion.tipo) {
        TipoOpcion.INTERRUPTOR -> FilaInterruptor(
            opcion.titulo, ayuda, primitivo?.booleanOrNull == true, { cambiar(JsonPrimitive(it)) },
            mostrarObligacion = modoAvanzado,
            obligacion = obligacion, onCambioObligacion = cambiarObligacion,
        )
        TipoOpcion.UNICA -> FilaUnica(
            opcion.titulo, ayuda, valores + ValorOpcionUi("", "Sin selección"), primitivo?.contentOrNull.orEmpty(),
            { cambiar(if (it.isEmpty()) JsonNull else JsonPrimitive(it)) },
            mostrarObligacion = modoAvanzado,
            obligacion = obligacion, onCambioObligacion = cambiarObligacion,
        )
        TipoOpcion.MULTIPLE -> FilaMultiple(
            opcion.titulo, ayuda, valores, (valor as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull },
            { cambiar(JsonArray(it.map(::JsonPrimitive))) },
            mostrarObligacion = modoAvanzado,
            obligacion = obligacion, onCambioObligacion = cambiarObligacion,
        )
        TipoOpcion.NUMERO -> {
            val numero = primitivo?.intOrNull
            val minimo = opcion.minimo ?: Int.MIN_VALUE
            val maximo = opcion.maximo ?: Int.MAX_VALUE
            val inicial = (opcion.porDefecto as? JsonPrimitive)?.intOrNull ?: 0.coerceIn(minimo, maximo)
            FilaNumero(
                opcion.titulo, ayuda, numero ?: inicial,
                minimo, maximo, { cambiar(JsonPrimitive(it)) },
                paso = opcion.paso ?: 1,
                mostrarObligacion = modoAvanzado,
                obligacion = obligacion, onCambioObligacion = cambiarObligacion, habilitada = numero != null,
            )
            TextButton(onClick = { cambiar(if (numero == null) JsonPrimitive(inicial) else JsonNull) }) {
                Text(if (numero == null) "Activar valor" else "Quitar valor")
            }
        }
        TipoOpcion.TEXTO -> FilaTexto(
            opcion.titulo, opcion.ayuda, primitivo?.contentOrNull.orEmpty(), opcion.ejemplo.orEmpty(), { cambiar(JsonPrimitive(it)) },
            sugerencias = opcion.sugerencias, onAlternarSugerencia = { acciones.alternarSugerenciaOpcion(opcion.id, it) },
            mostrarObligacion = modoAvanzado,
            obligacion = obligacion, onCambioObligacion = cambiarObligacion,
        )
    }
}

@Composable
private fun ReglasPropias(estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor, enfoque: EnfoqueAviso?) {
    var dialogo by rememberSaveable { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
        Text("Tus reglas", style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.enfocarAviso(enfoque, LugarAviso.Campo("reglasPropias")))
        for (regla in perfil.reglasPropias) {
            key(regla.id) {
                Text(regla.texto)
                val seccion = estado.catalogo.secciones.find { it.id == regla.seccion }?.titulo ?: "Sección no disponible"
                Text("$seccion · ${regla.obligacion.toNivel().etiqueta}", style = MaterialTheme.typography.labelMedium)
                FlowRow {
                    TextButton(onClick = { acciones.limpiarAvisoRegla(); dialogo = regla.id }) { Text("Editar") }
                    TextButton(onClick = { acciones.borrarRegla(regla.id) }) { Text("Borrar") }
                }
            }
        }
        TextButton(onClick = { acciones.limpiarAvisoRegla(); dialogo = "" }) { Text("Agregar regla") }
    }
    val id = dialogo
    if (id != null) {
        val regla = perfil.reglasPropias.find { it.id == id }
        key(id) {
            DialogoRegla(estado.catalogo, regla, estado.avisoReglaPropia, acciones.limpiarAvisoRegla,
                onCerrar = { dialogo = null; acciones.limpiarAvisoRegla() }, onGuardar = { texto, seccion, obligacion, porque ->
                    if (regla == null) acciones.agregarRegla(texto, seccion, obligacion)
                    else acciones.editarRegla(regla.copy(texto = texto, seccion = seccion, obligacion = obligacion, porque = porque))
                },
            )
        }
    }
}

@Composable
private fun DialogoRegla(
    catalogo: Catalogo,
    regla: ReglaPropia?,
    error: Aviso?,
    limpiarError: () -> Unit,
    onCerrar: () -> Unit,
    onGuardar: suspend (String, String, Obligacion, String?) -> Aviso?,
) {
    val alcance = rememberCoroutineScope()
    val secciones = remember(catalogo) { catalogo.secciones.sortedBy { it.orden }.map { it.id to it.titulo } }
    var texto by rememberSaveable { mutableStateOf(regla?.texto.orEmpty()) }
    var seccion by rememberSaveable {
        mutableStateOf(regla?.seccion ?: (secciones.find { it.first == "propias" } ?: secciones.first()).first)
    }
    var obligacion by rememberSaveable { mutableStateOf(regla?.obligacion ?: Obligacion.SIEMPRE) }
    var porque by rememberSaveable { mutableStateOf(regla?.porque.orEmpty()) }
    var guardando by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!guardando) onCerrar() },
        title = { Text(if (regla == null) "Agregar regla" else "Editar regla") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(top = Espacio.xs),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm)
            ) {
                OutlinedTextField(
                    texto, { texto = it; limpiarError() }, label = { Text("Texto de la regla") }, minLines = 2,
                    enabled = !guardando, isError = error != null, modifier = Modifier.fillMaxWidth(),
                    supportingText = error?.let { aviso ->
                        { Text("${aviso.quePaso}\nPor qué: ${aviso.porque}\nCómo arreglarlo: ${aviso.comoSeArregla}") }
                    },
                )
                if (regla?.porque != null) OutlinedTextField(
                    porque, { porque = it; limpiarError() }, label = { Text("Porqué") },
                    enabled = !guardando, modifier = Modifier.fillMaxWidth(),
                )
                Desplegable("Sección", secciones.find { it.first == seccion }?.second ?: seccion, secciones) { seccion = it; limpiarError() }
                Desplegable("Obligación", obligacion.toNivel().etiqueta, Obligacion.entries.map { it to it.toNivel().etiqueta }) {
                    obligacion = it
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                guardando = true
                alcance.launch {
                    val rechazo = onGuardar(texto.trim(), seccion, obligacion, porque.trim().ifEmpty { null })
                    guardando = false
                    if (rechazo == null) onCerrar()
                }
            }, enabled = texto.isNotBlank() && !guardando) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !guardando) { Text("Cancelar") } },
    )
}

private fun Obligacion.toNivel(): NivelObligacion = NivelObligacion.valueOf(name)
private fun NivelObligacion.toObligacion(): Obligacion = Obligacion.valueOf(name)

package ia.configurador.app.ui.editor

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Desplegable
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.FilaInterruptor
import ia.configurador.app.ui.componentes.FilaMultiple
import ia.configurador.app.ui.componentes.FilaNumero
import ia.configurador.app.ui.componentes.FilaTexto
import ia.configurador.app.ui.componentes.FilaUnica
import ia.configurador.app.ui.componentes.NivelObligacion
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.app.ui.componentes.TarjetaModulo
import ia.configurador.app.ui.componentes.ValorOpcionUi
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.TipoOpcion
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

@Composable
internal fun PasoModulos(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    revisionAvanzado: Int,
    activarReferencia: (String) -> Unit,
) {
    ConflictosYFaltantes(estado, acciones, activarReferencia)
    val conflictos = estado.resuelta?.conflictos.orEmpty()
    val idsConAvisos = buildSet {
        conflictos.forEach {
            add(it.a.substringBefore('='))
            add(it.b.substringBefore('='))
        }
        estado.resuelta?.faltantes.orEmpty().forEach {
            add(it.origen.substringBefore('='))
            add(it.referencia.substringBefore('='))
        }
        estado.sugerencias.forEach {
            add(it.origen.substringBefore('='))
            add(it.referencia.substringBefore('='))
        }
    }
    val modulos = estado.catalogo.modulos.sortedBy { it.orden }
    for ((indice, modulo) in modulos.withIndex()) {
        key(modulo.id) {
            val (avanzadas, basicas) = modulo.opciones.partition { it.avanzada }
            val activas = modulo.opciones.filter { opcionActiva(it, perfil.selecciones[it.id] ?: it.porDefecto) }
            val ids = modulo.opciones.map { it.id }.toSet()
            val cantidadConflictos = conflictos.count { it.a.substringBefore('=') in ids || it.b.substringBefore('=') in ids }
            var expandida by rememberSaveable { mutableStateOf(indice == 0) }
            val (expandidaAvanzada, cambiarExpansionAvanzada) = recordarExpansionAvanzada(
                estado.modoAvanzado, revisionAvanzado, avanzadas.any { it.id in idsConAvisos },
            )
            TarjetaModulo(
                titulo = modulo.titulo, descripcion = modulo.descripcion, icono = iconoCatalogo(modulo.icono),
                opcionesActivas = activas.size,
                cantidadConflictos = cantidadConflictos,
                expandida = expandida, onCambioExpandida = { expandida = it },
            ) {
                basicas.forEach { opcion ->
                    key(opcion.id) { FilaOpcion(opcion, perfil, estado.modoAvanzado, acciones) }
                }
                if (modulo.id == "propias") ReglasPropias(estado.catalogo, perfil, acciones)
                if (avanzadas.isNotEmpty()) {
                    SeccionAvanzada(
                        descripcion = "Ajustes de umbrales, archivos y comandos.",
                        cantidad = avanzadas.size,
                        activas = activas.count { it.avanzada },
                        expandida = expandidaAvanzada,
                        onCambioExpandida = cambiarExpansionAvanzada,
                    ) {
                        avanzadas.forEach { opcion ->
                            key(opcion.id) { FilaOpcion(opcion, perfil, estado.modoAvanzado, acciones) }
                        }
                    }
                }
            }
            estado.sugerencias.filter { it.origen.substringBefore('=') in ids }.forEach { sugerencia ->
                AvisoSugerencia(estado.catalogo, sugerencia, acciones, activarReferencia)
            }
        }
    }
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
            opcion.titulo, ayuda, primitivo?.contentOrNull.orEmpty(), opcion.ejemplo.orEmpty(), { cambiar(JsonPrimitive(it)) },
            mostrarObligacion = modoAvanzado,
            obligacion = obligacion, onCambioObligacion = cambiarObligacion,
        )
    }
}

@Composable
private fun ReglasPropias(catalogo: Catalogo, perfil: Perfil, acciones: AccionesEditor) {
    var dialogo by rememberSaveable { mutableStateOf<String?>(null) }
    for (regla in perfil.reglasPropias) {
        key(regla.id) {
            Text(regla.texto)
            val seccion = catalogo.secciones.find { it.id == regla.seccion }?.titulo ?: regla.seccion
            Text("$seccion · ${regla.obligacion.toNivel().etiqueta}", style = MaterialTheme.typography.labelMedium)
            FlowRow {
                TextButton(onClick = { dialogo = regla.id }) { Text("Editar") }
                TextButton(onClick = { acciones.borrarRegla(regla.id) }) { Text("Borrar") }
            }
        }
    }
    TextButton(onClick = { dialogo = "" }) { Text("Agregar regla") }

    val id = dialogo
    if (id != null) {
        val regla = perfil.reglasPropias.find { it.id == id }
        key(id) {
            DialogoRegla(catalogo, regla, onCerrar = { dialogo = null }, onGuardar = { texto, seccion, obligacion ->
                if (regla == null) acciones.agregarRegla(texto, seccion, obligacion)
                else acciones.editarRegla(regla.copy(texto = texto, seccion = seccion, obligacion = obligacion))
            })
        }
    }
}

@Composable
private fun DialogoRegla(
    catalogo: Catalogo,
    regla: ReglaPropia?,
    onCerrar: () -> Unit,
    onGuardar: suspend (String, String, Obligacion) -> String?,
) {
    val alcance = rememberCoroutineScope()
    val secciones = remember(catalogo) { catalogo.secciones.sortedBy { it.orden }.map { it.id to it.titulo } }
    var texto by rememberSaveable { mutableStateOf(regla?.texto.orEmpty()) }
    var seccion by rememberSaveable {
        mutableStateOf(regla?.seccion ?: (secciones.find { it.first == "propias" } ?: secciones.first()).first)
    }
    var obligacion by rememberSaveable { mutableStateOf(regla?.obligacion ?: Obligacion.SIEMPRE) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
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
                    texto, { texto = it; error = null }, label = { Text("Texto de la regla") }, minLines = 2,
                    enabled = !guardando, isError = error != null, modifier = Modifier.fillMaxWidth(),
                )
                Desplegable("Sección", secciones.find { it.first == seccion }?.second ?: seccion, secciones) { seccion = it }
                Desplegable("Obligación", obligacion.toNivel().etiqueta, Obligacion.entries.map { it to it.toNivel().etiqueta }) {
                    obligacion = it
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                guardando = true
                alcance.launch {
                    val rechazo = onGuardar(texto.trim(), seccion, obligacion)
                    guardando = false
                    if (rechazo == null) onCerrar() else error = rechazo
                }
            }, enabled = texto.isNotBlank() && !guardando) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !guardando) { Text("Cancelar") } },
    )
}

private fun Obligacion.toNivel(): NivelObligacion = NivelObligacion.valueOf(name)
private fun NivelObligacion.toObligacion(): Obligacion = Obligacion.valueOf(name)

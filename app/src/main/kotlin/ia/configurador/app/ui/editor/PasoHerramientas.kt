package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Desplegable
import ia.configurador.app.ui.Interruptor
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.FilaPlegable
import ia.configurador.app.ui.componentes.ModoSeleccion
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.app.ui.componentes.TarjetaSeleccionable
import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.LugarAviso

@Composable
internal fun PasoHerramientas(
    estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor, revisionAvanzado: Int, enfoque: EnfoqueAviso?,
) {
    estado.catalogo.herramientas.forEach { herramienta ->
        key(herramienta.id) {
            val seleccion = perfil.herramientas.find { it.id == herramienta.id }
            val lugar = LugarAviso.Herramienta(herramienta.id)
            val (expandida, cambiarExpansion) = recordarExpansionAvanzada(
                estado.modoAvanzado, revisionAvanzado, forzar = enfoque?.takeIf { it.lugar == lugar }?.numero,
            )
            Column {
                TarjetaSeleccionable(
                    herramienta.nombre, herramienta.descripcion, Icons.Outlined.Extension,
                    seleccionada = seleccion != null, modo = ModoSeleccion.MULTIPLE,
                    modifier = Modifier.enfocarAviso(enfoque, lugar),
                    onClick = { acciones.alternarHerramienta(herramienta.id) },
                )
                if (seleccion != null) ConfigurarHerramienta(herramienta, seleccion, expandida, cambiarExpansion, acciones)
            }
        }
    }
    val lugar = enfoque?.lugar as? LugarAviso.Herramienta
    if (lugar != null && estado.catalogo.herramientas.none { it.id == lugar.herramientaId } &&
        perfil.herramientas.any { it.id == lugar.herramientaId }
    ) {
        Column(Modifier.enfocarAviso(enfoque, lugar)) {
            Text("Herramienta no disponible")
            TextButton(onClick = { acciones.alternarHerramienta(lugar.herramientaId) }) { Text("Quitar del perfil") }
        }
    }
    TablaDelegacion(estado, perfil, acciones, enfoque)
}

@Composable
private fun ConfigurarHerramienta(
    herramienta: Herramienta,
    seleccion: HerramientaPerfil,
    expandida: Boolean,
    cambiarExpansion: (Boolean) -> Unit,
    acciones: AccionesEditor,
) {
    val id = herramienta.id
    val modeloEfectivo = seleccion.modeloFijo ?: herramienta.modeloFijo
    val nivelesFijos = herramienta.modelos.filter { modeloEfectivo == null || it.id == modeloEfectivo }
        .flatMap { it.razonamientos }.distinct()
    val modelos = herramienta.modelos.map { it.id to it.nombre }
    val modeloCatalogo = herramienta.modelos.find { it.id == herramienta.modeloFijo }?.nombre
    val modeloPorDefecto: Pair<String?, String> = null to (modeloCatalogo?.let { "Del catálogo ($it)" } ?: "Sin modelo fijo")
    val razonamientoCatalogo = herramienta.razonamientoFijo
    val razonamientoEfectivo = seleccion.razonamientoFijo ?: razonamientoCatalogo
    val niveles: List<Pair<String?, String>> = buildList {
        if (razonamientoCatalogo == null || razonamientoCatalogo in nivelesFijos) {
            add(null to (razonamientoCatalogo?.let { "Del catálogo ($it)" } ?: "Sin razonamiento fijo"))
        }
        addAll(nivelesFijos.map { it to it })
    }
    val usos = seleccion.usos.ifEmpty { herramienta.usosSugeridos }
    val ajustesFijosActivos = listOf(modeloEfectivo, razonamientoEfectivo).count { !it.isNullOrBlank() }
    val ajustesPorCasoActivos = usos.count { it.modelo.isNotBlank() } + usos.count { it.razonamiento.isNotBlank() }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            Interruptor("Incluir cómo instalarla", seleccion.instalar, { acciones.cambiarInstalacion(id, it) }, Modifier.fillMaxWidth())
            Desplegable("Modo", etiquetaModo(seleccion.modo), ModoHerramienta.entries.map { it to etiquetaModo(it) }) {
                acciones.cambiarModoHerramienta(id, it)
            }
            SeccionAvanzada(
                titulo = "Modelo y razonamiento",
                descripcion = "Elige ajustes fijos o por caso de uso.",
                cantidad = 2 + 2 * usos.size,
                activas = ajustesFijosActivos + ajustesPorCasoActivos,
                expandida = expandida,
                onCambioExpandida = cambiarExpansion,
            ) {
                Desplegable(
                    "Modelo fijo", seleccion.modeloFijo?.let { elegido -> modelos.find { it.first == elegido }?.second ?: elegido }
                        ?: modeloPorDefecto.second,
                    listOf(modeloPorDefecto) + modelos,
                ) { acciones.cambiarModeloFijo(id, it) }
                Desplegable(
                    "Razonamiento fijo", seleccion.razonamientoFijo ?: niveles.firstOrNull { it.first == null }?.second
                        ?: razonamientoCatalogo.orEmpty(), niveles,
                ) { acciones.cambiarRazonamientoFijo(id, it) }

                OutlinedTextField(
                    seleccion.notas, { acciones.cambiarNotas(id, it) }, label = { Text("Notas de la herramienta") },
                    supportingText = { Text("Algo que la IA tiene que saber de esta herramienta en tu equipo, por ejemplo: «solo para el backend».") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (usos.isNotEmpty()) {
                    Text("Usos por caso", style = MaterialTheme.typography.titleMedium)
                    for ((indice, uso) in usos.withIndex()) {
                        key(indice) {
                            var abierta by rememberSaveable { mutableStateOf(false) }
                            val modelo = herramienta.modelos.find { it.id == uso.modelo }
                            val nombreModelo = modelo?.nombre ?: uso.modelo
                            FilaPlegable(
                                titulo = uso.caso.ifBlank { "Caso sin nombre" },
                                resumen = listOf(nombreModelo, uso.razonamiento).filter(String::isNotBlank).joinToString(" · "),
                                expandida = abierta, onCambio = { abierta = it },
                            ) {
                                CampoTexto("Caso de uso", uso.caso) { acciones.cambiarCasoUso(id, indice, it) }
                                Desplegable("Modelo", nombreModelo, modelos) {
                                    acciones.cambiarModeloUso(id, indice, it)
                                }
                                Desplegable("Razonamiento", uso.razonamiento, modelo?.razonamientos.orEmpty().map { it to it }) {
                                    acciones.cambiarRazonamientoUso(id, indice, it)
                                }
                                CampoTexto("Nota del caso", uso.nota.orEmpty()) { acciones.cambiarNotaUso(id, indice, it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun etiquetaModo(modo: ModoHerramienta): String = when (modo) {
    ModoHerramienta.SOLO_LECTURA -> "Solo lectura"
    ModoHerramienta.ESCRIBE -> "Escritura"
}

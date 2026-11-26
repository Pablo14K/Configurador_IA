package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Desplegable
import ia.configurador.app.ui.Interruptor
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.ModoSeleccion
import ia.configurador.app.ui.componentes.TarjetaSeleccionable
import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Perfil

@Composable
internal fun PasoHerramientas(estado: EstadoEditor, perfil: Perfil, acciones: AccionesEditor) {
    estado.catalogo.herramientas.forEach { herramienta ->
        key(herramienta.id) {
            val seleccion = perfil.herramientas.find { it.id == herramienta.id }
            TarjetaSeleccionable(
                herramienta.nombre, herramienta.descripcion, Icons.Outlined.Extension,
                seleccionada = seleccion != null, modo = ModoSeleccion.MULTIPLE,
                onClick = { acciones.alternarHerramienta(herramienta.id) },
            )
            if (seleccion != null) ConfigurarHerramienta(herramienta, seleccion, estado.modoAvanzado, acciones)
        }
    }
}

@Composable
private fun ConfigurarHerramienta(
    herramienta: Herramienta,
    seleccion: HerramientaPerfil,
    modoAvanzado: Boolean,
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
    val niveles: List<Pair<String?, String>> = buildList {
        if (razonamientoCatalogo == null || razonamientoCatalogo in nivelesFijos) {
            add(null to (razonamientoCatalogo?.let { "Del catálogo ($it)" } ?: "Sin razonamiento fijo"))
        }
        addAll(nivelesFijos.map { it to it })
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            Interruptor("Incluir cómo instalarla", seleccion.instalar, { acciones.cambiarInstalacion(id, it) }, Modifier.fillMaxWidth())
            Desplegable("Modo", etiquetaModo(seleccion.modo), ModoHerramienta.entries.map { it to etiquetaModo(it) }) {
                acciones.cambiarModoHerramienta(id, it)
            }
            Desplegable(
                "Modelo fijo", seleccion.modeloFijo?.let { elegido -> modelos.find { it.first == elegido }?.second ?: elegido }
                    ?: modeloPorDefecto.second,
                listOf(modeloPorDefecto) + modelos,
            ) { acciones.cambiarModeloFijo(id, it) }
            Desplegable(
                "Razonamiento fijo", seleccion.razonamientoFijo ?: niveles.firstOrNull { it.first == null }?.second
                    ?: razonamientoCatalogo.orEmpty(), niveles,
            ) { acciones.cambiarRazonamientoFijo(id, it) }

            val usos = seleccion.usos.ifEmpty { herramienta.usosSugeridos }
            if (usos.isNotEmpty()) {
                Text("Usos por caso", style = MaterialTheme.typography.titleMedium)
                if (!modoAvanzado) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                        Text("Caso", Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium)
                        Text("Modelo", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("Nivel", Modifier.weight(0.6f), style = MaterialTheme.typography.labelMedium)
                    }
                }
                for ((indice, uso) in usos.withIndex()) {
                    key(indice) {
                        HorizontalDivider()
                        val modelo = herramienta.modelos.find { it.id == uso.modelo }
                        if (modoAvanzado) {
                            Text(uso.caso, style = MaterialTheme.typography.titleSmall)
                            Desplegable("Modelo", modelo?.nombre ?: uso.modelo, modelos) {
                                acciones.cambiarModeloUso(id, indice, it)
                            }
                            Desplegable("Razonamiento", uso.razonamiento, modelo?.razonamientos.orEmpty().map { it to it }) {
                                acciones.cambiarRazonamientoUso(id, indice, it)
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                                Text(uso.caso, Modifier.weight(1.5f), style = MaterialTheme.typography.bodySmall)
                                Text(modelo?.nombre ?: uso.modelo, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text(uso.razonamiento, Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        uso.nota?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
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

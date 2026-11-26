package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.Casilla
import ia.configurador.app.ui.Desplegable
import ia.configurador.app.ui.Interruptor
import ia.configurador.app.ui.componentes.ArchivoVistaPrevia
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.app.ui.componentes.VistaPreviaArchivo
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.Perfil

@Composable
internal fun PasoVistaPrevia(estado: EstadoEditor, acciones: AccionesEditor, modifier: Modifier = Modifier) {
    var indice by rememberSaveable { mutableIntStateOf(0) }
    val exportacion = estado.exportacion
    val archivos = remember(exportacion) {
        exportacion?.archivos.orEmpty().map {
            ArchivoVistaPrevia(it.ruta, it.contenido, exportacion?.tokensPorArchivo?.get(it.ruta) ?: 0)
        }
    }
    VistaPreviaArchivo(
        archivos = archivos,
        indiceSeleccionado = indice,
        onSeleccionarArchivo = { indice = it },
        onCopiar = { acciones.copiar(it.ruta, it.contenido) },
        modifier = modifier,
    )
}

@Composable
internal fun PasoExportar(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    revisionAvanzado: Int,
    exportando: Boolean,
) {
    val opciones = perfil.exportacion
    val (expandida, cambiarExpansion) = recordarExpansionAvanzada(estado.modoAvanzado, revisionAvanzado)
    val nombreValido = perfil.nombre.isNotBlank()
    val hayArchivos = !estado.exportacion?.archivos.isNullOrEmpty()
    val habilitado = nombreValido && hayArchivos && !estado.calculando && !exportando

    OutlinedTextField(
        value = opciones.nombreZip, onValueChange = acciones.cambiarNombreZip,
        label = { Text("Nombre del ZIP") }, placeholder = { Text(Slug.de(perfil.nombre)) },
        suffix = { Text(".zip") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    if (!nombreValido) Text("Ponle un nombre a la configuración en el paso IA.", color = MaterialTheme.colorScheme.error)
    if (!hayArchivos && !estado.calculando) Text("Incluye al menos un archivo en las opciones avanzadas para crear el ZIP.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
        Button(onClick = acciones.guardarZip, enabled = habilitado) { Text("Guardar .zip") }
        OutlinedButton(onClick = acciones.compartirZip, enabled = habilitado) { Text("Compartir") }
    }
    SeccionAvanzada(
        descripcion = "Elige el instalador y los archivos del ZIP.",
        cantidad = 3 + estado.rutasExportables.size,
        activas = 1 + listOf(opciones.incluirPerfil, opciones.incluirPorques).count { it } +
            estado.rutasExportables.count { it !in opciones.excluidos },
        expandida = expandida,
        onCambioExpandida = cambiarExpansion,
    ) {
        Desplegable(
            "Formato del instalador", etiquetaFormato(opciones.instalador),
            FormatoInstalador.entries.map { it to etiquetaFormato(it) }, acciones.cambiarFormatoInstalador,
        )
        Interruptor("Incluir perfil", opciones.incluirPerfil, acciones.cambiarIncluirPerfil, Modifier.fillMaxWidth())
        Interruptor("Incluir porqués", opciones.incluirPorques, acciones.cambiarIncluirPorques, Modifier.fillMaxWidth())
        Text("Archivos del ZIP", style = MaterialTheme.typography.titleMedium)
        for (ruta in estado.rutasExportables) {
            Casilla(ruta, ruta !in opciones.excluidos) { acciones.alternarArchivo(ruta) }
        }
    }
}

private fun etiquetaFormato(formato: FormatoInstalador): String = when (formato) {
    FormatoInstalador.GUIA -> "Guía"
    FormatoInstalador.SCRIPTS -> "Scripts"
    FormatoInstalador.AMBOS -> "Guía y scripts"
}

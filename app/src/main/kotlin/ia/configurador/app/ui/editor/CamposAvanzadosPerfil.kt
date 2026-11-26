package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import ia.configurador.app.ui.componentes.SeccionAvanzada
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.LugarAviso

@Composable
internal fun CamposAvanzadosPerfil(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    revisionAvanzado: Int,
    enfoque: EnfoqueAviso?,
) {
    val variables = LugarAviso.Campo("variables")
    val prioridades = LugarAviso.Campo("prioridades")
    val delegacion = LugarAviso.Campo("delegacion")
    val (expandida, cambiarExpansion) = recordarExpansionAvanzada(
        estado.modoAvanzado, revisionAvanzado,
        forzar = enfoque?.takeIf { it.lugar in listOf(variables, prioridades, delegacion) || it.lugar is LugarAviso.Seccion }?.numero,
    )
    SeccionAvanzada(
        titulo = "Ajustes del perfil",
        descripcion = "Edita las variables y el texto que se incorpora al archivo de reglas.",
        cantidad = 3,
        activas = listOf(perfil.variables.isNotEmpty(), perfil.prioridades.isNotEmpty(), perfil.delegacion.isNotEmpty())
            .count { it },
        expandida = expandida,
        onCambioExpandida = cambiarExpansion,
    ) {
        EncabezadoCampo("Variables", enfoque, variables)
        perfil.variables.forEach { (clave, valor) ->
            key(clave) {
                CampoTexto("Valor de «$clave»", valor) { acciones.cambiarVariables(perfil.variables + (clave to it)) }
                TextButton(onClick = { acciones.cambiarVariables(perfil.variables - clave) }) { Text("Quitar «$clave»") }
            }
        }
        var clave by rememberSaveable { mutableStateOf("") }
        var valor by rememberSaveable { mutableStateOf("") }
        CampoTexto("Nombre de la variable", clave) { clave = it }
        CampoTexto("Valor", valor) { valor = it }
        TextButton(enabled = clave.isNotBlank() && clave.trim() !in perfil.variables, onClick = {
            acciones.cambiarVariables(perfil.variables + (clave.trim() to valor))
            clave = ""
            valor = ""
        }) { Text("Agregar variable") }

        EncabezadoCampo("Prioridades", enfoque, prioridades)
        perfil.prioridades.forEachIndexed { indice, texto ->
            CampoTexto("Prioridad ${indice + 1}", texto) {
                acciones.cambiarPrioridades(perfil.prioridades.toMutableList().apply { set(indice, it) })
            }
            TextButton(onClick = {
                acciones.cambiarPrioridades(perfil.prioridades.toMutableList().apply { removeAt(indice) })
            }) { Text("Quitar prioridad ${indice + 1}") }
        }
        TextButton(onClick = { acciones.cambiarPrioridades(perfil.prioridades + "") }) { Text("Agregar prioridad") }

        EncabezadoCampo("Delegación", enfoque, delegacion)
        perfil.delegacion.forEachIndexed { indice, fila ->
            fun cambiar(nueva: FilaDelegacion) {
                acciones.cambiarDelegacion(perfil.delegacion.toMutableList().apply { set(indice, nueva) })
            }
            Text("Fila ${indice + 1}", style = MaterialTheme.typography.titleSmall)
            CampoTexto("Situación", fila.situacion) { cambiar(fila.copy(situacion = it)) }
            CampoTexto("Quién", fila.quien) { cambiar(fila.copy(quien = it)) }
            CampoTexto("Modelo", fila.modelo) { cambiar(fila.copy(modelo = it)) }
            CampoTexto("Razonamiento", fila.razonamiento) { cambiar(fila.copy(razonamiento = it)) }
            CampoTexto("Nota", fila.nota) { cambiar(fila.copy(nota = it)) }
            TextButton(onClick = {
                acciones.cambiarDelegacion(perfil.delegacion.toMutableList().apply { removeAt(indice) })
            }) { Text("Quitar fila ${indice + 1}") }
        }
        TextButton(onClick = { acciones.cambiarDelegacion(perfil.delegacion + FilaDelegacion("", "")) }) {
            Text("Agregar fila")
        }

        val seccionNoDisponible = (enfoque?.lugar as? LugarAviso.Seccion)?.takeIf { lugar ->
            lugar.seccionId in perfil.ediciones && estado.catalogo.secciones.none { it.id == lugar.seccionId }
        }
        if (seccionNoDisponible != null) {
            Column(Modifier.enfocarAviso(enfoque, seccionNoDisponible)) {
                Text("Texto de una sección no disponible")
                Text(perfil.ediciones.getValue(seccionNoDisponible.seccionId))
                TextButton(onClick = { acciones.cambiarEdicion(seccionNoDisponible.seccionId, "") }) { Text("Quitar edición") }
            }
        }
        for (seccion in estado.catalogo.secciones.sortedBy { it.orden }) {
            key(seccion.id) {
                val lugar = LugarAviso.Seccion(seccion.id)
                if (seccion.id in perfil.ediciones || enfoque?.lugar == lugar) {
                    Column(Modifier.enfocarAviso(enfoque, lugar)) {
                        CampoTexto("Texto de «${seccion.titulo}»", perfil.ediciones[seccion.id].orEmpty()) {
                            acciones.cambiarEdicion(seccion.id, it)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EncabezadoCampo(titulo: String, enfoque: EnfoqueAviso?, lugar: LugarAviso) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.enfocarAviso(enfoque, lugar))
}

@Composable
private fun CampoTexto(etiqueta: String, valor: String, cambiar: (String) -> Unit) {
    OutlinedTextField(valor, cambiar, label = { Text(etiqueta) }, modifier = Modifier.fillMaxWidth())
}

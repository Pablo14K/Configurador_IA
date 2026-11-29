package ia.configurador.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.datos.Tema
import ia.configurador.app.datos.ValoresAjustes
import ia.configurador.app.estado.AjustesViewModel
import ia.configurador.app.ui.componentes.Espacio

data class AccionesAjustes(
    val cambiarTema: (Tema) -> Unit = {},
    val cambiarColorDinamico: (Boolean) -> Unit = {},
    val cambiarModoAvanzado: (Boolean) -> Unit = {},
    val cambiarAvisoInternetSkills: (Boolean) -> Unit = {},
    val abrirModelos: () -> Unit = {},
    val verBienvenida: () -> Unit = {},
)

@Composable
fun PantallaAjustes(viewModel: AjustesViewModel, abrirModelos: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    estado?.let {
        ContenidoAjustes(it, viewModel.version, AccionesAjustes(
            cambiarTema = { tema -> viewModel.cambiarTema(tema) },
            cambiarColorDinamico = { activar -> viewModel.cambiarColorDinamico(activar) },
            cambiarModoAvanzado = { activar -> viewModel.cambiarModoAvanzado(activar) },
            cambiarAvisoInternetSkills = { activar -> viewModel.cambiarAvisoInternetSkills(activar) },
            abrirModelos = abrirModelos,
            verBienvenida = viewModel::verBienvenidaOtraVez,
        ))
    }
}

@Composable
fun ContenidoAjustes(estado: ValoresAjustes, version: String, acciones: AccionesAjustes) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        TituloPantalla("Ajustes")
        Desplegable("Tema", estado.tema.etiqueta, Tema.entries.map { it to it.etiqueta }, acciones.cambiarTema)
        Interruptor("Color dinámico", estado.colorDinamico, acciones.cambiarColorDinamico, Modifier.fillMaxWidth())
        Interruptor("Modo avanzado por defecto", estado.modoAvanzado, acciones.cambiarModoAvanzado, Modifier.fillMaxWidth())
        Interruptor(
            "Avisar que se necesita Internet antes de descargar una skill", estado.avisoInternetSkills,
            acciones.cambiarAvisoInternetSkills, Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = acciones.abrirModelos, modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
        ) { Text("Modelos propios") }
        HorizontalDivider()
        Text("Acerca de", style = MaterialTheme.typography.titleMedium)
        Text("Versión $version")
        Text("La app solo se conecta a GitHub cuando descargas una skill del catálogo. Lo que escribes queda en el teléfono.")
        TextButton(
            onClick = acciones.verBienvenida, modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
        ) { Text("Ver la bienvenida otra vez") }
    }
}

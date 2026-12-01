package ia.configurador.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.ui.componentes.BarraDesplazamientoRapido
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.columnasPara
import ia.configurador.app.ui.componentes.rememberTamanoVentana
import ia.configurador.motor.modelo.Catalogo

@Composable
fun PantallaPlantillas(viewModel: BibliotecaViewModel, onUsar: (String) -> Unit) {
    ContenidoPlantillas(viewModel.catalogo, onUsar)
}

@Composable
fun ContenidoPlantillas(catalogo: Catalogo, onUsar: (String) -> Unit) {
    val estadoLista = rememberLazyListState()
    val columnas = columnasPara(rememberTamanoVentana())
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = estadoLista,
        contentPadding = PaddingValues(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        item { TituloPantalla("Plantillas") }
        items(catalogo.plantillas.chunked(columnas), key = { fila -> fila.first().id }) { fila ->
          Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Espacio.md)) {
          for (plantilla in fila) {
            val ia = catalogo.ias.firstOrNull { it.destino == plantilla.destinoPrincipal }?.nombre
                ?: plantilla.destinoPrincipal
            Card(Modifier.weight(1f).fillMaxHeight()) {
                Column(
                    Modifier.padding(Espacio.md),
                    verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                ) {
                    Text(plantilla.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(plantilla.descripcion)
                    Text("IA principal · $ia", style = MaterialTheme.typography.labelLarge)
                    Button(onClick = { onUsar(plantilla.id) }, modifier = Modifier.align(Alignment.End)) {
                        Text("Usar")
                    }
                }
            }
          }
          repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
          }
        }
    }
    BarraDesplazamientoRapido(estadoLista, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

package ia.configurador.app.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador

/** Tokens de espaciado de la interfaz para mantener ritmo visual y aire generoso. */
object Espacio {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp

    /** Tamaño mínimo recomendado para áreas táctiles accesibles. */
    val toqueMinimo: Dp = 48.dp
}

/** Radios de esquina compartidos por tarjetas, campos y etiquetas. */
object Radios {
    val chip: Dp = 8.dp
    val campo: Dp = 12.dp
    val tarjeta: Dp = 16.dp
    val tarjetaDestacada: Dp = 20.dp
    val tarjetaGrande: Dp = 24.dp
    val pildora: Dp = 999.dp
}

/** Formas redondeadas listas para usar en los componentes visuales. */
object Formas {
    val chip: RoundedCornerShape = RoundedCornerShape(Radios.chip)
    val campo: RoundedCornerShape = RoundedCornerShape(Radios.campo)
    val tarjeta: RoundedCornerShape = RoundedCornerShape(Radios.tarjeta)
    val tarjetaDestacada: RoundedCornerShape = RoundedCornerShape(Radios.tarjetaDestacada)
    val tarjetaGrande: RoundedCornerShape = RoundedCornerShape(Radios.tarjetaGrande)
    val pildora: RoundedCornerShape = RoundedCornerShape(Radios.pildora)
}

@Preview(showBackground = true)
@Composable
private fun VistaPreviaEspaciado() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.md),
            ) {
                Text(
                    text = "Tokens de espaciado y formas",
                    style = MaterialTheme.typography.titleMedium,
                )
                listOf(
                    "xs (4 dp)" to Espacio.xs,
                    "sm (8 dp)" to Espacio.sm,
                    "md (16 dp)" to Espacio.md,
                    "lg (24 dp)" to Espacio.lg,
                    "xl (32 dp)" to Espacio.xl,
                ).forEach { (nombre, medida) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = Formas.chip,
                            modifier = Modifier
                                .width(medida)
                                .height(16.dp),
                        ) {}
                        Text(
                            text = nombre,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = Formas.tarjetaDestacada,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(Espacio.md)) {
                        Text(
                            text = "Tarjeta de ejemplo (20 dp)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

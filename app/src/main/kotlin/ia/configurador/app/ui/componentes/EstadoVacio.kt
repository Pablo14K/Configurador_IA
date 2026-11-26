package ia.configurador.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador

/**
 * Bloque centrado para listas o pantallas sin contenido, con ícono, título, explicación y acción principal.
 */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    mensaje: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
    descripcionIcono: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Espacio.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.md, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icono,
                contentDescription = descripcionIcono,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (!textoAccion.isNullOrBlank() && onAccion != null) {
            Button(
                onClick = onAccion,
                modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
            ) {
                Text(textoAccion)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaEstadoVacio() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            EstadoVacio(
                icono = Icons.Outlined.FolderOpen,
                titulo = "Aún no tienes configuraciones",
                mensaje = "Crea tu primera guía de trabajo en dos minutos o parte desde una plantilla.",
                textoAccion = "Nueva configuración",
                onAccion = {},
            )
        }
    }
}

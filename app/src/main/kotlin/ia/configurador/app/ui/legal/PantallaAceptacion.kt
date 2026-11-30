package ia.configurador.app.ui.legal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.componentes.Espacio

/**
 * Se muestra después de la bienvenida (y al actualizar, si cambió VERSION_LEGAL): hay que aceptar los Términos y
 * condiciones y la Política de privacidad para seguir. «Salir» cierra la app sin aceptar.
 */
@Composable
internal fun PantallaAceptacion(onAceptar: () -> Unit, onSalir: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf<DocumentoLegal?>(null) }
    var terminos by rememberSaveable { mutableStateOf(false) }
    var privacidad by rememberSaveable { mutableStateOf(false) }

    abierto?.let { documento ->
        BackHandler { abierto = null }
        PantallaDocumentoLegal(documento) { abierto = null }
        return
    }

    Scaffold(
        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Espacio.md, vertical = Espacio.sm),
                    verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    if (!terminos || !privacidad) Text(
                        "Marca las dos casillas para continuar.",
                        Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onAceptar,
                        enabled = terminos && privacidad,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
                    ) { Text("Aceptar y continuar") }
                    TextButton(onClick = onSalir, modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)) {
                        Text("Salir")
                    }
                }
            }
        },
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.md, vertical = Espacio.lg),
            verticalArrangement = Arrangement.spacedBy(Espacio.md),
        ) {
            Icon(
                Icons.Outlined.HowToReg, contentDescription = null, Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                "Antes de empezar", Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "Para usar Configurador IA necesitas leer y aceptar los Términos y condiciones y la Política de privacidad. " +
                    "Esto es lo más importante:",
                style = MaterialTheme.typography.bodyLarge,
            )
            PuntoClave(Icons.Outlined.PhoneAndroid, "Lo que escribes queda en tu teléfono. No hay cuentas, publicidad ni analíticas.")
            PuntoClave(Icons.Outlined.CloudDownload,
                "Sólo se conecta a Internet para descargar skills del catálogo, desde GitHub, y nunca envía lo que escribes.")
            PuntoClave(Icons.Outlined.Shield,
                "Las guías ordenan cómo trabaja tu IA; no saltan las reglas de seguridad de ningún proveedor.")
            PuntoClave(Icons.Outlined.Gavel,
                "Tú decides cómo usar los archivos y las skills de terceros, y respondes por ese uso.")

            TarjetaDocumento(
                DocumentoLegal.TERMINOS, Icons.Outlined.Gavel, aceptado = terminos,
                etiqueta = "Leí y acepto los Términos y condiciones",
                leer = { abierto = DocumentoLegal.TERMINOS }, cambiar = { terminos = it },
            )
            TarjetaDocumento(
                DocumentoLegal.PRIVACIDAD, Icons.Outlined.PrivacyTip, aceptado = privacidad,
                etiqueta = "Leí y acepto la Política de privacidad",
                leer = { abierto = DocumentoLegal.PRIVACIDAD }, cambiar = { privacidad = it },
            )
            Text(
                "Versión $VERSION_LEGAL · vigentes desde el $FECHA_LEGAL. Puedes volver a leerlos cuando quieras en Ajustes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PuntoClave(icono: ImageVector, texto: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Espacio.sm), verticalAlignment = Alignment.Top) {
        Icon(icono, contentDescription = null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.secondary)
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TarjetaDocumento(
    documento: DocumentoLegal,
    icono: ImageVector,
    aceptado: Boolean,
    etiqueta: String,
    leer: () -> Unit,
    cambiar: (Boolean) -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.sm), verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(documento.titulo, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            }
            Text(documento.resumen, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = leer, modifier = Modifier.heightIn(min = Espacio.toqueMinimo)) {
                Text("Leer ${documento.titulo.replaceFirstChar { it.lowercase() }}")
            }
            HorizontalDivider()
            Row(
                Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)
                    .toggleable(aceptado, role = Role.Checkbox, onValueChange = cambiar),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                Checkbox(aceptado, onCheckedChange = null)
                Text(etiqueta, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** El documento completo, con sus secciones numeradas. Se usa en la aceptación y desde Ajustes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantallaDocumentoLegal(documento: DocumentoLegal, onVolver: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(title = { Text(documento.titulo) }, navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            })
        },
    ) { relleno ->
        val secciones = documento.secciones()
        LazyColumn(
            Modifier.fillMaxSize().padding(relleno),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            item {
                Text(
                    "Configurador IA · versión $VERSION_LEGAL · vigente desde el $FECHA_LEGAL",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(secciones) { indice, seccion ->
                Column(Modifier.padding(top = Espacio.sm), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                    Text(
                        "${indice + 1}. ${seccion.titulo}", Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                    )
                    for (parrafo in seccion.parrafos) {
                        if (parrafo.startsWith("• ")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                                Text("•", style = MaterialTheme.typography.bodyMedium)
                                Text(parrafo.removePrefix("• "), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            Text(parrafo, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.heightIn(min = Espacio.sm))
                Button(onClick = onVolver, modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo)) {
                    Text("Volver")
                }
            }
        }
    }
}

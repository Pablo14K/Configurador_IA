package ia.configurador.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ia.configurador.app.datos.FalloDescargaSkill
import ia.configurador.app.datos.RedSkills
import ia.configurador.app.datos.RedSkillsGitHub
import ia.configurador.app.datos.estaAgregada
import ia.configurador.app.ui.CargaSkill
import ia.configurador.app.ui.ListaSkills
import ia.configurador.app.ui.MensajeCatalogoSkill
import ia.configurador.app.ui.ProgresoDescargaSkill
import ia.configurador.app.ui.recordarCatalogoSkills
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.SkillCatalogada
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaCatalogoSkills(
    perfil: Perfil,
    nombresIa: Map<String, String>,
    agregar: (SkillCatalogada, LecturaSkills) -> String,
    cerrar: () -> Unit,
    red: RedSkills = RedSkillsGitHub,
) {
    val catalogo by recordarCatalogoSkills()
    val carga = remember(red) { CargaSkill(red) }
    val hoja = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val alcance = rememberCoroutineScope()
    var mensaje by remember { mutableStateOf<String?>(null) }

    fun cerrarHoja() {
        carga.cancelar()
        cerrar()
    }

    ModalBottomSheet(onDismissRequest = ::cerrarHoja, sheetState = hoja) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
            ProgresoDescargaSkill(carga) { mensaje = "Descarga cancelada." }
            mensaje?.let { MensajeCatalogoSkill(it) }
            ListaSkills(catalogo, nombresIa, Modifier.weight(1f), compacta = true) { skill ->
                val agregada = skill.estaAgregada(perfil)
                FilledTonalButton(
                    enabled = !agregada && carga.progreso == null,
                    onClick = {
                        if (carga.progreso == null) alcance.launch {
                            mensaje = null
                            mensaje = try {
                                agregar(skill, carga.bajar(skill))
                            } catch (error: FalloDescargaSkill) {
                                error.message
                            }
                        }
                    },
                ) { Text(if (agregada) "Agregada" else "Agregar") }
            }
            TextButton(onClick = ::cerrarHoja, modifier = Modifier.align(Alignment.End)) { Text("Cerrar catálogo") }
        }
    }
}

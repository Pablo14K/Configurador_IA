package ia.configurador.app.ui.editor

import android.content.ContentResolver
import android.net.Uri
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.SkillCatalogada
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.Conflicto
import ia.configurador.motor.reglas.Sugerencia
import kotlinx.serialization.json.JsonElement

data class AccionesEditor(
    val salir: () -> Unit = {},
    val irAlPaso: (Int) -> Unit = {},
    val deshacer: () -> Unit = {},
    val deshacerAviso: (Long) -> Unit = {},
    val borrarPerfilDanado: (() -> Unit)? = null,
    val rehacer: () -> Unit = {},
    val cambiarModoAvanzado: (Boolean) -> Unit = {},
    val cambiarNombre: (String) -> Unit = {},
    val cambiarDescripcion: (String) -> Unit = {},
    val elegirIa: (String) -> Unit = {},
    val alternarDestinoExtra: (String) -> Unit = {},
    val alternarObjetivo: (String) -> Unit = {},
    val quitarOpcion: (String) -> Unit = {},
    val cambiarOpcion: (String, JsonElement) -> Unit = { _, _ -> },
    val alternarSugerenciaOpcion: (String, String) -> Unit = { _, _ -> },
    val subirSkills: (ContentResolver, List<Uri>) -> Unit = { _, _ -> },
    val agregarSkillCatalogo: (SkillCatalogada, LecturaSkills) -> String = { _, _ -> "La configuración no está abierta." },
    val incluirSkill: (String, Boolean) -> Unit = { _, _ -> },
    val quitarSkill: (String) -> Unit = {},
    val cambiarObligacion: (String, Obligacion) -> Unit = { _, _ -> },
    val resolverConflicto: (Conflicto, Boolean) -> Unit = { _, _ -> },
    val activarReferencia: (String, String?) -> Unit = { _, _ -> },
    val descartarSugerencia: (Sugerencia) -> Unit = {},
    val cambiarVariables: (Map<String, String>) -> Unit = {},
    val cambiarPrioridades: (List<String>) -> Unit = {},
    val cambiarDelegacion: (List<FilaDelegacion>) -> Unit = {},
    val moverPrioridad: (Int, Int) -> Unit = { _, _ -> },
    val moverFilaDelegacion: (Int, Int) -> Unit = { _, _ -> },
    val cargarPrioridadesCatalogo: () -> Unit = {},
    val cargarDelegacionSugerida: () -> Unit = {},
    val armarDelegacion: () -> Unit = {},
    val textoSeccion: suspend (String) -> String = { "" },
    val guardarEdicion: suspend (String, String) -> Aviso? = { _, _ -> null },
    val volverAlGenerado: (String) -> Unit = {},
    val aplicarJson: suspend (String) -> Boolean = { false },
    val limpiarAvisosJson: () -> Unit = {},
    val cambiarPorque: (String, String) -> Unit = { _, _ -> },
    val cambiarNotas: (String, String) -> Unit = { _, _ -> },
    val limpiarAvisoRegla: () -> Unit = {},
    val agregarRegla: suspend (String, String, Obligacion) -> Aviso? = { _, _, _ -> null },
    val editarRegla: suspend (ReglaPropia) -> Aviso? = { null },
    val borrarRegla: (String) -> Unit = {},
    val alternarHerramienta: (String) -> Unit = {},
    val cambiarInstalacion: (String, Boolean) -> Unit = { _, _ -> },
    val cambiarModoHerramienta: (String, ModoHerramienta) -> Unit = { _, _ -> },
    val cambiarModeloFijo: (String, String?) -> Unit = { _, _ -> },
    val cambiarRazonamientoFijo: (String, String?) -> Unit = { _, _ -> },
    val cambiarCasoUso: (String, Int, String) -> Unit = { _, _, _ -> },
    val cambiarNotaUso: (String, Int, String) -> Unit = { _, _, _ -> },
    val cambiarModeloUso: (String, Int, String) -> Unit = { _, _, _ -> },
    val cambiarRazonamientoUso: (String, Int, String) -> Unit = { _, _, _ -> },
    val cambiarFormatoInstalador: (FormatoInstalador) -> Unit = {},
    val cambiarIncluirPerfil: (Boolean) -> Unit = {},
    val cambiarIncluirPorques: (Boolean) -> Unit = {},
    val alternarArchivo: (String) -> Unit = {},
    val copiar: (String, String) -> Unit = { _, _ -> },
    val guardarZip: () -> Unit = {},
    val hacerloMasTarde: () -> Unit = {},
    val compartirZip: () -> Unit = {},
    val reintentarGuardado: () -> Unit = {},
)

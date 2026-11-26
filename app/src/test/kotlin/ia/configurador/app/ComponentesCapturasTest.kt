package ia.configurador.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.ui.componentes.*
import ia.configurador.app.ui.tema.TemaConfigurador
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1600dp-xhdpi")
class ComponentesCapturasTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun seleccionYModulos() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                Column(
                    Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BarraPasos(pasosAsistentePredeterminados(setOf(0, 1)), pasoActual = 2, onSeleccionarPaso = {})
                    TarjetaSeleccionable("Claude Code", "Genera una skill en .claude/skills/", Icons.Outlined.SmartToy, seleccionada = true, onClick = {})
                    TarjetaSeleccionable("Gastar menos", "Delegar lo mecánico a modelos baratos", Icons.Outlined.Savings, seleccionada = false, onClick = {}, modo = ModoSeleccion.MULTIPLE)
                    TarjetaModulo("Calidad", "Revisión, pruebas y verificación", Icons.Outlined.Verified, opcionesActivas = 3, cantidadConflictos = 1, expandidaInicialmente = true) {
                        FilaInterruptor("Revisión adversarial obligatoria", "Cada cambio de código se revisa buscando el agujero.", activada = true, onCambio = {}, mostrarObligacion = true)
                        FilaUnica("Cuándo preguntar", "Qué hace la IA ante una duda.", listOf(ValorOpcionUi("a", "Ante cualquier duda"), ValorOpcionUi("b", "Sólo lo bloqueante"), ValorOpcionUi("c", "Decidir y avisar")), seleccionadoId = "a", onSeleccionar = {})
                        FilaMultiple("Qué no se delega", "Lo que queda siempre con el director.", listOf(ValorOpcionUi("d", "Diseño"), ValorOpcionUi("l", "Lo delicado"), ValorOpcionUi("c", "Commit"), ValorOpcionUi("e", "Entrega")), seleccionadosIds = listOf("d", "c"), onCambio = {}, esAvanzada = true)
                        FilaNumero("Umbral de contexto", "A partir de cuántos miles de tokens avisa.", valor = 200, minimo = 50, maximo = 1000, onCambio = {}, unidad = "mil tokens", paso = 50)
                        FilaTexto("Archivos que no se leen", "Lo que nunca sale a otra herramienta.", valor = "", ejemplo = ".env, secretos.env", onCambio = {})
                    }
                    TarjetaModulo("Delegación", "A quién se delega y con qué modelo", Icons.Outlined.Groups, opcionesActivas = 5) {}
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/componentes_1.png")
    }

    @Test
    fun avisosVistaPreviaYLista() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                Column(
                    Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ChipContadorAvisos(cantidadConflictos = 1, cantidadAvisos = 2, onClick = {})
                    BannerConflicto("Trabajo en silencio", "Narrar cada paso", "Estas dos opciones se contradicen.", onQuedarseConA = {}, onQuedarseConB = {})
                    BannerSugerencia("Encargo cerrado", "Con un agente a la vez conviene que cada encargo sea cerrado.", onActivar = {}, onDescartar = {})
                    BannerAviso("El archivo de reglas es largo: la IA lo relee en cada turno.", titulo = "Tamaño")
                    VistaPreviaArchivo(
                        listOf(
                            ArchivoVistaPrevia(".claude/skills/mi_config/SKILL.md", "---\nname: mi_config\n---\n\n# Mi configuración\n\n## 1. Calidad\n\n- **Siempre:** se verifica cada hallazgo.", 812),
                            ArchivoVistaPrevia("LEEME.md", "# Léeme", 120),
                        ),
                        indiceSeleccionado = 0, onSeleccionarArchivo = {}, onCopiar = {},
                        modifier = Modifier.fillMaxWidth().height(280.dp),
                    )
                    TarjetaPerfil("Director + Codex", "Claude Code", "26/11/2026", cantidadReglas = 48, onClick = {}, onDuplicar = {}, onDescargar = {}, onRenombrar = {}, onBorrar = {})
                    EstadoVacio(Icons.Outlined.FolderOpen, "Todavía no hay configuraciones", "Crea la primera en dos minutos.", textoAccion = "Nueva configuración", onAccion = {})
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/componentes_2.png")
    }
}

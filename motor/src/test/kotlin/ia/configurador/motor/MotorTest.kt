package ia.configurador.motor

import kotlin.test.Test
import kotlin.test.assertTrue

class MotorTest {
    @Test
    fun `el motor responde`() {
        assertTrue(Motor.saludo().startsWith("Configurador IA"))
    }
}

package ia.configurador.motor

import ia.configurador.motor.generadores.Slug
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SlugTest {
    @Test
    fun `el slug queda en ascii, sin separadores repetidos ni bordes y con longitud acotada`() {
        assertEquals("guia_de_accion_2026", Slug.de("   GUÍA --- de_acción / 2026 🙂"))
        assertEquals("configuracion", Slug.de(" ⚙ __ 中 "))
        assertEquals("a".repeat(40), Slug.de("A".repeat(50)))
        assertEquals("a".repeat(39), Slug.de("A".repeat(39) + " B"))
    }
}

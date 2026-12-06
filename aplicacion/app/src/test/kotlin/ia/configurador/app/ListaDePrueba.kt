package ia.configurador.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ia.configurador.app.datos.RUTA_CATALOGO
import ia.configurador.motor.catalogo.CargadorSkills
import ia.configurador.motor.modelo.CatalogoSkills
import java.io.File

/**
 * La lista de skills publicada en el repositorio. Desde la 0.22.0 la app no la trae adentro (pedido del usuario,
 * 06/12/2026), así que las pruebas la leen del repositorio (corren en `aplicacion/app`).
 */
internal val catalogoDelRepositorio: CatalogoSkills by lazy {
    File("../../$RUTA_CATALOGO").inputStream().buffered().use { CargadorSkills.desdeFlujo(it) }
}

/** La carpeta donde la app guarda la lista bajada (la misma que usa `recordarCarpetaCatalogoSkills`). */
internal fun carpetaListaEnElTelefono(): File =
    File(ApplicationProvider.getApplicationContext<Context>().filesDir, "catalogo-skills")

/** Deja [catalogo] como la lista ya bajada en el teléfono, como si se hubiera deslizado la lista antes. */
internal fun guardarListaEnElTelefono(catalogo: CatalogoSkills = catalogoDelRepositorio) {
    val carpeta = carpetaListaEnElTelefono().apply { mkdirs() }
    File(carpeta, "skills_terceros.json").outputStream().buffered().use { CargadorSkills.aFlujo(catalogo, it) }
}

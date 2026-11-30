package ia.configurador.app.datos

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/*
 * Permisos de la app (pedido del usuario, 30/11/2026):
 * - Internet: lo concede Android al instalar; sólo se usa para el catálogo de skills.
 * - Almacenamiento: sólo en Android 8 y 9, para guardar los .zip directo en Descargas. Desde Android 10 la app guarda en
 *   Descargas con MediaStore, sin permiso (y en Android 13 el permiso ya no existe).
 */

internal const val PERMISO_ALMACENAMIENTO = Manifest.permission.WRITE_EXTERNAL_STORAGE

/** En esta versión de Android, ¿guardar en Descargas requiere el permiso de almacenamiento? */
internal fun necesitaPermisoAlmacenamiento(sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk < Build.VERSION_CODES.Q

internal fun Context.tienePermisoAlmacenamiento(): Boolean =
    !necesitaPermisoAlmacenamiento() ||
        ContextCompat.checkSelfPermission(this, PERMISO_ALMACENAMIENTO) == PackageManager.PERMISSION_GRANTED

/** Abre la pantalla de Android con la información y los permisos de esta app. Devuelve false si no se pudo. */
internal fun Context.abrirPermisosDeLaApp(): Boolean = try {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

internal tailrec fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

/** Lo que muestra Ajustes › Permisos. Por defecto, Android 10 o más nuevo (no hace falta el de almacenamiento). */
data class EstadoPermisos(
    val almacenamientoNecesario: Boolean = false,
    val almacenamientoConcedido: Boolean = true,
    /** Se negó y Android ya no vuelve a mostrar el pedido: sólo se puede dar desde los ajustes de Android. */
    val denegadoSiempre: Boolean = false,
) {
    companion object {
        internal fun de(contexto: Context, recienNegado: Boolean = false): EstadoPermisos {
            val necesario = necesitaPermisoAlmacenamiento()
            val concedido = contexto.tienePermisoAlmacenamiento()
            val actividad = contexto.actividad()
            return EstadoPermisos(
                almacenamientoNecesario = necesario,
                almacenamientoConcedido = concedido,
                denegadoSiempre = necesario && !concedido && recienNegado && actividad != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(actividad, PERMISO_ALMACENAMIENTO),
            )
        }
    }
}

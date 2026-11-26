package ia.configurador.motor

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Opcion

internal fun recurso(ruta: String): String =
    checkNotNull(Motor::class.java.getResourceAsStream(ruta)) { "Falta el recurso $ruta." }
        .bufferedReader(Charsets.UTF_8).use { it.readText() }

internal fun catalogoPrueba(): Catalogo = Motor.cargarCatalogo(recurso("/catalogo_prueba.json"))

internal fun perfilPrueba(c: Catalogo, destino: String = "claude-code") =
    Motor.nuevoPerfil(c, "prueba", "Revisión guiada", destino, "2026-11-26")

internal fun Catalogo.cambiarOpcion(id: String, cambio: (Opcion) -> Opcion): Catalogo =
    copy(modulos = modulos.map { modulo ->
        modulo.copy(opciones = modulo.opciones.map { opcion -> if (opcion.id == id) cambio(opcion) else opcion })
    })

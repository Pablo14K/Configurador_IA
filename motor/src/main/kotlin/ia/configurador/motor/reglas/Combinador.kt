package ia.configurador.motor.reglas

import ia.configurador.motor.catalogo.acepta
import ia.configurador.motor.catalogo.errorModelo
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.TipoOpcion
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

data class ResultadoCombinacion(val perfil: Perfil, val choques: List<Choque>)
data class Choque(val opcionId: String, val anterior: JsonElement, val nuevo: JsonElement, val mensaje: String)
data class ProblemaPerfil(val ruta: String, val mensaje: String)

object Combinador {
    fun nuevoPerfil(c: Catalogo, id: String, nombre: String, destinoPrincipal: String, fecha: String): Perfil {
        require(c.destinos.any { it.id == destinoPrincipal }) { "No existe el destino «$destinoPrincipal»." }
        return Perfil(id = id, nombre = nombre, creadoEl = fecha, modificadoEl = fecha, destinoPrincipal = destinoPrincipal)
    }

    fun aplicarObjetivo(c: Catalogo, p: Perfil, objetivoId: String): ResultadoCombinacion {
        val objetivo = requireNotNull(c.objetivos.find { it.id == objetivoId }) { "No existe el objetivo «$objetivoId»." }
        return combinar(c, p, objetivo.selecciones, objetivo.herramientas.map { HerramientaPerfil(it) },
            listOf(objetivo.id))
    }

    fun aplicarPlantilla(c: Catalogo, p: Perfil, plantillaId: String): ResultadoCombinacion {
        val plantilla = requireNotNull(c.plantillas.find { it.id == plantillaId }) { "No existe la plantilla «$plantillaId»." }
        val resultado = combinar(c, p, plantilla.selecciones, plantilla.herramientas, plantilla.objetivos)
        return resultado.copy(perfil = resultado.perfil.copy(
            destinoPrincipal = plantilla.destinoPrincipal,
            delegacion = plantilla.delegacion.ifEmpty { p.delegacion },
            prioridades = plantilla.prioridades.ifEmpty { p.prioridades },
            reglasPropias = p.reglasPropias + plantilla.reglasPropias,
        ))
    }

    private fun combinar(
        c: Catalogo,
        p: Perfil,
        nuevas: Map<String, JsonElement>,
        herramientas: List<HerramientaPerfil>,
        objetivos: List<String>,
    ): ResultadoCombinacion {
        val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
        val selecciones = p.selecciones.toMutableMap()
        val choques = mutableListOf<Choque>()
        for ((id, nuevo) in nuevas) {
            val opcion = requireNotNull(opciones[id]) { "No existe la opción «$id»." }
            require(opcion.acepta(nuevo)) { "Valor inválido para «${opcion.titulo}»." }
            val anterior = p.selecciones[id]
            selecciones[id] = if (opcion.tipo == TipoOpcion.MULTIPLE) {
                val actual = (anterior ?: opcion.porDefecto) as? JsonArray
                if (nuevo == JsonNull && actual == null) JsonNull
                else JsonArray((actual.orEmpty() + (nuevo as? JsonArray).orEmpty()).distinct())
            } else {
                if (anterior != null && anterior != nuevo) {
                    choques.add(Choque(id, anterior, nuevo, "Se reemplazó la selección de «${opcion.titulo}»."))
                }
                nuevo
            }
        }
        val ids = p.herramientas.mapTo(mutableSetOf()) { it.id }
        return ResultadoCombinacion(p.copy(
            selecciones = selecciones,
            herramientas = p.herramientas + herramientas.filter { ids.add(it.id) },
            objetivos = (p.objetivos + objetivos).distinct(),
        ), choques)
    }

    fun validarPerfil(c: Catalogo, p: Perfil): List<ProblemaPerfil> = buildList {
        val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
        val herramientas = c.herramientas.associateBy { it.id }
        val destinos = c.destinos.map { it.id }.toSet()

        for ((id, valor) in p.selecciones) {
            val opcion = opciones[id]
            when {
                opcion == null -> add(ProblemaPerfil("selecciones.$id", "No existe la opción «$id»."))
                !opcion.acepta(valor) -> add(ProblemaPerfil("selecciones.$id", "Valor inválido para «${opcion.titulo}»."))
            }
        }

        fun destino(id: String, ruta: String) {
            if (id !in destinos) add(ProblemaPerfil(ruta, "No existe el destino «$id»."))
        }

        destino(p.destinoPrincipal, "destinoPrincipal")
        p.destinosExtra.forEachIndexed { i, id -> destino(id, "destinosExtra[$i]") }
        p.herramientas.forEachIndexed { i, seleccion ->
            val herramienta = herramientas[seleccion.id]
            val ruta = "herramientas[$i]"
            if (herramienta == null) {
                add(ProblemaPerfil("$ruta.id", "No existe la herramienta «${seleccion.id}»."))
            } else {
                herramienta.errorModelo(seleccion.modeloFijo ?: herramienta.modeloFijo,
                    seleccion.razonamientoFijo ?: herramienta.razonamientoFijo)?.let {
                    add(ProblemaPerfil("$ruta.modeloFijo", it))
                }
                seleccion.usos.forEachIndexed { j, uso ->
                    herramienta.errorModelo(uso.modelo, uso.razonamiento)?.let {
                        add(ProblemaPerfil("$ruta.usos[$j]", it))
                    }
                }
            }
        }
    }
}

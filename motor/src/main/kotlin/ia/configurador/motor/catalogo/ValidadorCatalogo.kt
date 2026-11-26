package ia.configurador.motor.catalogo

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Fragmento
import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.modelo.UsoModelo
import kotlinx.serialization.json.JsonElement

data class ProblemaCatalogo(val ruta: String, val mensaje: String)

object ValidadorCatalogo {
    fun validar(c: Catalogo): List<ProblemaCatalogo> = buildList {
        val categorias = c.categorias.map { it.id }.toSet()
        val secciones = c.secciones.map { it.id }.toSet()
        val destinos = c.destinos.map { it.id }.toSet()
        val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
        val herramientas = c.herramientas.associateBy { it.id }
        val objetivos = c.objetivos.map { it.id }.toSet()
        val referencias = c.titulosReferencias().keys
        val opcionesVistas = mutableSetOf<String>()

        fun exigir(condicion: Boolean, ruta: String, mensaje: String) {
            if (!condicion) add(ProblemaCatalogo(ruta, mensaje))
        }

        fun texto(valor: String, ruta: String) = exigir(valor.isNotBlank(), ruta, "El texto está vacío.")

        fun unico(id: String, vistos: MutableSet<String>, ruta: String) =
            exigir(vistos.add(id), ruta, "El identificador «$id» está repetido.")

        fun ids(ids: List<String>, ruta: String) {
            val vistos = mutableSetOf<String>()
            ids.forEachIndexed { indice, id -> unico(id, vistos, "$ruta[$indice].id") }
        }

        fun seccion(id: String, ruta: String) = exigir(id in secciones, ruta, "No existe la sección «$id».")
        fun destino(id: String, ruta: String) = exigir(id in destinos, ruta, "No existe el destino «$id».")
        fun categoria(id: String, ruta: String) =
            exigir(categorias.isEmpty() || id.isEmpty() || id in categorias, ruta, "No existe la categoría «$id».")

        fun vinculos(lista: List<String>, ruta: String) {
            lista.forEachIndexed { i, ref ->
                exigir(ref in referencias, "$ruta[$i]", "No existe la referencia «$ref».")
            }
        }

        fun reglas(lista: List<Fragmento>, ruta: String, llevaValor: Boolean = false) {
            lista.forEachIndexed { i, regla ->
                val base = "$ruta[$i]"
                texto(regla.texto, "$base.texto")
                exigir(!llevaValor || "{{valor}}" in regla.texto, "$base.texto", "La regla debe incluir {{valor}}.")
                regla.seccion?.let { seccion(it, "$base.seccion") }
                regla.soloDestinos.forEachIndexed { j, id -> destino(id, "$base.soloDestinos[$j]") }
            }
        }

        fun selecciones(lista: Map<String, JsonElement>, ruta: String) {
            for ((id, valor) in lista) {
                val opcion = opciones[id]
                when {
                    opcion == null -> add(ProblemaCatalogo("$ruta.$id", "No existe la opción «$id»."))
                    !opcion.acepta(valor) -> add(ProblemaCatalogo("$ruta.$id", "Valor inválido para «${opcion.titulo}»."))
                }
            }
        }

        fun modelo(herramienta: Herramienta, id: String?, razonamiento: String?, ruta: String) {
            herramienta.errorModelo(id, razonamiento)?.let { add(ProblemaCatalogo(ruta, it)) }
        }

        fun usos(herramienta: Herramienta, lista: List<UsoModelo>, ruta: String) {
            lista.forEachIndexed { i, uso -> modelo(herramienta, uso.modelo, uso.razonamiento, "$ruta[$i]") }
        }

        ids(c.categorias.map { it.id }, "categorias")
        ids(c.secciones.map { it.id }, "secciones")
        ids(c.modulos.map { it.id }, "modulos")
        ids(c.objetivos.map { it.id }, "objetivos")
        ids(c.plantillas.map { it.id }, "plantillas")
        ids(c.herramientas.map { it.id }, "herramientas")
        ids(c.ias.map { it.id }, "ias")
        ids(c.destinos.map { it.id }, "destinos")

        c.categorias.forEachIndexed { i, entrada -> texto(entrada.titulo, "categorias[$i].titulo") }
        c.secciones.forEachIndexed { i, entrada -> texto(entrada.titulo, "secciones[$i].titulo") }
        c.modulos.forEachIndexed { i, modulo ->
            val base = "modulos[$i]"
            texto(modulo.titulo, "$base.titulo")
            categoria(modulo.categoria, "$base.categoria")
            seccion(modulo.seccion, "$base.seccion")
            modulo.opciones.forEachIndexed { j, opcion ->
                val ruta = "$base.opciones[$j]"
                unico(opcion.id, opcionesVistas, "$ruta.id")
                exigir(opcion.id.startsWith("${modulo.id}."), "$ruta.id", "El id debe empezar con «${modulo.id}.».")
                texto(opcion.titulo, "$ruta.titulo")
                texto(opcion.ayuda, "$ruta.ayuda")
                exigir(opcion.sugerencias.isEmpty() || opcion.tipo == TipoOpcion.TEXTO, "$ruta.sugerencias",
                    "Solo las opciones de texto pueden tener sugerencias.")
                val sugerenciasVistas = mutableSetOf<String>()
                opcion.sugerencias.forEachIndexed { k, sugerencia ->
                    val rutaSugerencia = "$ruta.sugerencias[$k]"
                    texto(sugerencia, rutaSugerencia)
                    exigir(sugerencia.codePointCount(0, sugerencia.length) <= 60, rutaSugerencia, "La sugerencia supera los 60 caracteres.")
                    exigir(sugerenciasVistas.add(sugerencia.trim()), rutaSugerencia, "La sugerencia está repetida.")
                }
                opcion.seccion?.let { seccion(it, "$ruta.seccion") }
                exigir(opcion.acepta(opcion.porDefecto), "$ruta.porDefecto", "Valor por defecto inválido para «${opcion.titulo}».")
                if (opcion.tipo == TipoOpcion.NUMERO) {
                    exigir(opcion.minimo != null && opcion.maximo != null && opcion.minimo <= opcion.maximo, "$ruta.minimo",
                        "La opción numérica necesita un mínimo y un máximo, con el mínimo menor o igual al máximo.")
                    exigir((opcion.paso ?: 1) > 0, "$ruta.paso", "El paso de la opción numérica debe ser mayor que cero.")
                }
                if (opcion.tipo == TipoOpcion.UNICA || opcion.tipo == TipoOpcion.MULTIPLE) {
                    exigir(opcion.valores.isNotEmpty(), "$ruta.valores", "La opción debe ofrecer al menos un valor.")
                }
                ids(opcion.valores.map { it.id }, "$ruta.valores")
                for ((k, valor) in opcion.valores.withIndex()) {
                    val rutaValor = "$ruta.valores[$k]"
                    texto(valor.titulo, "$rutaValor.titulo")
                    texto(valor.ayuda, "$rutaValor.ayuda")
                    reglas(valor.reglas, "$rutaValor.reglas")
                    vinculos(valor.requiere, "$rutaValor.requiere")
                    vinculos(valor.excluye, "$rutaValor.excluye")
                    vinculos(valor.sugiere, "$rutaValor.sugiere")
                }
                reglas(opcion.reglas, "$ruta.reglas", opcion.tipo == TipoOpcion.NUMERO || opcion.tipo == TipoOpcion.TEXTO)
                vinculos(opcion.requiere, "$ruta.requiere")
                vinculos(opcion.excluye, "$ruta.excluye")
                vinculos(opcion.sugiere, "$ruta.sugiere")
            }
        }
        c.objetivos.forEachIndexed { i, objetivo ->
            val ruta = "objetivos[$i]"
            texto(objetivo.titulo, "$ruta.titulo")
            categoria(objetivo.categoria, "$ruta.categoria")
            selecciones(objetivo.selecciones, "$ruta.selecciones")
            objetivo.herramientas.forEachIndexed { j, id ->
                exigir(id in herramientas, "$ruta.herramientas[$j]", "No existe la herramienta «$id».")
            }
        }
        c.plantillas.forEachIndexed { i, plantilla ->
            val ruta = "plantillas[$i]"
            texto(plantilla.titulo, "$ruta.titulo")
            destino(plantilla.destinoPrincipal, "$ruta.destinoPrincipal")
            selecciones(plantilla.selecciones, "$ruta.selecciones")
            plantilla.objetivos.forEachIndexed { j, id ->
                exigir(id in objetivos, "$ruta.objetivos[$j]", "No existe el objetivo «$id».")
            }
            plantilla.herramientas.forEachIndexed { j, perfil ->
                val herramienta = herramientas[perfil.id]
                val base = "$ruta.herramientas[$j]"
                exigir(herramienta != null, "$base.id", "No existe la herramienta «${perfil.id}».")
                if (herramienta != null) {
                    if (perfil.modeloFijo != null || perfil.razonamientoFijo != null) {
                        modelo(herramienta, perfil.modeloFijo ?: herramienta.modeloFijo,
                            perfil.razonamientoFijo ?: herramienta.razonamientoFijo, "$base.modeloFijo")
                    }
                    usos(herramienta, perfil.usos, "$base.usos")
                }
            }
            plantilla.reglasPropias.forEachIndexed { j, regla ->
                texto(regla.texto, "$ruta.reglasPropias[$j].texto")
                seccion(regla.seccion, "$ruta.reglasPropias[$j].seccion")
            }
            plantilla.prioridades.forEachIndexed { j, prioridad -> texto(prioridad, "$ruta.prioridades[$j]") }
        }
        c.herramientas.forEachIndexed { i, herramienta ->
            val ruta = "herramientas[$i]"
            modelo(herramienta, herramienta.modeloFijo, null, "$ruta.modeloFijo")
            val modeloValido = herramienta.modeloFijo?.takeIf { id -> herramienta.modelos.any { it.id == id } }
            modelo(herramienta, modeloValido, herramienta.razonamientoFijo, "$ruta.razonamientoFijo")
            usos(herramienta, herramienta.usosSugeridos, "$ruta.usosSugeridos")
            reglas(herramienta.reglasDeUso, "$ruta.reglasDeUso")
            for ((campo, pasos) in listOf("instalacion" to herramienta.instalacion,
                "inicioSesion" to herramienta.inicioSesion, "comprobacion" to herramienta.comprobacion)) {
                pasos.forEachIndexed { j, paso -> texto(paso.titulo, "$ruta.$campo[$j].titulo") }
            }
        }
        c.ias.forEachIndexed { i, ia -> destino(ia.destino, "ias[$i].destino") }
    }
}

package ia.configurador.app.estado

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import ia.configurador.app.datos.AdjuntosTerceros
import ia.configurador.app.datos.ImportacionInvalida
import ia.configurador.app.datos.estaAgregada
import ia.configurador.app.datos.leerSkills
import ia.configurador.app.datos.nombreSkillCatalogoDisponible
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.nombreSkillDisponible
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.OrigenPlantillas
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.PerfilDanado
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.Exportacion
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.OpcionesExportacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.SkillCatalogada
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.UsoModelo
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.Conflicto
import ia.configurador.motor.reglas.Sugerencia
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class EstadoEditor(
    val catalogo: Catalogo,
    val perfil: Perfil? = null,
    val paso: Int = 0,
    val modoAvanzado: Boolean = false,
    val resuelta: ConfiguracionResuelta? = null,
    val exportacion: Exportacion? = null,
    val rutasExportables: List<String> = emptyList(),
    val calculando: Boolean = true,
    val puedeDeshacer: Boolean = false,
    val puedeRehacer: Boolean = false,
    val sugerenciasDescartadas: Set<Sugerencia> = emptySet(),
    val errorCarga: String? = null,
    val perfilDanado: Boolean = false,
    val avisoAlMomento: AvisoAlMomento? = null,
    val avisoReglaPropia: Aviso? = null,
    val errorGuardado: String? = null,
    val errorCalculo: String? = null,
    val errorObjetivo: String? = null,
    val delegacionSugerida: List<FilaDelegacion> = emptyList(),
    val avisosJson: List<Aviso> = emptyList(),
    val avisosSkills: List<Aviso> = emptyList(),
    val subiendoSkills: Boolean = false,
    /** Se intentó avanzar sin nombre: el campo del paso 1 lo marca (pedido del usuario, 26/11/2026). */
    val pedirNombre: Boolean = false,
) {
    val sugerencias: List<Sugerencia>
        get() = resuelta?.sugerencias.orEmpty().filterNot { it in sugerenciasDescartadas }

    val datosFaltantes: Set<String>
        get() = (exportacion?.avisos ?: resuelta?.avisos.orEmpty())
            .filter { it.categoria == CategoriaAviso.VARIABLE }
            .mapNotNullTo(linkedSetOf()) { it.variable }

    fun reglasQueUsan(variable: String): Set<String> =
        (exportacion?.resueltas?.values ?: listOfNotNull(resuelta))
            .flatMapTo(linkedSetOf()) { it.reglasPorVariable[variable].orEmpty() }
}

data class AvisoAlMomento(val id: Long, val texto: String, val puedeDeshacer: Boolean = true)

class EditorViewModel(
    private val catalogo: Catalogo,
    private val repositorio: RepositorioPerfiles,
    private val alcanceGuardado: CoroutineScope,
    perfilId: String? = null,
    plantillaId: String? = null,
    modoAvanzado: Boolean = false,
    pasoInicial: Int = 0,
    private val calculo: CoroutineDispatcher = Dispatchers.Default,
    private val restauracion: SavedStateHandle? = null,
    private val origenPlantillas: OrigenPlantillas? = null,
) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoEditor(
        catalogo,
        paso = (restauracion?.get<Int>("paso") ?: pasoInicial).coerceIn(0, 5),
        modoAvanzado = restauracion?.get<Boolean>("modoAvanzado") ?: modoAvanzado,
    ))
    val estado = mutable.asStateFlow()
    private val perfilGuardado = perfilId
    private val anteriores = ArrayDeque<Perfil>()
    private val siguientes = ArrayDeque<Perfil>()
    private var revision = 0L
    private var avisoId = 0L
    private var guardada = 0L
    private val escritura = Mutex()
    private var tareaCalculo: Job? = null
    private var tareaAutoguardado: Job? = null

    private val adjuntos = mutableMapOf<String, Map<String, ByteArray>>()
    private val nombresOcupados = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            try {
                val idBorrador = restauracion?.get<String>("borrador")
                val existente = (perfilId ?: idBorrador)?.let { repositorio.abrir(it) }
                if (perfilId != null && existente == null) {
                    mutable.update { it.copy(
                        errorCarga = "El perfil guardado ya no está en el dispositivo. Vuelve a Inicio e importa una copia.",
                        calculando = false,
                    ) }
                    return@launch
                }
                if (existente != null) {
                    adjuntos.putAll(repositorio.leerTerceros(existente))
                    nombresOcupados.addAll(existente.skillsTerceros.map { it.nombre })
                    mostrarDelegacionSugerida(plantillaId ?: origenPlantillas?.obtener(existente.id))
                    presentar(existente, guardar = false, inmediato = true)
                    return@launch
                }
                val plantilla = plantillaId?.let { id -> catalogo.plantillas.first { it.id == id } }
                val nuevo = Motor.nuevoPerfil(
                    catalogo, idBorrador ?: UUID.randomUUID().toString(), plantilla?.titulo.orEmpty(),
                    plantilla?.destinoPrincipal ?: catalogo.ias.first().destino, hoy(),
                )
                restauracion?.set("borrador", nuevo.id)
                if (plantilla == null) {
                    presentar(nuevo, guardar = false, inmediato = true)
                } else {
                    val resultado = Motor.aplicarPlantilla(catalogo, nuevo, plantilla.id)
                    origenPlantillas?.registrar(nuevo.id, plantilla.id)
                    mostrarDelegacionSugerida(plantilla.id)
                    apilarAnterior(nuevo)
                    presentar(
                        resultado.perfil.copy(descripcion = plantilla.descripcion), guardar = true, inmediato = true,
                    )
                }
            } catch (_: PerfilDanado) {
                mutable.update { it.copy(
                    errorCarga = "El archivo guardado está dañado y no se puede leer. Puedes borrarlo e importar una copia.",
                    perfilDanado = perfilId != null, calculando = false,
                ) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                mutable.update { it.copy(errorCarga = "La configuración no se pudo leer. Vuelve a Inicio e intenta abrirla otra vez, o importa una copia.", calculando = false) }
            }
        }
    }

    fun irAlPaso(paso: Int) {
        // El nombre es obligatorio y también es el nombre del .zip: sin él no se pasa del paso 1.
        if (paso > 0 && estado.value.perfil?.nombre.isNullOrBlank()) {
            restauracion?.set("paso", 0)
            mutable.update { it.copy(paso = 0, pedirNombre = true) }
            return
        }
        val elegido = paso.coerceIn(0, 5)
        restauracion?.set("paso", elegido)
        mutable.update { it.copy(paso = elegido) }
    }

    fun cambiarModoAvanzado(activar: Boolean) {
        restauracion?.set("modoAvanzado", activar)
        mutable.update { it.copy(modoAvanzado = activar) }
    }

    fun cambiarNombre(nombre: String) {
        if (nombre.isNotBlank()) mutable.update { it.copy(pedirNombre = false) }
        editar { it.copy(nombre = nombre) }
    }
    fun cambiarDescripcion(descripcion: String) = editar { it.copy(descripcion = descripcion) }

    fun elegirIa(destino: String) = editar {
        it.copy(destinoPrincipal = destino, destinosExtra = it.destinosExtra - destino)
    }

    fun alternarDestinoExtra(destino: String) = editar {
        if (destino == it.destinoPrincipal) it
        else it.copy(destinosExtra = alternar(it.destinosExtra, destino))
    }

    suspend fun borrarPerfilDanado(): Boolean {
        val id = perfilGuardado ?: return false
        return try {
            repositorio.borrarDanado(id)
            true
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            mutable.update { it.copy(
                errorCarga = "El archivo dañado no se pudo borrar. Vuelve a intentarlo desde Guardadas.",
            ) }
            false
        }
    }

    fun cambiarVariables(variables: Map<String, String>) = editar { it.copy(variables = variables) }
    fun cambiarPrioridades(prioridades: List<String>) = editar { it.copy(prioridades = prioridades) }
    fun cambiarDelegacion(filas: List<FilaDelegacion>) = editar { it.copy(delegacion = filas) }
    fun moverPrioridad(indice: Int, destino: Int) = editar {
        it.copy(prioridades = it.prioridades.mover(indice, destino))
    }

    fun moverFilaDelegacion(indice: Int, destino: Int) = editar {
        it.copy(delegacion = it.delegacion.mover(indice, destino))
    }

    fun cargarPrioridadesCatalogo() = editar { perfil ->
        if (perfil.prioridades.any(String::isNotBlank)) perfil
        else {
            val seccion = Motor.resolver(catalogo, perfil, perfil.destinoPrincipal).secciones
                .find { it.seccion.id == "prioridades" }
            perfil.copy(prioridades = seccion?.reglas.orEmpty().map { it.texto })
        }
    }

    fun cargarDelegacionSugerida() {
        val filas = estado.value.delegacionSugerida
        if (filas.isNotEmpty()) cambiarDelegacion(filas)
    }

    fun armarDelegacion() = editar { perfil ->
        perfil.copy(delegacion = perfil.delegacion + Motor.delegacionSugerida(catalogo, perfil))
    }

    private fun mostrarDelegacionSugerida(plantillaId: String?) {
        val filas = catalogo.plantillas.find { it.id == plantillaId }?.delegacion.orEmpty()
        mutable.update { it.copy(delegacionSugerida = filas) }
    }

    suspend fun textoSeccion(id: String): String {
        val perfil = estado.value.perfil ?: return ""
        perfil.ediciones[id]?.let { return it }
        val archivos = if (id == "terceros") emptyMap() else archivosDel(perfil)
        return withContext(calculo) {
            val destino = perfil.destinoPrincipal
            val soloPrincipal = perfil.copy(destinosExtra = emptyList(), exportacion = perfil.exportacion.copy(
                incluirPerfil = false, excluidos = emptyList(), instalador = FormatoInstalador.GUIA,
            ))
            // La marca delimita el cuerpo con el formato del motor, incluso cuando hay encabezados en las reglas.
            val marca = "ConfigIA-" + UUID.randomUUID()
            val sinRecortes = catalogo.copy(destinos = catalogo.destinos.map {
                if (it.id == destino) it.copy(limiteCaracteres = null) else it
            })
            val fecha = hoy()
            fun documento(p: Perfil) = Motor.exportar(sinRecortes, p, fecha, archivos).archivos
                .first { it.tipo == TipoArchivo.REGLAS }.contenido
            val generado = documento(soloPrincipal)
            val marcado = documento(soloPrincipal.copy(ediciones = soloPrincipal.ediciones + (id to marca)))
            val inicio = marcado.indexOf(marca)
            check(inicio >= 0)
            val prefijo = marcado.substring(0, inicio)
            val sufijo = marcado.substring(inicio + marca.length)
            check(generado.length >= prefijo.length + sufijo.length)
            check(generado.startsWith(prefijo) && generado.endsWith(sufijo))
            generado.substring(prefijo.length, generado.length - sufijo.length)
        }
    }

    suspend fun guardarEdicion(id: String, texto: String): Aviso? {
        val perfil = estado.value.perfil ?: return null
        val candidato = perfil.copy(ediciones = perfil.ediciones + (id to texto))
        val aviso = withContext(calculo) {
            Motor.resolver(catalogo, candidato, candidato.destinoPrincipal).avisos.firstOrNull {
                it.categoria == CategoriaAviso.SEGURIDAD && it.lugar == LugarAviso.Seccion(id)
            }
        }
        if (aviso == null) editar { it.copy(ediciones = it.ediciones + (id to texto)) }
        return aviso
    }

    fun volverAlGenerado(id: String) = editar { it.copy(ediciones = it.ediciones - id) }

    fun limpiarAvisosJson() = mutable.update { it.copy(avisosJson = emptyList()) }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun aplicarJson(texto: String): Boolean {
        val actual = estado.value.perfil ?: return false
        val candidato = try {
            withContext(calculo) { Motor.perfilDesdeJson(texto) }
        } catch (error: IllegalArgumentException) {
            val faltantes = (error as? MissingFieldException)?.missingFields.orEmpty()
            val aviso = if (faltantes.isEmpty()) avisoJson(
                "No se pudo leer el JSON", "El documento tiene un error de sintaxis o un valor del tipo incorrecto.",
                "Revisa las comillas, las llaves, las comas y el tipo de los valores en el JSON original.",
            ) else avisoJson(
                "Faltan campos en el JSON", "El perfil requiere ${faltantes.joinToString { "«$it»" }}.",
                "Recupera esos campos del JSON original.",
            )
            mutable.update { it.copy(avisosJson = listOf(aviso)) }
            return false
        }
        val avisos = withContext(calculo) {
            buildList {
                if (candidato.formato != Motor.VERSION_FORMATO) add(avisoJson(
                    "Formato de perfil desconocido", "Esta app admite el formato ${Motor.VERSION_FORMATO}.",
                    "Abre el perfil con una versión compatible de la app o recupera el JSON original.",
                ))
                if (candidato.id != actual.id) add(avisoJson(
                    "Cambió el identificador del perfil", "El campo «id» identifica el archivo que estás editando.",
                    "Restaura el valor original del campo «id».",
                ))
                Motor.validarPerfil(catalogo, candidato).forEach { problema ->
                    add(avisoJson(
                        "Revisa «${problema.ruta}»", problema.mensaje,
                        "Corrige el valor con las opciones del catálogo o recupera el valor original de ese campo.",
                    ))
                }
                if (isEmpty()) {
                    for (destino in (listOf(candidato.destinoPrincipal) + candidato.destinosExtra).distinct()) {
                        addAll(Motor.resolver(catalogo, candidato, destino).avisos.filter {
                            it.categoria == CategoriaAviso.SEGURIDAD
                        })
                    }
                }
            }.distinct()
        }
        mutable.update { it.copy(avisosJson = avisos) }
        if (avisos.isNotEmpty()) return false
        editar { candidato }
        return true
    }

    private fun avisoJson(titulo: String, porque: String, solucion: String) = Aviso(
        Gravedad.ERROR, CategoriaAviso.ARCHIVO, titulo, "El perfil quedó sin cambios.", porque, solucion,
    )

    fun cambiarPorque(id: String, texto: String) = editar {
        it.copy(porques = if (texto.isBlank()) it.porques - id else it.porques + (id to texto))
    }
    fun cambiarNotas(id: String, texto: String) = editarHerramienta(id) { it.copy(notas = texto) }

    fun alternarObjetivo(id: String) {
        val objetivo = catalogo.objetivos.firstOrNull { it.id == id } ?: return
        try {
            editar { actual ->
                if (id in actual.objetivos) Motor.quitarObjetivo(catalogo, actual, id).perfil
                else Motor.aplicarObjetivo(catalogo, actual, id).perfil
            }
        } catch (_: IllegalArgumentException) {
            mutable.update { it.copy(
                errorObjetivo = "El objetivo «${objetivo.titulo}» contiene ajustes que el catálogo no reconoce. Elige otro objetivo o ajusta los módulos manualmente.",
                avisoAlMomento = null,
            ) }
        }
    }

    fun quitarOpcion(id: String) = editar {
        it.copy(selecciones = it.selecciones - id, obligaciones = it.obligaciones - id, porques = it.porques - id)
    }

    fun cambiarOpcion(id: String, valor: JsonElement) = editar { seleccionar(it, id, valor) }

    fun alternarSugerenciaOpcion(id: String, sugerencia: String) = editar { perfil ->
        val opcion = catalogo.modulos.firstNotNullOfOrNull { modulo -> modulo.opciones.find { it.id == id } }
        if (opcion == null || sugerencia !in opcion.sugerencias) return@editar perfil
        val texto = (perfil.selecciones[id] ?: opcion.porDefecto) as? JsonPrimitive
        seleccionar(perfil, id, JsonPrimitive(alternarSugerenciaTexto(texto?.contentOrNull.orEmpty(), sugerencia)))
    }

    fun subirSkills(resolver: ContentResolver, uris: List<Uri>) =
        procesarSubidas(uris) { leerSkills(resolver, it) }

    internal fun subirSkills(nombreArchivo: String, bytes: ByteArray) =
        procesarSubidas(listOf(nombreArchivo)) { withContext(calculo) { Motor.leerSkills(it, bytes) } }

    private fun <T> procesarSubidas(origenes: List<T>, leer: suspend (T) -> LecturaSkills) {
        if (estado.value.subiendoSkills || estado.value.perfil == null || origenes.isEmpty()) return
        mutable.update { it.copy(subiendoSkills = true, avisosSkills = emptyList()) }
        viewModelScope.launch {
            try {
                for (origen in origenes) {
                    val avisos = try {
                        incorporarSkills(leer(origen))
                    } catch (cancelacion: CancellationException) {
                        throw cancelacion
                    } catch (problema: ImportacionInvalida) {
                        listOf(avisoSubida("No se pudo subir el archivo", problema.message.orEmpty()))
                    } catch (_: Exception) {
                        listOf(avisoSubida("No se pudo abrir el archivo", "El dispositivo no pudo leer el archivo seleccionado."))
                    }
                    mutable.update { it.copy(avisosSkills = (it.avisosSkills + avisos).distinct()) }
                }
            } finally {
                mutable.update { it.copy(subiendoSkills = false) }
            }
        }
    }

    internal fun agregarSkillCatalogo(catalogada: SkillCatalogada, lectura: LecturaSkills): String {
        val perfil = estado.value.perfil ?: return "La configuración no está abierta. Vuelve a abrirla."
        if (catalogada.estaAgregada(perfil)) return "La skill ya está agregada."
        val avisos = incorporarSkills(lectura, delCatalogo = true)
        mutable.update { it.copy(avisosSkills = avisos) }
        val rechazo = avisos.firstOrNull { it.gravedad != Gravedad.INFORMACION }
        return if (rechazo == null) "Se agregó «${catalogada.titulo}»."
        else "${rechazo.mensaje} Quita alguna skill y vuelve a intentarlo."
    }

    private fun incorporarSkills(lectura: LecturaSkills, delCatalogo: Boolean = false): List<Aviso> {
        val perfil = estado.value.perfil ?: return lectura.avisos
        val avisos = mutableListOf<Aviso>()
        val nombresAsignados = mutableMapOf<String, String?>()
        val skills = perfil.skillsTerceros.toMutableList()
        val vigentes = archivosDel(perfil).values
        var cantidad = vigentes.sumOf { it.size }
        var total = vigentes.sumOf { archivos -> archivos.values.sumOf { it.size.toLong() } }
        nombresOcupados.addAll(skills.map { it.nombre })
        for ((skill, archivos) in lectura.skills) {
            val tamano = archivos.values.sumOf { it.size.toLong() }
            val exceso = if (skills.size >= LimitesSkills.SKILLS) "El perfil admite hasta 20 skills."
                else LimitesSkills.exceso(cantidad + archivos.size, total + tamano)
            if (exceso != null) {
                nombresAsignados[skill.nombre] = null
                avisos.add(avisoSubida("No se agregó «${skill.nombre}»", exceso, CategoriaAviso.LIMITE))
                continue
            }
            val nombre = if (delCatalogo) nombreSkillCatalogoDisponible(skill.nombre, nombresOcupados)
                else nombreSkillDisponible(skill.nombre, nombresOcupados)
            nombresAsignados[skill.nombre] = nombre
            nombresOcupados.add(nombre)
            adjuntos[nombre] = archivos
            skills.add(skill.copy(nombre = nombre))
            cantidad += archivos.size
            total += tamano
        }
        editar { actual ->
            val conSkills = actual.copy(skillsTerceros = skills)
            val id = "terceros.lista"
            val texto = (actual.selecciones[id] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val existentes = texto.lineSequence().map { it.trim().lowercase() }.toMutableSet()
            val nuevos = lectura.nombresTexto.filter { existentes.add(it.lowercase()) }
            if (nuevos.isEmpty()) conSkills else seleccionar(
                conSkills, id, JsonPrimitive(listOf(texto, nuevos.joinToString("\n")).filter(String::isNotBlank).joinToString("\n")),
            )
        }
        return lectura.avisos.mapNotNull { aviso ->
            val nombreOriginal = aviso.titulo.takeIf { aviso.gravedad == Gravedad.INFORMACION && it.startsWith('"') }
                ?.substringAfter('"')?.substringBefore('"')
            if (nombreOriginal !in nombresAsignados) aviso
            else nombresAsignados[nombreOriginal]?.let { nombre ->
                aviso.copy(titulo = '"' + nombre + '"' + aviso.titulo.substringAfter('"').substringAfter('"'))
            }
        } + avisos
    }

    private fun avisoSubida(titulo: String, motivo: String, categoria: CategoriaAviso = CategoriaAviso.ARCHIVO) =
        Aviso(Gravedad.ADVERTENCIA, categoria, titulo, "El archivo o la skill quedó sin agregar.", motivo,
            if (categoria == CategoriaAviso.LIMITE) "Quita alguna skill antes de volver a subirla."
            else "Elige un archivo .zip, .md o .txt que puedas abrir en Archivos.",
            LugarAviso.Opcion("terceros.lista"))

    fun incluirSkill(nombre: String, incluir: Boolean) = editar { perfil ->
        perfil.copy(skillsTerceros = perfil.skillsTerceros.map {
            if (it.nombre == nombre) it.copy(incluirEnZip = incluir) else it
        })
    }

    fun quitarSkill(nombre: String) = editar(aviso = AvisoAlMomento(++avisoId, "Se quitó la skill «$nombre».")) { perfil ->
        perfil.copy(skillsTerceros = perfil.skillsTerceros.filterNot { it.nombre == nombre })
    }

    private fun archivosDel(perfil: Perfil): AdjuntosTerceros =
        perfil.skillsTerceros.mapNotNull { skill -> adjuntos[skill.nombre]?.let { skill.nombre to it } }.toMap()

    fun cambiarObligacion(id: String, obligacion: Obligacion) = editar {
        it.copy(obligaciones = it.obligaciones + (id to obligacion))
    }

    fun resolverConflicto(conflicto: Conflicto, conservarA: Boolean) {
        val quitar = if (conservarA) conflicto.b else conflicto.a
        val conservar = if (conservarA) conflicto.a else conflicto.b
        val aviso = AvisoAlMomento(++avisoId,
            "Se desactivó «${catalogo.tituloReferencia(quitar)}» porque choca con «${catalogo.tituloReferencia(conservar)}».")
        editar(aviso = aviso) { Motor.cambiarReferencia(catalogo, it, quitar, activar = false) }
    }

    fun activarReferencia(referencia: String, texto: String? = null) = editar {
        Motor.cambiarReferencia(catalogo, it, referencia, activar = true, texto = texto)
    }

    fun descartarSugerencia(sugerencia: Sugerencia) {
        mutable.update { it.copy(sugerenciasDescartadas = it.sugerenciasDescartadas + sugerencia) }
    }

    suspend fun agregarRegla(texto: String, seccion: String, obligacion: Obligacion): Aviso? =
        guardarRegla(ReglaPropia(UUID.randomUUID().toString(), texto, seccion, obligacion))

    suspend fun editarRegla(regla: ReglaPropia): Aviso? = guardarRegla(regla)

    fun borrarRegla(id: String) = editar {
        it.copy(reglasPropias = it.reglasPropias.filterNot { regla -> regla.id == id })
    }

    fun limpiarAvisoRegla() {
        mutable.update { it.copy(avisoReglaPropia = null) }
    }

    private suspend fun guardarRegla(regla: ReglaPropia): Aviso? {
        val actual = estado.value.perfil
        val error = when {
            actual == null -> Aviso(
                Gravedad.ERROR, CategoriaAviso.ARCHIVO, "No se guardó la regla",
                "El perfil no está abierto.", "La app necesita un perfil para guardar la regla.",
                "Vuelve a abrir el perfil e inténtalo de nuevo.", LugarAviso.Campo("reglasPropias"),
            )
            regla.texto.isBlank() -> Aviso(
                Gravedad.ADVERTENCIA, CategoriaAviso.FALTANTE, "Falta el texto de la regla",
                "La regla quedó sin guardar.", "El campo de texto está vacío.",
                "Escribe el texto de la regla.", LugarAviso.Campo("reglasPropias"),
            )
            else -> withContext(calculo) { Motor.revisarReglaPropia(catalogo, actual, regla) }
        }
        mutable.update { it.copy(avisoReglaPropia = error) }
        if (error != null) return error
        editar { perfil ->
            val reglas = perfil.reglasPropias
            perfil.copy(reglasPropias = if (reglas.any { it.id == regla.id }) {
                reglas.map { if (it.id == regla.id) regla else it }
            } else reglas + regla)
        }
        return null
    }

    fun alternarHerramienta(id: String) = editar { perfil ->
        elegirHerramienta(perfil, id, perfil.herramientas.none { it.id == id })
    }

    fun cambiarInstalacion(id: String, instalar: Boolean) =
        editarHerramienta(id) { it.copy(instalar = instalar) }

    fun cambiarModoHerramienta(id: String, modo: ModoHerramienta) =
        editarHerramienta(id) { it.copy(modo = modo) }

    fun cambiarModeloFijo(id: String, modelo: String?) {
        val seleccion = estado.value.perfil?.herramientas?.find { it.id == id } ?: return
        val herramienta = catalogo.herramientas.first { it.id == id }
        val modeloEfectivo = modelo ?: herramienta.modeloFijo
        val razonamientos = herramienta.modelos
            .filter { modeloEfectivo == null || it.id == modeloEfectivo }.flatMap { it.razonamientos }
        val razonamiento = seleccion.razonamientoFijo ?: herramienta.razonamientoFijo
        val reemplazo = razonamiento?.takeUnless { it in razonamientos }
        val aviso = reemplazo?.let {
            if (razonamientos.isEmpty()) AvisoAlMomento(
                ++avisoId, "El modelo elegido para «${herramienta.nombre}» no ofrece niveles de razonamiento.",
            ) else avisoCambioRazonamiento(herramienta.nombre, razonamientos.first())
        }
        editarHerramienta(id, aviso) {
            it.copy(
                modeloFijo = modelo,
                razonamientoFijo = if (reemplazo == null) it.razonamientoFijo else razonamientos.firstOrNull(),
            )
        }
    }

    fun cambiarRazonamientoFijo(id: String, razonamiento: String?) =
        editarHerramienta(id) { it.copy(razonamientoFijo = razonamiento) }

    fun cambiarModeloUso(id: String, indice: Int, modelo: String) {
        val herramienta = catalogo.herramientas.first { it.id == id }
        val seleccion = estado.value.perfil?.herramientas?.find { it.id == id } ?: return
        val uso = seleccion.usos.ifEmpty { herramienta.usosSugeridos }.getOrNull(indice) ?: return
        val niveles = herramienta.modelos.first { it.id == modelo }.razonamientos
        val razonamiento = uso.razonamiento.takeIf { it in niveles } ?: niveles.firstOrNull().orEmpty()
        val aviso = if (uso.razonamiento != razonamiento) avisoCambioRazonamiento(herramienta.nombre, razonamiento)
        else null
        editarUsos(id, indice, aviso) { it.copy(modelo = modelo, razonamiento = razonamiento) }
    }

    private fun avisoCambioRazonamiento(herramienta: String, nivel: String?): AvisoAlMomento {
        val cambio = if (nivel.isNullOrBlank()) "Se quitó el nivel de razonamiento"
        else "El nivel de razonamiento cambió a «$nivel»"
        return AvisoAlMomento(++avisoId, "$cambio en «$herramienta» porque el modelo elegido no admite el nivel anterior.")
    }

    fun cambiarCasoUso(id: String, indice: Int, texto: String) =
        editarUsos(id, indice) { it.copy(caso = texto) }

    fun cambiarNotaUso(id: String, indice: Int, texto: String) =
        editarUsos(id, indice) { it.copy(nota = texto.ifBlank { null }) }

    fun cambiarRazonamientoUso(id: String, indice: Int, razonamiento: String) =
        editarUsos(id, indice) { it.copy(razonamiento = razonamiento) }

    fun cambiarFormatoInstalador(formato: FormatoInstalador) = editarExportacion { it.copy(instalador = formato) }
    fun cambiarIncluirPerfil(incluir: Boolean) = editarExportacion { it.copy(incluirPerfil = incluir) }
    fun cambiarIncluirPorques(incluir: Boolean) = editarExportacion { it.copy(incluirPorques = incluir) }

    fun alternarArchivo(ruta: String) {
        val exportacion = estado.value.perfil?.exportacion ?: return
        val aviso = if (ruta in exportacion.excluidos) null
        else AvisoAlMomento(++avisoId, "«$ruta» no va a ir en el ZIP porque lo quitaste de la lista.")
        editar(aviso = aviso) {
            it.copy(exportacion = it.exportacion.copy(excluidos = alternar(it.exportacion.excluidos, ruta)))
        }
    }

    fun deshacerAviso(id: Long) {
        if (estado.value.avisoAlMomento?.let { it.id == id && it.puedeDeshacer } == true) deshacer()
    }

    fun mostrarMensaje(texto: String) {
        val aviso = AvisoAlMomento(++avisoId, texto, puedeDeshacer = false)
        mutable.update { it.copy(avisoAlMomento = aviso) }
    }

    fun deshacer() {
        val actual = estado.value.perfil ?: return
        val anterior = anteriores.removeLastOrNull() ?: return
        siguientes.addLast(actual)
        presentar(anterior.copy(modificadoEl = hoy()), guardar = true)
    }

    fun rehacer() {
        val actual = estado.value.perfil ?: return
        val siguiente = siguientes.removeLastOrNull() ?: return
        apilarAnterior(actual)
        presentar(siguiente.copy(modificadoEl = hoy()), guardar = true)
    }

    fun guardarAhora(): Job? {
        tareaAutoguardado?.cancel()
        tareaAutoguardado = null
        if (revision == guardada) return null
        return alcanceGuardado.launch {
            escritura.withLock {
                if (revision == guardada) return@withLock
                val perfil = estado.value.perfil ?: return@withLock
                val version = revision
                try {
                    repositorio.guardar(perfil, archivosDel(perfil))
                    guardada = version
                    mutable.update { it.copy(errorGuardado = null) }
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (_: Exception) {
                    mutable.update { it.copy(errorGuardado = "El almacenamiento no aceptó los cambios. Comprueba que tengas espacio y pulsa «Reintentar».") }
                }
            }
        }
    }

    override fun onCleared() {
        guardarAhora()
        super.onCleared()
    }

    private fun editar(
        aviso: AvisoAlMomento? = null,
        cambio: (Perfil) -> Perfil,
    ) {
        val actual = estado.value.perfil ?: return
        val siguiente = cambio(actual)
        if (actual == siguiente) return
        apilarAnterior(actual)
        siguientes.clear()
        presentar(siguiente.copy(modificadoEl = hoy()), guardar = true, aviso = aviso)
    }

    private fun apilarAnterior(perfil: Perfil) {
        anteriores.addLast(perfil)
        if (anteriores.size > 30) anteriores.removeFirst()
    }

    private fun presentar(
        perfil: Perfil,
        guardar: Boolean,
        inmediato: Boolean = false,
        aviso: AvisoAlMomento? = null,
    ) {
        mutable.update {
            it.copy(
                perfil = perfil, calculando = true, puedeDeshacer = anteriores.isNotEmpty(),
                puedeRehacer = siguientes.isNotEmpty(), errorCalculo = null, errorObjetivo = null, avisoAlMomento = aviso,
            )
        }
        val enHistorial = (anteriores.asSequence() + siguientes.asSequence() + sequenceOf(perfil))
            .flatMap { it.skillsTerceros.asSequence().map { skill -> skill.nombre } }.toSet()
        adjuntos.keys.retainAll(enHistorial)
        val archivos = archivosDel(perfil)
        tareaCalculo?.cancel()
        tareaCalculo = viewModelScope.launch {
            if (!inmediato) delay(180)
            try {
                val fecha = hoy()
                val (exportacion, rutas) = withContext(calculo) {
                    val exportacion = Motor.exportar(catalogo, perfil, fecha, archivos)
                    val disponibles = if (perfil.exportacion.excluidos.isEmpty()) exportacion else {
                        val completo = perfil.copy(exportacion = perfil.exportacion.copy(excluidos = emptyList()))
                        Motor.exportar(catalogo, completo, fecha, archivos)
                    }
                    exportacion to disponibles.archivos.map { it.ruta }
                }
                mutable.update {
                    it.copy(
                        resuelta = exportacion.resueltas[perfil.destinoPrincipal],
                        exportacion = exportacion, rutasExportables = rutas, calculando = false,
                    )
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                mutable.update {
                    it.copy(
                        resuelta = null, exportacion = null, rutasExportables = emptyList(),
                        calculando = false,
                        errorCalculo = error.localizedMessage?.takeIf(String::isNotBlank)
                            ?: "La app no pudo generar los archivos. Revisa los ajustes de la configuración y vuelve a intentarlo.",
                    )
                }
            }
        }
        if (guardar) {
            revision++
            tareaAutoguardado?.cancel()
            tareaAutoguardado = viewModelScope.launch {
                delay(600)
                tareaAutoguardado = null
                guardarAhora()
            }
        }
    }

    private fun editarHerramienta(
        id: String,
        aviso: AvisoAlMomento? = null,
        cambio: (HerramientaPerfil) -> HerramientaPerfil,
    ) = editar(aviso = aviso) { perfil ->
        perfil.copy(herramientas = perfil.herramientas.map { if (it.id == id) cambio(it) else it })
    }

    private fun editarUsos(
        id: String,
        indice: Int,
        aviso: AvisoAlMomento? = null,
        cambio: (UsoModelo) -> UsoModelo,
    ) = editarHerramienta(id, aviso) { seleccion ->
        val usos = seleccion.usos.ifEmpty { catalogo.herramientas.first { it.id == id }.usosSugeridos }
        seleccion.copy(usos = usos.mapIndexed { i, uso -> if (i == indice) cambio(uso) else uso })
    }

    private fun editarExportacion(cambio: (OpcionesExportacion) -> OpcionesExportacion) =
        editar { it.copy(exportacion = cambio(it.exportacion)) }

    private fun seleccionar(perfil: Perfil, id: String, valor: JsonElement): Perfil =
        perfil.copy(selecciones = perfil.selecciones + (id to valor))

    private fun elegirHerramienta(perfil: Perfil, id: String, activar: Boolean): Perfil {
        val herramientas = perfil.herramientas
        return perfil.copy(herramientas = when {
            !activar -> herramientas.filterNot { it.id == id }
            herramientas.any { it.id == id } -> herramientas
            else -> herramientas + HerramientaPerfil(id)
        })
    }

    private fun <T> List<T>.mover(indice: Int, destino: Int): List<T> {
        if (indice == destino || indice !in indices || destino !in indices) return this
        return toMutableList().apply { add(destino, removeAt(indice)) }
    }

    private fun <T> alternar(lista: List<T>, valor: T): List<T> =
        if (valor in lista) lista - valor else lista + valor

    private fun hoy() = LocalDate.now().toString()
}

/** El .zip se llama como la configuración (pedido del usuario: no se pide otro nombre al final). */
internal fun Perfil.nombreArchivoZip(): String {
    val seguro = nombre.trim().map { if (it.isISOControl() || it in "/\\:*?\"<>|") '_' else it }
        .joinToString("").take(60).trim(' ', '.')
    return "${seguro.ifEmpty { Slug.de(nombre) }}.zip"
}


internal fun Catalogo.tituloReferencia(referencia: String): String {
    if (referencia.startsWith("herramienta:")) {
        return herramientas.find { it.id == referencia.substringAfter(':') }?.nombre ?: "Herramienta desconocida"
    }
    val opcion = modulos.firstNotNullOfOrNull { modulo ->
        modulo.opciones.find { it.id == referencia.substringBefore('=') }
    } ?: return "Opción desconocida"
    val valor = opcion.valores.find { it.id == referencia.substringAfter('=', "") }
    return if (valor == null) opcion.titulo else "${opcion.titulo} · ${valor.titulo}"
}

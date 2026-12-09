package com.example.tutoriamovil2.Estudiante

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.FiltroTutores
import com.example.tutoriamovil2.data.TutoriasRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CarreraDto
import com.example.tutoriamovil2.red.dto.MateriaDto
import com.example.tutoriamovil2.red.dto.TutorDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.tutoriamovil2.data.RegistroRepositorio

sealed class EstadoExplorar {
    data object Cargando : EstadoExplorar()
    data class Exito(val tutores: List<TutorDto>, val total: Int, val cargandoMas: Boolean) : EstadoExplorar()
    data object Vacio : EstadoExplorar()
    data class Error(val mensaje: String) : EstadoExplorar()
}
/** Lo que muestran los chips: si filtra por la carrera propia y la materia elegida. */

data class FiltrosVisibles(
    val miCarrera: CarreraDto?,
    val soloMiCarrera: Boolean,
    val materia: MateriaDto?,
    val modalidad: String?,
    val busqueda: String = "",
    val carreraElegida: CarreraDto? = null,
){

    val tieneFiltrosActivos: Boolean
        get() = carreraElegida != null || busqueda.isNotBlank() ||
                materia != null ||
                modalidad != null ||
                (miCarrera != null && !soloMiCarrera)
}
class ExplorarViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TutoriasRepositorio(ApiCliente.tutorias(app))
    private val auth = AuthRepositorio(ApiCliente.auth(app))

    private val registro = RegistroRepositorio(ApiCliente.registro(app))

    private var carrerasCache: Map<Long, String>? = null
    private val _estado =
        MutableLiveData<EstadoExplorar>(EstadoExplorar.Cargando)

    val estado: LiveData<EstadoExplorar> = _estado

    private val _filtros =
        MutableLiveData(FiltrosVisibles(null, true, null, null))

    val filtros: LiveData<FiltrosVisibles> = _filtros

    private var miCarrera: CarreraDto? = null
    private var soloMiCarrera = true
    private var carreraElegida: CarreraDto? = null

    private fun carreraActivaId(): Long? =
        carreraElegida?.id ?: if (soloMiCarrera) miCarrera?.id else null
    private var materia: MateriaDto? = null
    private var modalidad: String? = null
    private var busqueda = ""

    private val tutores = mutableListOf<TutorDto>()

    private var pagina = 1
    private var ultimaPagina = 1
    private var total = 0
    private var consulta: Job? = null
    private var iniciado = false

    // CARGA INICIAL
    fun iniciar() {
        if (iniciado) return

        iniciado = true
        _estado.value = EstadoExplorar.Cargando

        viewModelScope.launch {

            val yo = auth.yo()

            if (yo is Resultado.Exito) {
                miCarrera = yo.dato.usuario.carrera
                    ?: yo.dato.usuario.carreraId?.let {
                        CarreraDto(it, "Mi carrera", null)
                    }
            }

            if (miCarrera == null) {
                soloMiCarrera = false
            }

            publicarFiltros()
            consultar(espera = 0L)
        }
    }

    fun reintentar() = consultar(espera = 0L)

    // LIMPIAR TODOS LOS FILTROS
    fun limpiarFiltros() {
        busqueda = ""
        soloMiCarrera = miCarrera != null
        carreraElegida = null
        materia = null
        modalidad = null

        publicarFiltros()
        consultar(espera = 0L)
    }

    // BUSCAR POR NOMBRE
    fun buscar(texto: String) {
        val limpio = texto.trim()

        if (limpio == busqueda) return

        busqueda = limpio

        publicarFiltros()
        consultar(espera = 350L)
    }

    // FILTRAR POR CARRERA
    fun usarMiCarrera(soloLaMia: Boolean) {
        val valor = soloLaMia && miCarrera != null

        if (valor == soloMiCarrera && carreraElegida == null) return

        carreraElegida = null

        soloMiCarrera = valor
        materia = null

        publicarFiltros()
        consultar(espera = 0L)
    }

    fun elegirCarrera(carrera: CarreraDto) {
        if (carrera.id == miCarrera?.id) {
            usarMiCarrera(true)
            return
        }
        if (carreraElegida?.id == carrera.id) return
        carreraElegida = carrera
        soloMiCarrera = false
        materia = null
        publicarFiltros()
        consultar(espera = 0L)
    }

    // FILTRAR POR MATERIA
    fun elegirMateria(nueva: MateriaDto?) {
        if (nueva?.id == materia?.id) return

        materia = nueva

        publicarFiltros()
        consultar(espera = 0L)
    }

    // FILTRAR POR MODALIDAD
    fun filtrarModalidad(nueva: String?) {
        if (nueva == modalidad) return

        modalidad = nueva

        publicarFiltros()
        consultar(espera = 0L)
    }

    // CONSULTAR MATERIAS DISPONIBLES
    suspend fun materiasParaFiltro(): Resultado<List<MateriaDto>> =
        repo.obtenerMaterias(
            carreraActivaId()
        )

    // CARGAR MÁS TUTORES
    fun cargarMas() {
        val actual = _estado.value

        if (
            actual !is EstadoExplorar.Exito ||
            actual.cargandoMas ||
            pagina >= ultimaPagina
        ) return

        if (consulta?.isActive == true) return

        _estado.value = actual.copy(cargandoMas = true)

        consulta = viewModelScope.launch {

            when (
                val res = repo.obtenerTutores(
                    filtroActual(),
                    pagina + 1
                )
            ) {
                is Resultado.Exito -> {
                    pagina =
                        res.dato.meta?.paginaActual ?: (pagina + 1)

                    ultimaPagina =
                        res.dato.meta?.ultimaPagina ?: pagina

                    tutores.addAll(
                        res.dato.data.filter { nuevo ->
                            tutores.none { it.id == nuevo.id }
                        }
                    )

                    publicarLista()
                }

                else -> {
                    _estado.value =
                        actual.copy(cargandoMas = false)
                }
            }
        }
    }

    suspend fun carrerasParaFiltro(): Map<Long, String> {

        carrerasCache?.let { return it }

        return when (val res = registro.carreras()) {

            is Resultado.Exito -> {

                val carreras = res.dato.data.associate {
                    it.id to it.nombre
                }

                carrerasCache = carreras

                carreras
            }

            else -> emptyMap()
        }
    }



    // CONSULTAR TUTORES
    private fun consultar(espera: Long) {
        consulta?.cancel()

        consulta = viewModelScope.launch {

            if (espera > 0) delay(espera)

            _estado.value = EstadoExplorar.Cargando

            when (
                val res = repo.obtenerTutores(
                    filtroActual(),
                    1
                )
            ) {
                is Resultado.Exito -> {

                    tutores.clear()
                    tutores.addAll(res.dato.data)

                    pagina =
                        res.dato.meta?.paginaActual ?: 1

                    ultimaPagina =
                        res.dato.meta?.ultimaPagina ?: 1

                    total =
                        res.dato.meta?.total ?: res.dato.data.size

                    publicarLista()
                }

                is Resultado.ErrorApi -> {
                    _estado.value =
                        if (res.codigo == 404) {
                            EstadoExplorar.Vacio
                        } else {
                            EstadoExplorar.Error(res.mensaje)
                        }
                }

                else -> {
                    _estado.value =
                        EstadoExplorar.Error(res.mensajeError())
                }
            }
        }
    }

    private fun publicarLista() {
        _estado.value = if (tutores.isEmpty()) {
            EstadoExplorar.Vacio
        } else {
            EstadoExplorar.Exito(
                tutores.toList(),
                maxOf(total, tutores.size),
                cargandoMas = false
            )
        }
    }

    // ACTUALIZAR LOS FILTROS VISIBLES
    private fun publicarFiltros() {
        _filtros.value = FiltrosVisibles(
            miCarrera = miCarrera,
            soloMiCarrera = soloMiCarrera,
            materia = materia,
            modalidad = modalidad,
            busqueda = busqueda,
            carreraElegida = carreraElegida
        )
    }

    private fun filtroActual() = FiltroTutores(
        carreraId = carreraActivaId(),
        materiaId = materia?.id,
        modalidad = modalidad,
        buscar = busqueda,
    )
}

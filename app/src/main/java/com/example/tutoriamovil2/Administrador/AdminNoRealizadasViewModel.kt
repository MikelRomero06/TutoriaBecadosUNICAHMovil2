package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.NoRealizadaDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Filtros de la pantalla. La API acepta un solo `tipo` por llamada, por eso las inasistencias llevan dos. */
enum class FiltroNoRealizada(val tipos: List<String?>) {
    TODAS(listOf(null)),
    TUTOR(listOf("CANCELADA_TUTOR")),
    ESTUDIANTE(listOf("CANCELADA_ESTUDIANTE")),
    INASISTENCIAS(listOf("NO_ASISTIO_ESTUDIANTE", "NO_ASISTIO_TUTOR")),
}

enum class FiltroRevision(val valor: Int?) { TODAS(null), PENDIENTES(0), REVISADAS(1) }

/** TutorÃ­as no realizadas con filtro y paginaciÃ³n simple. */
class AdminNoRealizadasViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _filtro = MutableLiveData(FiltroNoRealizada.TODAS)
    val filtro: LiveData<FiltroNoRealizada> = _filtro

    private val _revision = MutableLiveData(FiltroRevision.TODAS)
    val revision: LiveData<FiltroRevision> = _revision

    private val _estado = MutableLiveData<EstadoLista<NoRealizadaDto>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<NoRealizadaDto>> = _estado

    private val _total = MutableLiveData(0)
    val total: LiveData<Int> = _total

    private val _cargandoMas = MutableLiveData(false)
    val cargandoMas: LiveData<Boolean> = _cargandoMas

    /** Aviso de un solo uso (error al cargar mÃ¡s pÃ¡ginas). */
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    /** Avance de cada `tipo` consultado: Ãºltima pÃ¡gina leÃ­da y si quedan mÃ¡s. */
    private class Cursor(val tipo: String?) {
        var pagina = 0
        var hayMas = true
        var total = 0
    }

    private var cursores = listOf<Cursor>()
    private val items = mutableListOf<NoRealizadaDto>()
    private var trabajo: Job? = null

    init {
        cargar()
    }

    fun elegirFiltro(nuevo: FiltroNoRealizada) {
        if (_filtro.value == nuevo) return
        _filtro.value = nuevo
        cargar()
    }

    fun elegirRevision(nueva: FiltroRevision) {
        if (_revision.value == nueva) return
        _revision.value = nueva
        cargar()
    }

    fun limpiarFiltros() {
        if (_filtro.value == FiltroNoRealizada.TODAS && _revision.value == FiltroRevision.TODAS) return
        _filtro.value = FiltroNoRealizada.TODAS
        _revision.value = FiltroRevision.TODAS
        cargar()
    }

    fun recargar() = cargar()

    fun consumirMensaje() {
        _mensaje.value = null
    }

    private val revisando = mutableSetOf<Long>()

    /** Marca el caso como revisado y lo actualiza en la lista sin recargarla. */
    fun revisar(id: Long) {
        if (!revisando.add(id)) return
        viewModelScope.launch {
            when (val res = repo.revisarNoRealizada(id)) {
                is Resultado.Exito -> {
                    // Recargar desde el servidor para actualizar el total y la paginación.
                    cargar()
                    _mensaje.value = getApplication<Application>().getString(R.string.admin_nr_revisado_ok)
                }
                else -> _mensaje.value = res.mensajeError()
            }
            revisando.remove(id)
        }
    }

    fun hayMas(): Boolean = cursores.any { it.hayMas }

    fun cargarMas() {
        if (_cargandoMas.value == true || trabajo?.isActive == true || !hayMas()) return
        pedir(primera = false)
    }

    private fun cargar() {
        trabajo?.cancel()
        cursores = (_filtro.value ?: FiltroNoRealizada.TODAS).tipos.map { Cursor(it) }
        items.clear()
        _total.value = 0
        _cargandoMas.value = false
        _estado.value = EstadoLista.Cargando
        pedir(primera = true)
    }

    private fun pedir(primera: Boolean) {
        if (!primera) _cargandoMas.value = true
        trabajo = viewModelScope.launch {
            val nuevos = mutableListOf<NoRealizadaDto>()
            for (cursor in cursores.filter { it.hayMas }) {
                when (val res = repo.noRealizadas(cursor.tipo, cursor.pagina + 1, _revision.value?.valor)) {
                    is Resultado.Exito -> {
                        cursor.pagina += 1
                        cursor.hayMas = res.dato.hayMas
                        cursor.total = res.dato.meta?.total ?: (cursor.total + res.dato.items.size)
                        nuevos.addAll(res.dato.items)
                    }
                    else -> {
                        _cargandoMas.value = false
                        if (items.isEmpty() && nuevos.isEmpty()) {
                            _estado.value = EstadoLista.Error(res.mensajeError())
                        } else {
                            items.addAll(nuevos)
                            publicar()
                            _mensaje.value = res.mensajeError()
                        }
                        return@launch
                    }
                }
            }
            items.addAll(nuevos)
            _cargandoMas.value = false
            publicar()
        }
    }

    private fun publicar() {
        val ordenadas = items.distinctBy { it.id }.sortedByDescending { it.creadaEn.orEmpty() }
        _total.value = cursores.sumOf { it.total }
        _estado.value = if (ordenadas.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(ordenadas)
    }
}


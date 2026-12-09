package com.example.tutoriamovil2.Administrador

import com.example.tutoriamovil2.base.FiltroListado

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CambioFotoDto
import com.example.tutoriamovil2.red.dto.PostulacionDto
import kotlinx.coroutines.launch

enum class TabAprobaciones { CUENTAS, FOTOS, POSTULACIONES }

sealed class EstadoLista<out T> {
    data object Cargando : EstadoLista<Nothing>()
    data class Exito<T>(val items: List<T>) : EstadoLista<T>()
    data object Vacio : EstadoLista<Nothing>()
    data class Error(val mensaje: String) : EstadoLista<Nothing>()
}

/** Cambios de foto y postulaciones pendientes, con sus acciones de aprobar y rechazar. */
class AdminAprobacionesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _tab = MutableLiveData(TabAprobaciones.CUENTAS)
    val tab: LiveData<TabAprobaciones> = _tab

    private val _fotos = MutableLiveData<EstadoLista<CambioFotoDto>>(EstadoLista.Cargando)
    val fotos: LiveData<EstadoLista<CambioFotoDto>> = _fotos

    private val _postulaciones = MutableLiveData<EstadoLista<PostulacionDto>>(EstadoLista.Cargando)
    val postulaciones: LiveData<EstadoLista<PostulacionDto>> = _postulaciones

    /** True mientras se envía una aprobación o rechazo: bloquea los botones de todas las tarjetas. */
    private val _procesando = MutableLiveData(false)
    val procesando: LiveData<Boolean> = _procesando

    /** Aviso para mostrar una vez (Toast); el fragment lo consume con [consumirMensaje]. */
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val listaFotos = mutableListOf<CambioFotoDto>()
    private val listaPostulaciones = mutableListOf<PostulacionDto>()

    fun elegirTab(nuevo: TabAprobaciones) {
        _tab.value = nuevo
    }

    var filtro = FiltroListado()
        private set

    /** Búsqueda y orden de fotos y postulaciones (las cuentas tienen el suyo). */
    fun filtrar(nuevo: FiltroListado) {
        if (nuevo == filtro) return
        filtro = nuevo
        cargarFotos(forzarCarga = true)
        cargarPostulaciones(forzarCarga = true)
    }

    fun cargarTodo() {
        cargarFotos()
        cargarPostulaciones()
    }

    fun recargarActual() = if (_tab.value == TabAprobaciones.FOTOS) cargarFotos(forzarCarga = true) else cargarPostulaciones(forzarCarga = true)

    val hayMasFotos = MutableLiveData(false)
    val cargandoFotos = MutableLiveData(false)
    private var paginaFotos = 0
    private var trabajoFotos: kotlinx.coroutines.Job? = null

    fun cargarFotos(forzarCarga: Boolean = false, mas: Boolean = false) {
        if (mas && (trabajoFotos?.isActive == true || hayMasFotos.value != true)) return
        if (!mas) trabajoFotos?.cancel()
        cargandoFotos.value = true
        // Si ya hay lista en pantalla se refresca sin tapar el contenido con el indicador de carga.
        if (!mas && (forzarCarga || _fotos.value !is EstadoLista.Exito)) _fotos.value = EstadoLista.Cargando
        trabajoFotos = viewModelScope.launch {
            val siguiente = if (mas) paginaFotos + 1 else 1
            when (val res = repo.cambiosFoto(siguiente, filtro)) {
                is Resultado.Exito -> {
                    if (!mas) listaFotos.clear()
                    listaFotos.addAll(res.dato.items)
                    paginaFotos = siguiente
                    hayMasFotos.value = res.dato.hayMas
                    publicarFotos()
                }
                else -> if (mas) _mensaje.value = res.mensajeError() else _fotos.value = EstadoLista.Error(res.mensajeError())
            }
            cargandoFotos.value = false
        }
    }

    val hayMasPostulaciones = MutableLiveData(false)
    val cargandoPostulaciones = MutableLiveData(false)
    var errorMasPostulaciones = false
        private set
    private var paginaPostulaciones = 0
    private var trabajoPostulaciones: kotlinx.coroutines.Job? = null

    fun cargarPostulaciones(forzarCarga: Boolean = false, mas: Boolean = false) {
        if (mas && (trabajoPostulaciones?.isActive == true || hayMasPostulaciones.value != true)) return
        if (!mas) trabajoPostulaciones?.cancel()
        errorMasPostulaciones = false
        cargandoPostulaciones.value = true
        if (!mas && (forzarCarga || _postulaciones.value !is EstadoLista.Exito)) _postulaciones.value = EstadoLista.Cargando
        trabajoPostulaciones = viewModelScope.launch {
            val siguiente = if (mas) paginaPostulaciones + 1 else 1
            when (val res = repo.postulaciones(siguiente, filtro)) {
                is Resultado.Exito -> {
                    if (!mas) listaPostulaciones.clear()
                    listaPostulaciones.addAll(res.dato.items.filter { nuevo -> listaPostulaciones.none { it.id == nuevo.id } })
                    paginaPostulaciones = res.dato.meta?.paginaActual ?: siguiente
                    hayMasPostulaciones.value = res.dato.hayMas
                    publicarPostulaciones()
                }
                else -> if (mas) {
                    errorMasPostulaciones = true
                    _mensaje.value = res.mensajeError()
                } else _postulaciones.value = EstadoLista.Error(res.mensajeError())
            }
            cargandoPostulaciones.value = false
        }
    }

    fun aprobarFoto(id: Long) = ejecutar(
        llamada = { repo.aprobarFoto(id) },
        exito = R.string.admin_aprobado,
        quitar = { listaFotos.removeAll { it.id == id }; publicarFotos() },
        recargar = { cargarFotos() },
    )

    fun rechazarFoto(id: Long, motivo: String) = ejecutar(
        llamada = { repo.rechazarFoto(id, motivo) },
        exito = R.string.admin_rechazado,
        quitar = { listaFotos.removeAll { it.id == id }; publicarFotos() },
        recargar = { cargarFotos() },
    )

    fun aprobarPostulacion(id: Long) = ejecutar(
        llamada = { repo.aprobarPostulacion(id) },
        exito = R.string.admin_aprobado,
        quitar = { listaPostulaciones.removeAll { it.id == id }; publicarPostulaciones() },
        recargar = { cargarPostulaciones() },
    )

    fun rechazarPostulacion(id: Long, motivo: String) = ejecutar(
        llamada = { repo.rechazarPostulacion(id, motivo) },
        exito = R.string.admin_rechazado,
        quitar = { listaPostulaciones.removeAll { it.id == id }; publicarPostulaciones() },
        recargar = { cargarPostulaciones() },
    )

    fun consumirMensaje() {
        _mensaje.value = null
    }

    private fun ejecutar(
        llamada: suspend () -> Resultado<Unit>,
        @StringRes exito: Int,
        quitar: () -> Unit,
        recargar: () -> Unit,
    ) {
        // Evita aprobar o rechazar dos veces si tocan seguido.
        if (_procesando.value == true) return
        _procesando.value = true
        viewModelScope.launch {
            when (val res = llamada()) {
                is Resultado.Exito -> {
                    quitar()
                    avisar(exito)
                }
                is Resultado.ErrorApi ->
                    // 409 / 404: otro administrador ya resolvió este caso.
                    if (res.esConflicto || res.esNoEncontrado) {
                        avisar(R.string.admin_ya_resuelta)
                        recargar()
                    } else {
                        _mensaje.value = res.mensaje
                    }
                is Resultado.ErrorValidacion -> _mensaje.value = res.errores["motivo"]?.firstOrNull() ?: res.mensaje
                else -> _mensaje.value = res.mensajeError()
            }
            _procesando.value = false
        }
    }

    private fun avisar(@StringRes texto: Int) {
        _mensaje.value = getApplication<Application>().getString(texto)
    }

    private fun publicarFotos() {
        _fotos.value = if (listaFotos.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(listaFotos.toList())
    }

    private fun publicarPostulaciones() {
        _postulaciones.value =
            if (listaPostulaciones.isEmpty() && hayMasPostulaciones.value != true) EstadoLista.Vacio else EstadoLista.Exito(listaPostulaciones.toList())
    }
}

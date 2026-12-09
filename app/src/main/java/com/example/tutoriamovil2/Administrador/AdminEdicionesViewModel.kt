package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.FiltroListado
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.EdicionAdminDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Solicitudes de cambio de datos de estudiantes, con aprobar y rechazar. */
class AdminEdicionesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _estado = MutableLiveData<EstadoLista<EdicionAdminDto>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<EdicionAdminDto>> = _estado

    val hayMas = MutableLiveData(false)
    val cargando = MutableLiveData(false)

    private val _procesando = MutableLiveData(false)
    val procesando: LiveData<Boolean> = _procesando

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val lista = mutableListOf<EdicionAdminDto>()
    private var pagina = 0
    private var trabajo: Job? = null
    var filtro = FiltroListado()
        private set

    fun filtrar(nuevo: FiltroListado) {
        if (nuevo == filtro) return
        filtro = nuevo
        cargar(forzarCarga = true)
    }

    var errorMas = false
        private set

    fun cargar(forzarCarga: Boolean = false, mas: Boolean = false) {
        if (mas && (trabajo?.isActive == true || hayMas.value != true)) return
        if (!mas) trabajo?.cancel()
        errorMas = false
        cargando.value = true
        if (!mas && (forzarCarga || _estado.value !is EstadoLista.Exito)) _estado.value = EstadoLista.Cargando
        trabajo = viewModelScope.launch {
            val siguiente = if (mas) pagina + 1 else 1
            when (val res = repo.edicionesPerfil(siguiente, filtro)) {
                is Resultado.Exito -> {
                    if (!mas) lista.clear()
                    lista.addAll(res.dato.items.filter { nuevo -> lista.none { it.id == nuevo.id } })
                    pagina = res.dato.meta?.paginaActual ?: siguiente
                    hayMas.value = res.dato.hayMas
                    publicar()
                }
                else -> if (mas) {
                    errorMas = true
                    _mensaje.value = res.mensajeError()
                } else _estado.value = EstadoLista.Error(res.mensajeError())
            }
            cargando.value = false
        }
    }

    fun aprobar(id: Long) = ejecutar({ repo.aprobarEdicionPerfil(id) }, R.string.admin_aprobado)

    fun rechazar(id: Long, motivo: String) = ejecutar({ repo.rechazarEdicionPerfil(id, motivo) }, R.string.admin_rechazado)

    fun consumirMensaje() {
        _mensaje.value = null
    }

    private fun ejecutar(llamada: suspend () -> Resultado<Unit>, @StringRes exito: Int) {
        if (_procesando.value == true) return
        _procesando.value = true
        viewModelScope.launch {
            when (val res = llamada()) {
                is Resultado.Exito -> {
                    _mensaje.value = getApplication<Application>().getString(exito)
                    cargar()
                }
                is Resultado.ErrorApi ->
                    if (res.esConflicto || res.esNoEncontrado) {
                        _mensaje.value = getApplication<Application>().getString(R.string.admin_ya_resuelta)
                        cargar()
                    } else {
                        _mensaje.value = res.mensaje
                    }
                is Resultado.ErrorValidacion -> _mensaje.value = res.errores["motivo"]?.firstOrNull() ?: res.mensaje
                else -> _mensaje.value = res.mensajeError()
            }
            _procesando.value = false
        }
    }

    private fun publicar() {
        _estado.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista.toList())
    }
}

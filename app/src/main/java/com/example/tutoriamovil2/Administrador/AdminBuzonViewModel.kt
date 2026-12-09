package com.example.tutoriamovil2.Administrador

import android.app.Application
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
import com.example.tutoriamovil2.red.dto.SugerenciaDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Bandeja de sugerencias y quejas, con pestaña de estado y filtro por tipo. */
class AdminBuzonViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _estado = MutableLiveData<EstadoLista<SugerenciaDto>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<SugerenciaDto>> = _estado

    /** ABIERTA, EN_REVISION o CERRADA. */
    private val _pestana = MutableLiveData("ABIERTA")
    val pestana: LiveData<String> = _pestana

    /** null (todos), SUGERENCIA o QUEJA. */
    private val _tipo = MutableLiveData<String?>(null)
    val tipo: LiveData<String?> = _tipo

    val hayMas = MutableLiveData(false)
    val cargando = MutableLiveData(false)

    private val _procesando = MutableLiveData(false)
    val procesando: LiveData<Boolean> = _procesando

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    /** Resultado del último intento de responder; el diálogo lo consume y lo deja en null. */
    val resultadoRespuesta = MutableLiveData<Resultado<SugerenciaDto>?>(null)

    private val lista = mutableListOf<SugerenciaDto>()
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

    fun elegirPestana(valor: String) {
        if (_pestana.value == valor) return
        _pestana.value = valor
        cargar(forzarCarga = true)
    }

    fun elegirTipo(valor: String?) {
        if (_tipo.value == valor) return
        _tipo.value = valor
        cargar(forzarCarga = true)
    }

    fun cargar(forzarCarga: Boolean = false, mas: Boolean = false) {
        if (mas && (trabajo?.isActive == true || hayMas.value != true)) return
        if (!mas) trabajo?.cancel()
        errorMas = false
        cargando.value = true
        if (!mas && (forzarCarga || _estado.value !is EstadoLista.Exito)) _estado.value = EstadoLista.Cargando
        val estadoPedido = _pestana.value ?: "ABIERTA"
        val tipoPedido = _tipo.value
        trabajo = viewModelScope.launch {
            val siguiente = if (mas) pagina + 1 else 1
            when (val res = repo.sugerencias(estadoPedido, tipoPedido, siguiente, filtro)) {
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

    fun tomar(id: Long) {
        if (_procesando.value == true) return
        _procesando.value = true
        viewModelScope.launch {
            val res = repo.tomarSugerencia(id)
            if (res is Resultado.Exito) {
                _mensaje.value = texto(R.string.buzon_admin_tomada)
                cargar()
            } else if (esYaAtendido(res)) {
                _mensaje.value = texto(R.string.buzon_admin_ya_atendido)
                cargar()
            } else {
                _mensaje.value = res.mensajeError()
            }
            _procesando.value = false
        }
    }

    fun responder(id: Long, respuesta: String) {
        if (_procesando.value == true) return
        _procesando.value = true
        viewModelScope.launch {
            val res = repo.responderSugerencia(id, respuesta)
            if (res is Resultado.Exito) {
                _mensaje.value = texto(R.string.buzon_admin_respondida)
                cargar()
            } else if (esYaAtendido(res)) {
                _mensaje.value = texto(R.string.buzon_admin_ya_atendido)
                cargar()
            }
            resultadoRespuesta.value = res
            _procesando.value = false
        }
    }

    fun consumirMensaje() {
        _mensaje.value = null
    }

    private fun esYaAtendido(res: Resultado<*>) = res is Resultado.ErrorApi && (res.esConflicto || res.esNoEncontrado)

    private fun texto(recurso: Int) = getApplication<Application>().getString(recurso)

    private fun publicar() {
        _estado.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista.toList())
    }
}

package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.BitacoraDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Bitácora de eventos con el filtro "requiere atención" y paginación simple. */
class AdminBitacoraViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _soloAtencion = MutableLiveData(false)
    val soloAtencion: LiveData<Boolean> = _soloAtencion

    private val _estado = MutableLiveData<EstadoLista<BitacoraDto>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<BitacoraDto>> = _estado

    /** Aviso de un solo uso (error al cargar más páginas). */
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val items = mutableListOf<BitacoraDto>()
    private var pagina = 0
    private var hayMas = true
    private var trabajo: Job? = null

    private val _total = MutableLiveData<Int?>(null)
    val total: LiveData<Int?> = _total

    init {
        cargar()
    }

    fun seleccionarAtencion(activo: Boolean) {
        if (_soloAtencion.value == activo) return
        _soloAtencion.value = activo
        cargar()
    }

    fun recargar() = cargar()

    fun consumirMensaje() {
        _mensaje.value = null
    }

    fun cargarMas() {
        if (!hayMas || trabajo?.isActive == true) return
        pedir()
    }

    private fun cargar() {
        trabajo?.cancel()
        items.clear()
        _total.value = null
        pagina = 0
        hayMas = true
        _estado.value = EstadoLista.Cargando
        pedir()
    }

    private fun pedir() {
        trabajo = viewModelScope.launch {
            val res = repo.bitacora(
                pendientes = false,
                requiereAtencion = _soloAtencion.value == true,
                pagina = pagina + 1,
            )
            when (res) {
                is Resultado.Exito -> {
                    pagina += 1
                    hayMas = res.dato.hayMas
                    items.addAll(res.dato.items)
                    val lista = items.distinctBy { it.id }
                    _total.value = res.dato.meta?.total ?: if (!hayMas) lista.size else null
                    _estado.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista)
                }
                else ->
                    if (items.isEmpty()) _estado.value = EstadoLista.Error(res.mensajeError())
                    else _mensaje.value = res.mensajeError()
            }
        }
    }
}



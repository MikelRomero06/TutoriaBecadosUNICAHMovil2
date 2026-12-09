package com.example.tutoriamovil2.Administrador

import com.example.tutoriamovil2.base.FiltroListado

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.llamarApi
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.RechazoCuentaPeticion
import com.example.tutoriamovil2.red.dto.UsuarioDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class CuentasViewModel(app: Application) : AndroidViewModel(app) {
    private val api = ApiCliente.admin(app)
    val estado = MutableLiveData<EstadoLista<UsuarioDto>>(EstadoLista.Cargando)
    val procesando = MutableLiveData(false)
    val cargando = MutableLiveData(false)
    val mensaje = MutableLiveData<String?>()
    val hayMas = MutableLiveData(false)
    private var pagina = 0
    private val lista = mutableListOf<UsuarioDto>()
    private var trabajo: Job? = null

    var filtro = FiltroListado()
        private set

    fun filtrar(nuevo: FiltroListado) {
        if (nuevo == filtro) return
        filtro = nuevo
        cargar()
    }

    fun cargar(reiniciar: Boolean = true) {
        if (reiniciar) trabajo?.cancel()
        else if (trabajo?.isActive == true || hayMas.value != true) return
        if (reiniciar) estado.value = EstadoLista.Cargando
        cargando.value = true
        trabajo = viewModelScope.launch {
            val siguiente = if (reiniciar) 1 else pagina + 1
            when (val res = llamarApi({ api.cuentas(siguiente, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) }) { it }) {
                is Resultado.Exito -> {
                    if (reiniciar) lista.clear()
                    lista.addAll(res.dato.data)
                    pagina = siguiente
                    hayMas.value = siguiente < (res.dato.meta?.ultimaPagina ?: siguiente)
                    publicar()
                }
                else -> if (reiniciar) estado.value = EstadoLista.Error(res.mensajeError())
                    else mensaje.value = res.mensajeError()
            }
            cargando.value = false
        }
    }

    fun revisar(id: Long, categoria: String? = null, motivo: String = "") {
        if (procesando.value == true) return
        procesando.value = true
        viewModelScope.launch {
            val res = llamarApi({
                if (categoria == null) api.aprobarCuenta(id)
                else api.rechazarCuenta(id, RechazoCuentaPeticion(categoria, motivo))
            }) { it.data }
            when (res) {
                is Resultado.Exito -> {
                    mensaje.value = getApplication<Application>().getString(if (categoria == null) R.string.admin_aprobado else R.string.admin_rechazado)
                    cargar()
                }
                is Resultado.ErrorApi -> {
                    mensaje.value = when (res.codigo) {
                        409 -> getApplication<Application>().getString(R.string.cuenta_ya_revisada)
                        404 -> getApplication<Application>().getString(R.string.cuenta_no_disponible)
                        403 -> getApplication<Application>().getString(R.string.cuenta_sin_permiso)
                        else -> res.mensaje
                    }
                    if (res.codigo in listOf(409, 404)) cargar()
                }
                else -> mensaje.value = res.mensajeError()
            }
            procesando.value = false
        }
    }

    private fun publicar() {
        estado.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista.distinctBy { it.id })
    }
}

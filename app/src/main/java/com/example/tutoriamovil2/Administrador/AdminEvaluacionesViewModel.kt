package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.base.FiltroListado
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.EvaluacionAdminDto
import com.example.tutoriamovil2.red.dto.ResumenTutorDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Contenido de la pantalla: resumen por tutor arriba y evaluaciones debajo. */
data class EvaluacionesContenido(val resumen: List<ResumenTutorDto>, val evaluaciones: List<EvaluacionAdminDto>)

/** Evaluaciones de tutorías (solo lectura). */
class AdminEvaluacionesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _estado = MutableLiveData<EstadoLista<EvaluacionesContenido>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<EvaluacionesContenido>> = _estado

    val hayMas = MutableLiveData(false)
    val cargando = MutableLiveData(false)

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val lista = mutableListOf<EvaluacionAdminDto>()
    private var resumen: List<ResumenTutorDto> = emptyList()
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
            when (val res = repo.evaluaciones(siguiente, filtro)) {
                is Resultado.Exito -> {
                    val (datos, resumenTutores) = res.dato
                    if (!mas) lista.clear()
                    lista.addAll(datos.items.filter { nueva -> lista.none { it.id == nueva.id } })
                    resumen = resumenTutores
                    pagina = datos.meta?.paginaActual ?: siguiente
                    hayMas.value = datos.hayMas
                    _estado.value =
                        if (lista.isEmpty()) EstadoLista.Vacio
                        else EstadoLista.Exito(listOf(EvaluacionesContenido(resumen, lista.toList())))
                }
                else -> if (mas) {
                    errorMas = true
                    _mensaje.value = res.mensajeError()
                } else _estado.value = EstadoLista.Error(res.mensajeError())
            }
            cargando.value = false
        }
    }

    fun consumirMensaje() {
        _mensaje.value = null
    }
}

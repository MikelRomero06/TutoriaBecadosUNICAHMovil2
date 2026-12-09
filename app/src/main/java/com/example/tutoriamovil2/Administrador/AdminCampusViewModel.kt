package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.CampusRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.data.peticion
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CampusAdminDto
import com.example.tutoriamovil2.red.dto.CampusPeticion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Lista de campus con búsqueda, alta, edición y activar o desactivar. */
class AdminCampusViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = CampusRepositorio(ApiCliente.admin(app))

    private val _estado = MutableLiveData<EstadoLista<CampusAdminDto>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<CampusAdminDto>> = _estado

    private val _guardando = MutableLiveData(false)
    val guardando: LiveData<Boolean> = _guardando

    /** Aviso de un solo uso (éxito o error al cambiar el estado). */
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    /** Resultado del último guardado; el diálogo lo consume (errores 422 en los campos). */
    val resultadoGuardado = MutableLiveData<Resultado<CampusAdminDto>?>(null)

    private var buscar: String? = null
    private var trabajo: Job? = null

    init {
        cargar()
    }

    fun buscar(texto: String) {
        val limpio = texto.trim().takeIf { it.isNotEmpty() }
        if (limpio == buscar) return
        buscar = limpio
        cargar()
    }

    fun cargar() {
        trabajo?.cancel()
        _estado.value = EstadoLista.Cargando
        trabajo = viewModelScope.launch {
            _estado.value = when (val res = repo.listar(buscar)) {
                is Resultado.Exito -> if (res.dato.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(res.dato)
                else -> EstadoLista.Error(res.mensajeError())
            }
        }
    }

    fun guardar(id: Long?, datos: CampusPeticion) {
        if (_guardando.value == true) return
        _guardando.value = true
        viewModelScope.launch {
            val res = if (id == null) repo.crear(datos) else repo.actualizar(id, datos)
            _guardando.value = false
            resultadoGuardado.value = res
            if (res is Resultado.Exito) {
                _mensaje.value = texto(if (id == null) R.string.campus_creado else R.string.campus_actualizado)
                cargar()
            }
        }
    }

    fun cambiarActivo(campus: CampusAdminDto) {
        if (_guardando.value == true) return
        _guardando.value = true
        viewModelScope.launch {
            val nuevoActivo = !campus.activo
            when (val res = repo.actualizar(campus.id, campus.peticion(activo = nuevoActivo))) {
                is Resultado.Exito -> {
                    _mensaje.value = texto(if (nuevoActivo) R.string.campus_activado else R.string.campus_desactivado)
                    cargar()
                }
                // 422: por ejemplo, todavía tiene usuarios activos; el mensaje viene del servidor.
                else -> _mensaje.value = res.mensajeError()
            }
            _guardando.value = false
        }
    }

    fun consumirMensaje() {
        _mensaje.value = null
    }

    private fun texto(id: Int) = getApplication<Application>().getString(id)
}

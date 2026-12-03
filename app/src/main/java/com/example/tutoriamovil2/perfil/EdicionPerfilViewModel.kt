package com.example.tutoriamovil2.perfil

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.llamarApi
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*
import kotlinx.coroutines.launch

data class DatosEdicion(val usuario: UsuarioDto, val carreras: List<CarreraDto>, val campus: List<CampusDto>)

class EdicionPerfilViewModel(app: Application) : AndroidViewModel(app) {
    private val api = ApiCliente.perfil(app)
    private val auth = ApiCliente.auth(app)
    private val catalogo = ApiCliente.registro(app)
    val datos = MutableLiveData<DatosEdicion?>()
    val solicitudes = MutableLiveData<List<EdicionPerfilDto>>(emptyList())
    val cargando = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val resultado = MutableLiveData<Resultado<EdicionPerfilRespuesta>?>(null)
    val pendiente = MutableLiveData(false)
    private var iniciado = false

    fun cargar() {
        if (cargando.value == true) return
        cargando.value = true
        error.value = null
        viewModelScope.launch {
            val historial = llamarApi({ api.ediciones() }) { it.solicitudes }
            val usuario = llamarApi({ auth.yo() }) { it.usuario }
            val carreras = llamarApi({ catalogo.carreras() }) { it.data }
            val campus = llamarApi({ catalogo.campus() }) { it.data }
            if (historial is Resultado.Exito && usuario is Resultado.Exito && carreras is Resultado.Exito && campus is Resultado.Exito) {
                solicitudes.value = historial.dato
                pendiente.value = historial.dato.any { it.estado == "PENDIENTE" }
                datos.value = DatosEdicion(usuario.dato, carreras.dato, campus.dato)
                iniciado = true
            } else {
                error.value = listOf(historial, usuario, carreras, campus).first { it !is Resultado.Exito }.mensajeError()
            }
            cargando.value = false
        }
    }

    fun iniciar() { if (!iniciado) cargar() }

    fun enviar(datos: EdicionPerfilPeticion) {
        if (cargando.value == true || pendiente.value == true || this.datos.value == null) return
        cargando.value = true
        viewModelScope.launch {
            val res = llamarApi({ api.solicitarEdicion(datos) }) { it }
            if (res is Resultado.Exito) {
                solicitudes.value = listOf(res.dato.solicitud) + solicitudes.value.orEmpty()
                pendiente.value = true
            }
            if (res is Resultado.ErrorApi && res.esConflicto) pendiente.value = true
            resultado.value = res
            cargando.value = false
            if (res is Resultado.ErrorApi && res.esConflicto) cargar()
        }
    }
}

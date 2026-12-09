package com.example.tutoriamovil2.perfil

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.PerfilRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.UsuarioDto
import kotlinx.coroutines.launch

sealed class EstadoFoto {
    data object Inactivo : EstadoFoto()
    data object Subiendo : EstadoFoto()

    /** La foto se aplicó de una vez (primera foto o admin). */
    data class Aplicada(val url: String) : EstadoFoto()

    // recienEnviada = true solo justo después de subirla, para mostrar el aviso una vez.
    data class Pendiente(val recienEnviada: Boolean) : EstadoFoto()
    data class Error(val mensaje: String) : EstadoFoto()
}

sealed class EstadoDatos {
    data object Inactivo : EstadoDatos()
    data object Guardando : EstadoDatos()
    data class Guardado(val usuario: UsuarioDto) : EstadoDatos()
    data class Error(val mensaje: String, val errores: Map<String, List<String>> = emptyMap()) : EstadoDatos()
}

/** Cambios directos del perfil propio: foto y teléfono (el admin también cambia el nombre). */
class EditarPerfilViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PerfilRepositorio(ApiCliente.perfil(app), app)

    private val _estadoFoto = MutableLiveData<EstadoFoto>(EstadoFoto.Inactivo)
    val estadoFoto: LiveData<EstadoFoto> = _estadoFoto

    private val _estadoDatos = MutableLiveData<EstadoDatos>(EstadoDatos.Inactivo)
    val estadoDatos: LiveData<EstadoDatos> = _estadoDatos

    fun cargarSolicitudFoto() {
        viewModelScope.launch {
            val res = repo.solicitudPendiente()
            if (res is Resultado.Exito && _estadoFoto.value !is EstadoFoto.Subiendo) {
                _estadoFoto.value = if (res.dato?.estado == "PENDIENTE") EstadoFoto.Pendiente(false) else EstadoFoto.Inactivo
            }
        }
    }

    fun subirFoto(uri: Uri) {
        if (_estadoFoto.value is EstadoFoto.Subiendo) return
        _estadoFoto.value = EstadoFoto.Subiendo
        viewModelScope.launch {
            _estadoFoto.value = when (val res = repo.subirFoto(uri)) {
                is Resultado.Exito -> res.dato.fotoUrl?.let { EstadoFoto.Aplicada(it) } ?: EstadoFoto.Pendiente(true)
                is Resultado.ErrorValidacion -> EstadoFoto.Error(res.errores["foto"]?.firstOrNull() ?: res.mensaje)
                // El 401 ya lo atiende SesionExpiradaInterceptor (vuelve al login).
                Resultado.NoAutorizado -> EstadoFoto.Inactivo
                else -> EstadoFoto.Error(res.mensajeError())
            }
        }
    }

    // El aviso ya se mostró: no repetirlo al girar la pantalla.
    fun fotoAvisada() {
        _estadoFoto.value = when (_estadoFoto.value) {
            is EstadoFoto.Pendiente -> EstadoFoto.Pendiente(false)
            else -> EstadoFoto.Inactivo
        }
    }

    /** Estudiante y tutor mandan su nombre y carrera actuales (el API exige que no cambien). */
    fun guardarDatos(nombre: String, telefono: String, carreraId: Long?, campusId: Long? = null) {
        if (_estadoDatos.value is EstadoDatos.Guardando) return
        _estadoDatos.value = EstadoDatos.Guardando
        viewModelScope.launch {
            _estadoDatos.value = when (val res = repo.actualizar(nombre.trim(), telefono, carreraId, campusId)) {
                is Resultado.Exito -> EstadoDatos.Guardado(res.dato)
                is Resultado.ErrorValidacion -> EstadoDatos.Error(res.mensaje, res.errores)
                Resultado.NoAutorizado -> EstadoDatos.Inactivo
                else -> EstadoDatos.Error(res.mensajeError())
            }
        }
    }

    fun datosVistos() {
        _estadoDatos.value = EstadoDatos.Inactivo
    }
}

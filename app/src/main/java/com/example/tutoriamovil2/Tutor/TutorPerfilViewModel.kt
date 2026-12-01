package com.example.tutoriamovil2.Tutor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.Estudiante.EstadoPerfil
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.TutoriasRepositorio
import com.example.tutoriamovil2.push.PushRegistro
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.red.dto.TutorDto
import kotlinx.coroutines.launch

class TutorPerfilViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AuthRepositorio(ApiCliente.auth(app))
    private val tutorias = TutoriasRepositorio(ApiCliente.tutorias(app))

    private val _estadoPerfil = MutableLiveData<EstadoPerfil>(EstadoPerfil.Cargando)
    val estadoPerfil: LiveData<EstadoPerfil> = _estadoPerfil

    /** Ficha pública del tutor (`GET tutores/{id}`): materias, promedio y tutorías cumplidas. */
    private val _datosTutor = MutableLiveData<TutorDto?>()
    val datosTutor: LiveData<TutorDto?> = _datosTutor

    private val _sesionCerrada = MutableLiveData(false)
    val sesionCerrada: LiveData<Boolean> = _sesionCerrada

    fun cargarPerfil() {
        _estadoPerfil.value = EstadoPerfil.Cargando
        viewModelScope.launch {
            when (val res = repo.yo()) {
                is Resultado.Exito -> {
                    _estadoPerfil.value = EstadoPerfil.Exito(res.dato.usuario)
                    _datosTutor.value = (tutorias.obtenerTutor(res.dato.usuario.id) as? Resultado.Exito)?.dato
                }
                is Resultado.NoAutorizado -> {
                    SesionStore.borrar()
                    _sesionCerrada.value = true
                }
                is Resultado.ErrorApi -> _estadoPerfil.value = EstadoPerfil.Error(res.mensaje)
                is Resultado.ErrorRed -> _estadoPerfil.value = EstadoPerfil.Error(res.mensaje)
                is Resultado.ErrorValidacion -> _estadoPerfil.value = EstadoPerfil.Error(res.mensaje)
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            // Primero se da de baja el dispositivo (después del logout el token ya no sirve).
            PushRegistro.desregistrar(getApplication<Application>())
            // Avisa al servidor; pase lo que pase, se borra el token local y se sale.
            repo.logout()
            SesionStore.borrar()
            _sesionCerrada.value = true
        }
    }
}

package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.red.dto.UsuarioDto
import kotlinx.coroutines.launch

class GestionPerfilViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AuthRepositorio(ApiCliente.auth(app))
    val usuario = MutableLiveData<UsuarioDto?>()
    val error = MutableLiveData<String?>()
    val cargando = MutableLiveData(false)
    val saliendo = MutableLiveData(false)
    val cerrada = MutableLiveData(false)
    fun cargar() {
        cargando.value = true
        error.value = null
        viewModelScope.launch {
            when (val res = repo.yo()) {
                is Resultado.Exito -> usuario.value = res.dato.usuario
                else -> error.value = res.mensajeError()
            }
            cargando.value = false
        }
    }
    fun cerrar() {
        if (saliendo.value == true) return
        saliendo.value = true
        viewModelScope.launch {
            repo.logout()
            SesionStore.borrar()
            cerrada.value = true
        }
    }
}

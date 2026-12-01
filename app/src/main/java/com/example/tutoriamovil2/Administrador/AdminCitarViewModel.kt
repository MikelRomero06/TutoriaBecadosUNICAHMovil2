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
import com.example.tutoriamovil2.red.dto.CitacionPeticion
import kotlinx.coroutines.launch

sealed class EstadoCitar {
    data object Libre : EstadoCitar()
    data object Enviando : EstadoCitar()
    data object Creada : EstadoCitar()

    /** `errores` trae los mensajes del 422 por campo. */
    data class Error(val mensaje: String, val errores: Map<String, List<String>> = emptyMap()) : EstadoCitar()
}

/** Envía la citación a la API. */
class AdminCitarViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))

    private val _estado = MutableLiveData<EstadoCitar>(EstadoCitar.Libre)
    val estado: LiveData<EstadoCitar> = _estado

    fun enviar(peticion: CitacionPeticion) {
        if (_estado.value == EstadoCitar.Enviando) return
        _estado.value = EstadoCitar.Enviando
        viewModelScope.launch {
            _estado.value = when (val res = repo.citar(peticion)) {
                is Resultado.Exito -> EstadoCitar.Creada
                is Resultado.ErrorValidacion -> EstadoCitar.Error(res.mensaje, res.errores)
                else -> EstadoCitar.Error(res.mensajeError())
            }
        }
    }

    /** Se llama al terminar de mostrar un error, para no repetirlo al girar la pantalla. */
    fun consumir() {
        _estado.value = EstadoCitar.Libre
    }
}

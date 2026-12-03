package com.example.tutoriamovil2.perfil

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.llamarApi
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*
import kotlinx.coroutines.launch

class PasswordViewModel(app: Application) : AndroidViewModel(app) {
    val cargando = MutableLiveData(false)
    val resultado = MutableLiveData<Resultado<MensajeRespuesta>?>(null)
    private val api = ApiCliente.perfil(app)

    fun guardar(actual: String, password: String, confirmacion: String) {
        if (cargando.value == true) return
        cargando.value = true
        viewModelScope.launch {
            resultado.value = llamarApi({ api.password(PasswordPeticion(actual, password, confirmacion)) }) { it }
            cargando.value = false
        }
    }
}

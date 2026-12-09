package com.example.tutoriamovil2.Login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.llamarApi
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*
import kotlinx.coroutines.launch

class RecuperacionViewModel(app: Application, private val guardado: SavedStateHandle) : AndroidViewModel(app) {
    var correo: String
        get() = guardado["correo"] ?: ""
        private set(valor) { guardado["correo"] = valor }
    val cargando = MutableLiveData(false)
    val resultado = MutableLiveData<Resultado<MensajeRespuesta>?>(null)

    /** Resultado del último reenvío del código; la pantalla lo consume. */
    val reenvio = MutableLiveData<Resultado<MensajeRespuesta>?>(null)

    /** Momento (ms) del último código enviado con éxito, para la espera de 60 segundos. */
    var ultimoEnvioMs: Long
        get() = guardado["ultimo_envio"] ?: 0L
        private set(valor) { guardado["ultimo_envio"] = valor }
    private val api = ApiCliente.auth(app)

    fun enviar(texto: String) {
        if (cargando.value == true) return
        val valor = texto.trim().lowercase()
        correo = if ('@' in valor) valor else "$valor@unicah.edu"
        cargando.value = true
        viewModelScope.launch {
            val res = llamarApi({ api.enviarRecuperacion(EnviarCodigoPeticion(correo)) }) { it }
            if (res is Resultado.Exito) ultimoEnvioMs = System.currentTimeMillis()
            resultado.value = res
            cargando.value = false
        }
    }

    /** Pide otro código al mismo correo. */
    fun reenviar() {
        if (cargando.value == true) return
        cargando.value = true
        viewModelScope.launch {
            val res = llamarApi({ api.enviarRecuperacion(EnviarCodigoPeticion(correo)) }) { it }
            if (res is Resultado.Exito) ultimoEnvioMs = System.currentTimeMillis()
            reenvio.value = res
            cargando.value = false
        }
    }

    fun restablecer(codigo: String, password: String, confirmacion: String) {
        if (cargando.value == true) return
        cargando.value = true
        viewModelScope.launch {
            resultado.value = llamarApi({ api.restablecer(RestablecerPasswordPeticion(correo, codigo, password, confirmacion)) }) { it }
            cargando.value = false
        }
    }
}

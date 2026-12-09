package com.example.tutoriamovil2.Login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.CuentaRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.UsuarioDto
import kotlinx.coroutines.launch

/** "Confirme su correo": pide el código y lo verifica; al terminar entrega el usuario para ir a su inicio. */
class CorreoVencidoViewModel(app: Application) : AndroidViewModel(app) {
    private val cuenta = CuentaRepositorio(ApiCliente.cuenta(app))
    private val auth = AuthRepositorio(ApiCliente.auth(app))

    val cargando = MutableLiveData(false)
    val envio = MutableLiveData<Resultado<MensajeRespuesta>?>(null)
    val verificacion = MutableLiveData<Resultado<UsuarioDto>?>(null)
    val salio = MutableLiveData(false)

    /** Último envío exitoso (ms), para la espera de 60 segundos. */
    var correo: String? = null
        private set

    var ultimoEnvioMs = 0L
        private set

    fun enviarCodigo() {
        if (cargando.value == true) return
        cargando.value = true
        viewModelScope.launch {
            val res = cuenta.enviarCodigoCorreo()
            if (res is Resultado.Exito) { ultimoEnvioMs = System.currentTimeMillis(); correo = res.dato.correo }
            envio.value = res
            cargando.value = false
        }
    }

    fun verificar(codigo: String) {
        if (cargando.value == true) return
        cargando.value = true
        viewModelScope.launch {
            verificacion.value = when (val res = cuenta.verificarCorreo(codigo)) {
                is Resultado.Exito -> {
                    // Si la respuesta no trae el usuario, se pide a `auth/yo`.
                    res.dato.usuario?.let { Resultado.Exito(it) }
                        ?: when (val yo = auth.yo()) {
                            is Resultado.Exito -> Resultado.Exito(yo.dato.usuario)
                            else -> yo as Resultado<UsuarioDto>
                        }
                }
                else -> res as Resultado<UsuarioDto>
            }
            cargando.value = false
        }
    }

    /** Cierra la sesión (si el servidor no responde igual se borra el token local). */
    fun salir() {
        if (cargando.value == true) return
        cargando.value = true
        viewModelScope.launch {
            auth.logout()
            SesionStore.borrar()
            cargando.value = false
            salio.value = true
        }
    }
}

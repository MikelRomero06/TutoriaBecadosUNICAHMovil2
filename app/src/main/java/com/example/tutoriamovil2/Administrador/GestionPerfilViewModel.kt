package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.RegistroRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.red.dto.CampusDto
import com.example.tutoriamovil2.red.dto.UsuarioDto
import kotlinx.coroutines.launch

class GestionPerfilViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AuthRepositorio(ApiCliente.auth(app))
    val usuario = MutableLiveData<UsuarioDto?>()
    // Campus activos para el selector del perfil del admin (null mientras no cargan).
    val campus = MutableLiveData<List<CampusDto>?>()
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
    fun cargarCampus() {
        viewModelScope.launch {
            val res = RegistroRepositorio(ApiCliente.registro(getApplication())).campus()
            if (res is Resultado.Exito) campus.value = res.dato.data.filter { it.activo != false }
        }
    }

    // Errores de la clave al desactivar; se muestran en el diálogo, no en el panel de carga.
    val errorDesactivar = MutableLiveData<String?>()

    fun desactivar(clave: String) {
        if (saliendo.value == true) return
        saliendo.value = true
        errorDesactivar.value = null
        viewModelScope.launch {
            try {
                val resultado = com.example.tutoriamovil2.data.llamarApi({
                    ApiCliente.perfil(getApplication()).desactivar(com.example.tutoriamovil2.red.DesactivarCuentaPeticion(clave))
                }) { it }
                when (resultado) {
                    is Resultado.Exito -> { SesionStore.borrar(); cerrada.value = true }
                    is Resultado.ErrorValidacion -> errorDesactivar.value = resultado.errores.values.flatten().joinToString("\n").ifBlank { resultado.mensaje }
                    else -> errorDesactivar.value = resultado.mensajeError()
                }
            } finally { saliendo.value = false }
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

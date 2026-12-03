package com.example.tutoriamovil2.Login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.CuentaRepositorio
import com.example.tutoriamovil2.data.FotoElegida
import com.example.tutoriamovil2.data.RegistroRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.red.dto.CampusDto
import com.example.tutoriamovil2.red.dto.EstadoCuenta
import com.example.tutoriamovil2.red.dto.UsuarioDto
import com.example.tutoriamovil2.red.dto.cuentaEnRevision
import kotlinx.coroutines.launch

/** Pantalla de estado de la cuenta: lee `auth/yo`, muestra pendiente/rechazada y reenvía la corrección. */
class CuentaRevisionViewModel(app: Application) : AndroidViewModel(app) {

    private val auth = AuthRepositorio(ApiCliente.auth(app))
    private val cuenta = CuentaRepositorio(ApiCliente.cuenta(app))
    private val registro = RegistroRepositorio(ApiCliente.registro(app))

    private val _estado = MutableLiveData<EstadoRevision>(EstadoRevision.Cargando)
    val estado: LiveData<EstadoRevision> = _estado

    private val _campus = MutableLiveData<List<CampusDto>>(emptyList())
    val campus: LiveData<List<CampusDto>> = _campus

    /** Mensaje de un solo uso (reenvío correcto, error al reenviar). */
    private val _aviso = MutableLiveData<String?>()
    val aviso: LiveData<String?> = _aviso

    private val _enviando = MutableLiveData(false)
    val enviando: LiveData<Boolean> = _enviando

    private val _erroresCampos = MutableLiveData<Map<String, List<String>>>(emptyMap())
    val erroresCampos: LiveData<Map<String, List<String>>> = _erroresCampos

    private val _sesionCerrada = MutableLiveData(false)
    val sesionCerrada: LiveData<Boolean> = _sesionCerrada

    val usuario = MutableLiveData<UsuarioDto>()

    private fun publicar(datos: UsuarioDto) {
        usuario.value = datos
        _estado.value = when {
            !datos.cuentaEnRevision -> EstadoRevision.Aprobada(datos)
            datos.estadoCuenta == EstadoCuenta.RECHAZADA -> EstadoRevision.Rechazada(datos.motivoRechazo)
            else -> EstadoRevision.Pendiente
        }
    }

    fun cargar() {
        _estado.value = EstadoRevision.Cargando
        viewModelScope.launch {
            when (val yo = auth.yo()) {
                is Resultado.Exito -> {
                    publicar(yo.dato.usuario)
                }
                is Resultado.NoAutorizado -> {
                    SesionStore.borrar()
                    _sesionCerrada.value = true
                }
                else -> _estado.value = EstadoRevision.Error(yo.mensajeError())
            }
        }
    }

    fun cargarCampus() {
        if (!_campus.value.isNullOrEmpty()) return
        viewModelScope.launch {
            when (val r = registro.campus()) {
                is Resultado.Exito -> _campus.value = r.dato.data
                else -> _aviso.value = r.mensajeError()
            }
        }
    }

    fun reenviar(campusId: Long, numeroCuenta: String, foto: FotoElegida?) {
        if (_enviando.value == true) return
        _erroresCampos.value = emptyMap()
        val digitos = ReglasCuenta.soloDigitos(numeroCuenta)
        when {
            campusId <= 0L -> {
                _erroresCampos.value = mapOf("campus_id" to listOf(getApplication<Application>().getString(com.example.tutoriamovil2.R.string.cuenta_elegi_campus)))
                return
            }
            !ReglasCuenta.numeroCuentaValido(digitos) -> {
                _erroresCampos.value = mapOf("numero_cuenta" to listOf(getApplication<Application>().getString(com.example.tutoriamovil2.R.string.cuenta_numero_digitos, ReglasCuenta.DIGITOS_NUMERO_CUENTA)))
                return
            }
        }
        _enviando.value = true
        viewModelScope.launch {
            when (val r = cuenta.reenviarRevision(campusId, digitos, foto)) {
                is Resultado.Exito -> {
                    _enviando.value = false
                    publicar(r.dato.usuario)
                    _aviso.value = getApplication<Application>().getString(com.example.tutoriamovil2.R.string.cuenta_reenviada)
                }
                is Resultado.ErrorValidacion -> {
                    _enviando.value = false
                    _erroresCampos.value = r.errores
                    val restantes = r.errores.filterKeys { it != "campus_id" && it != "numero_cuenta" }
                    if (restantes.isNotEmpty() || r.errores.isEmpty()) _aviso.value = restantes.values.firstOrNull()?.firstOrNull() ?: r.mensaje
                }
                else -> {
                    _enviando.value = false
                    _aviso.value = r.mensajeError()
                }
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            auth.logout()
            SesionStore.borrar()
            _sesionCerrada.value = true
        }
    }

    fun avisoMostrado() {
        _aviso.value = null
    }

}

sealed class EstadoRevision {
    data object Cargando : EstadoRevision()
    data object Pendiente : EstadoRevision()
    data class Rechazada(val motivo: String?) : EstadoRevision()
    data class Aprobada(val usuario: UsuarioDto) : EstadoRevision()
    data class Error(val mensaje: String) : EstadoRevision()
}

package com.example.tutoriamovil2.Login

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.RegistroRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.data.FotoElegida
import com.example.tutoriamovil2.red.dto.CampusDto
import com.example.tutoriamovil2.red.dto.CarreraDto
import com.example.tutoriamovil2.red.dto.CompletarRegistroPeticion
import com.example.tutoriamovil2.red.dto.UsuarioDto
import kotlinx.coroutines.launch

/**
 * ViewModel compartido por el grafo de login: lleva el correo y el token de registro
 * entre las tres pantallas (correo → código → completar perfil).
 */
class RegistroViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = RegistroRepositorio(ApiCliente.registro(app))
    private val dispositivo = Build.MODEL ?: "Android"

    /** Correo completo (`usuario@unicah.edu`) que se está registrando. */
    var correo: String = ""
        private set

    private var registroToken: String = ""

    var carreras: List<CarreraDto> = emptyList()
        private set

    var campus: List<CampusDto> = emptyList()
        private set

    /** Usuario que devolvió el servidor al crear la cuenta (queda en revisión). */
    var usuarioCreado: UsuarioDto? = null
        private set

    /** Segundos a esperar antes de poder reenviar el código (lo informa el servidor). */
    var reenviarEnSegundos: Int = 0
        private set

    private val _correoEstado = MutableLiveData<PasoRegistro>(PasoRegistro.Inicial)
    val correoEstado: LiveData<PasoRegistro> = _correoEstado

    private val _codigoEstado = MutableLiveData<PasoRegistro>(PasoRegistro.Inicial)
    val codigoEstado: LiveData<PasoRegistro> = _codigoEstado

    private val _carrerasEstado = MutableLiveData<PasoRegistro>(PasoRegistro.Inicial)
    val carrerasEstado: LiveData<PasoRegistro> = _carrerasEstado

    private val _campusEstado = MutableLiveData<PasoRegistro>(PasoRegistro.Inicial)
    val campusEstado: LiveData<PasoRegistro> = _campusEstado

    private val _completarEstado = MutableLiveData<PasoRegistro>(PasoRegistro.Inicial)
    val completarEstado: LiveData<PasoRegistro> = _completarEstado

    // ---------- Paso 1: enviar código ----------

    fun enviarCodigo(usuario: String) {
        val limpio = usuario.trim().lowercase()
        if (limpio.isEmpty()) {
            _correoEstado.value = PasoRegistro.Error("Escriba su usuario de correo.")
            return
        }
        correo = "$limpio@unicah.edu"
        _correoEstado.value = PasoRegistro.Cargando
        viewModelScope.launch {
            when (val r = repo.enviarCodigo(correo)) {
                is Resultado.Exito -> {
                    correo = r.dato.correo ?: correo
                    reenviarEnSegundos = r.dato.reenviarEnSegundos ?: 60
                    _correoEstado.value = PasoRegistro.Ok
                }
                else -> _correoEstado.value = errorEnvio(r)
            }
        }
    }

    fun limpiarCorreo() {
        _correoEstado.value = PasoRegistro.Inicial
    }

    // ---------- Paso 2: verificar / reenviar código ----------

    fun verificarCodigo(codigo: String) {
        if (codigo.length != 6) {
            _codigoEstado.value = PasoRegistro.Error("Escriba los 6 dígitos del código.")
            return
        }
        _codigoEstado.value = PasoRegistro.Cargando
        viewModelScope.launch {
            when (val r = repo.verificarCodigo(correo, codigo)) {
                is Resultado.Exito -> {
                    registroToken = r.dato.registroToken
                    _codigoEstado.value = PasoRegistro.Ok
                }
                else -> _codigoEstado.value = PasoRegistro.Error(mensajeDe(r), (r as? Resultado.ErrorValidacion)?.errores.orEmpty())
            }
        }
    }

    fun reenviarCodigo() {
        _codigoEstado.value = PasoRegistro.Cargando
        viewModelScope.launch {
            when (val r = repo.enviarCodigo(correo)) {
                is Resultado.Exito -> {
                    correo = r.dato.correo ?: correo
                    reenviarEnSegundos = r.dato.reenviarEnSegundos ?: 60
                    _codigoEstado.value = PasoRegistro.Reenviado
                }
                else -> _codigoEstado.value = errorEnvio(r)
            }
        }
    }

    fun limpiarCodigo() {
        _codigoEstado.value = PasoRegistro.Inicial
    }

    // ---------- Paso 3: carreras + campus + completar (con foto) ----------

    fun cargarCarreras() {
        if (carreras.isNotEmpty()) {
            _carrerasEstado.value = PasoRegistro.Ok
            return
        }
        _carrerasEstado.value = PasoRegistro.Cargando
        viewModelScope.launch {
            when (val r = repo.carreras()) {
                is Resultado.Exito -> {
                    carreras = r.dato.data
                    _carrerasEstado.value = PasoRegistro.Ok
                }
                else -> _carrerasEstado.value = PasoRegistro.Error(mensajeDe(r), (r as? Resultado.ErrorValidacion)?.errores.orEmpty())
            }
        }
    }

    fun cargarCampus() {
        if (campus.isNotEmpty()) {
            _campusEstado.value = PasoRegistro.Ok
            return
        }
        _campusEstado.value = PasoRegistro.Cargando
        viewModelScope.launch {
            when (val r = repo.campus()) {
                is Resultado.Exito -> {
                    campus = r.dato.data
                    _campusEstado.value = PasoRegistro.Ok
                }
                else -> _campusEstado.value = PasoRegistro.Error(mensajeDe(r), (r as? Resultado.ErrorValidacion)?.errores.orEmpty())
            }
        }
    }

    fun crearCuenta(
        nombre: String,
        carreraId: Long,
        campusId: Long,
        numeroCuenta: String,
        telefono: String,
        password: String,
        confirmar: String,
        foto: FotoElegida?,
    ) {
        val nombreLimpio = nombre.trim()
        val telefonoDigitos = telefono.filter { it.isDigit() }
        val cuentaDigitos = ReglasCuenta.soloDigitos(numeroCuenta)
        when {
            nombreLimpio.isEmpty() -> return error("El nombre es obligatorio.")
            carreraId <= 0L -> return error("Elija su carrera.")
            campusId <= 0L -> return error("Elija su campus.")
            !ReglasCuenta.numeroCuentaValido(cuentaDigitos) ->
                return error("El número de cuenta debe tener ${ReglasCuenta.DIGITOS_NUMERO_CUENTA} dígitos.")
            telefonoDigitos.length != 8 -> return error("El teléfono debe tener 8 dígitos.")
            password.isEmpty() -> return error("La contraseña es obligatoria.")
            password != confirmar -> return error("Las contraseñas no coinciden.")
            foto == null -> return error("La foto es obligatoria.")
        }

        _completarEstado.value = PasoRegistro.Cargando
        viewModelScope.launch {
            val r = repo.completar(
                CompletarRegistroPeticion(
                    registroToken = registroToken,
                    name = nombreLimpio,
                    carreraId = carreraId,
                    campusId = campusId,
                    numeroCuenta = cuentaDigitos,
                    telefono = telefonoDigitos,
                    password = password,
                    passwordConfirmation = confirmar,
                    deviceName = dispositivo,
                ),
                foto!!,
            )
            if (r is Resultado.Exito) {
                SesionStore.guardarToken(r.dato.token)
                usuarioCreado = r.dato.usuario
                _completarEstado.value = PasoRegistro.Ok
            } else {
                _completarEstado.value = PasoRegistro.Error(mensajeDe(r), (r as? Resultado.ErrorValidacion)?.errores.orEmpty())
            }
        }
    }

    fun limpiarCompletar() {
        _completarEstado.value = PasoRegistro.Inicial
    }

    /**
     * Reinicia el estado del registro. Como ahora el ViewModel vive mientras viva la
     * Activity de login (activityViewModels), hay que limpiarlo al terminar para que
     * un registro nuevo empiece desde cero.
     */
    fun reiniciar() {
        correo = ""
        registroToken = ""
        carreras = emptyList()
        campus = emptyList()
        usuarioCreado = null
        reenviarEnSegundos = 0
        _correoEstado.value = PasoRegistro.Inicial
        _codigoEstado.value = PasoRegistro.Inicial
        _carrerasEstado.value = PasoRegistro.Inicial
        _campusEstado.value = PasoRegistro.Inicial
        _completarEstado.value = PasoRegistro.Inicial
    }

    private fun error(mensaje: String) {
        _completarEstado.value = PasoRegistro.Error(mensaje)
    }

    /** Error al mandar el código; si el servidor no pudo enviar el correo (503) se ofrece reintentar. */
    private fun errorEnvio(r: Resultado<*>) = PasoRegistro.Error(
        mensajeDe(r),
        (r as? Resultado.ErrorValidacion)?.errores.orEmpty(),
        reintentable = (r as? Resultado.ErrorApi)?.correoNoEnviado == true,
    )

    private fun mensajeDe(resultado: Resultado<*>): String = when (resultado) {
        is Resultado.ErrorValidacion ->
            resultado.errores.values.firstOrNull()?.firstOrNull() ?: resultado.mensaje
        is Resultado.NoAutorizado -> "No autorizado. Pida un código nuevo."
        is Resultado.ErrorApi -> resultado.mensaje
        is Resultado.ErrorRed -> resultado.mensaje
        is Resultado.Exito -> ""
    }
}

sealed class PasoRegistro {
    data object Inicial : PasoRegistro()
    data object Cargando : PasoRegistro()
    data object Ok : PasoRegistro()
    data object Reenviado : PasoRegistro()
    data class Error(
        val mensaje: String,
        val campos: Map<String, List<String>> = emptyMap(),
        /** True cuando el servidor no pudo enviar el correo: la pantalla muestra "Reintentar". */
        val reintentable: Boolean = false,
    ) : PasoRegistro()
}

package com.example.tutoriamovil2.Administrador

import com.example.tutoriamovil2.base.FiltroListado

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.llamarApi
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PersonalViewModel(app: Application) : AndroidViewModel(app) {
    private val api = ApiCliente.admin(app)
    val estado = MutableLiveData<EstadoLista<UsuarioDto>>(EstadoLista.Cargando)
    val procesando = MutableLiveData(false)
    val cargando = MutableLiveData(false)
    val mensaje = MutableLiveData<String?>()
    val claveCambiada = MutableLiveData<String?>()
    val erroresClave = MutableLiveData<Map<String, List<String>>?>()
    val creado = MutableLiveData<Boolean?>()
    val erroresCrear = MutableLiveData<Map<String, List<String>>?>()
    val principal = MutableLiveData(false)
    val campus = MutableLiveData<List<CampusDto>>(emptyList())
    val hayMas = MutableLiveData(false)
    private var pagina = 0
    private val lista = mutableListOf<UsuarioDto>()
    private var trabajo: Job? = null
    var admins = false

    companion object {
        fun puedeVerAdministradores(rol: String?): Boolean = rol == "ADMIN"

        fun puedeCambiarEstadoPersonal(admins: Boolean, esAdminPrincipal: Boolean): Boolean =
            !admins || esAdminPrincipal
        /** La acción de principal solo se ofrece a un principal, sobre un administrador activo. */
        fun puedeCambiarPrincipal(admins: Boolean, soyPrincipal: Boolean, objetivo: UsuarioDto): Boolean =
            admins && soyPrincipal && objetivo.activo
    }

    fun iniciar(esAdmin: Boolean) {
        admins = esAdmin
        viewModelScope.launch {
            val yo = AuthRepositorio(ApiCliente.auth(getApplication())).yo()
            if (yo is Resultado.Exito) {
                principal.value = yo.dato.usuario.esAdminPrincipal
                if (principal.value == true) when (val res = llamarApi({ api.campus() }) { it.data }) {
                    // Un campus desactivado no admite personal nuevo.
                    is Resultado.Exito -> campus.value = res.dato.filter { it.activo != false }
                    else -> mensaje.value = res.mensajeError()
                }
                cargar()
            } else estado.value = EstadoLista.Error(yo.mensajeError())
        }
    }
    var filtro = FiltroListado()
        private set

    fun filtrar(nuevo: FiltroListado) {
        if (nuevo == filtro) return
        filtro = nuevo
        cargar()
    }

    fun cargar(reiniciar: Boolean = true) {
        if (reiniciar) trabajo?.cancel()
        else if (trabajo?.isActive == true || hayMas.value != true) return
        cargando.value = true
        if (reiniciar) estado.value = EstadoLista.Cargando
        trabajo = viewModelScope.launch {
            val siguiente = if (reiniciar) 1 else pagina + 1
            when (val res = llamarApi({ if (admins) api.administradores(siguiente, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) else api.validadores(siguiente, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) }) { it }) {
                is Resultado.Exito -> {
                    if (reiniciar) lista.clear()
                    lista.addAll(res.dato.data)
                    pagina = siguiente
                    hayMas.value = siguiente < (res.dato.meta?.ultimaPagina ?: siguiente)
                    estado.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista.distinctBy { it.id })
                }
                else -> if (reiniciar) estado.value = EstadoLista.Error(res.mensajeError()) else mensaje.value = res.mensajeError()
            }
            cargando.value = false
        }
    }
    fun crear(datos: CrearPersonalPeticion) = accion {
        when (val res = llamarApi({ if (admins) api.crearAdministrador(datos) else api.crearValidador(datos) }) { it }) {
            is Resultado.Exito -> { creado.value = true; cargar() }
            is Resultado.ErrorValidacion ->
                if (res.errores.isEmpty()) mensaje.value = res.mensajeError() else erroresCrear.value = res.errores
            else -> mensaje.value = res.mensajeError()
        }
    }
    fun cambiarActivo(u: UsuarioDto) = accion {
        if (!PersonalViewModel.puedeCambiarEstadoPersonal(admins, principal.value == true)) {
            mensaje.value = getApplication<Application>().getString(com.example.tutoriamovil2.R.string.cuenta_sin_permiso)
            return@accion
        }
        val res = llamarApi({
            when {
                admins && u.activo -> api.desactivarAdministrador(u.id)
                admins -> api.activarAdministrador(u.id)
                u.activo -> api.desactivarValidador(u.id)
                else -> api.activarValidador(u.id)
            }
        }) { it }
        if (res is Resultado.Exito) cargar() else mensaje.value = res.mensajeError()
    }
    fun cambiarPrincipal(u: UsuarioDto) = accion {
        if (!puedeCambiarPrincipal(admins, principal.value == true, u)) return@accion
        val nuevo = !u.esAdminPrincipal
        val app = getApplication<Application>()
        // El servidor responde 422 o 403 con su propio mensaje; se muestra tal cual.
        val res = llamarApi({ api.cambiarPrincipal(u.id, PrincipalPeticion(nuevo)) }) { it }
        if (res is Resultado.Exito) {
            mensaje.value = app.getString(if (nuevo) com.example.tutoriamovil2.R.string.personal_principal_hecho else com.example.tutoriamovil2.R.string.personal_principal_quitado)
            cargar()
        } else mensaje.value = res.mensajeError()
    }

    fun restablecer(id: Long, clave: String, confirmacion: String) = accion {
        when (val res = llamarApi({ api.restablecerClave(id, RestablecerClavePeticion(clave, confirmacion)) }) { it }) {
            is Resultado.Exito -> claveCambiada.value = res.dato.message ?: getApplication<Application>().getString(com.example.tutoriamovil2.R.string.gestion_clave_cambiada)
            is Resultado.ErrorValidacion ->
                if (res.errores.isEmpty()) mensaje.value = res.mensajeError() else erroresClave.value = res.errores
            else -> mensaje.value = res.mensajeError()
        }
    }
    private fun accion(bloque: suspend () -> Unit) {
        if (procesando.value == true) return
        procesando.value = true
        viewModelScope.launch {
            try { bloque() } finally { procesando.value = false }
        }
    }
}

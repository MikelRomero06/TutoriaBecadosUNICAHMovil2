package com.example.tutoriamovil2.Administrador

import android.app.Application
import com.example.tutoriamovil2.R
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.*
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class AdminCatalogoViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = CatalogoRepositorio(ApiCliente.catalogo(app), ApiCliente.registro(app))
    private var consulta: Job? = null
    private var ultimaConsultaClases = true
    private var ultimoTexto = ""
    private var ultimaPagina = 1
    var carreraFiltro: String? = null
    val autorizado = MutableLiveData<Boolean>()
    val mensaje = MutableLiveData<String?>()
    val errores = MutableLiveData<Map<String, List<String>>?>()
    val carrerasAdmin = MutableLiveData<List<CarreraDto>>(emptyList())
    val opcionesCarreras = MutableLiveData<List<CarreraDto>>(emptyList())
    val carreras = MutableLiveData<List<CarreraDto>>(emptyList())
    val clases = MutableLiveData<List<ClaseCatalogoDto>>(emptyList())
    val meta = MutableLiveData<MetaPaginacion?>()
    val trabajando = MutableLiveData(false)

    fun verificarAcceso() = viewModelScope.launch {
        val yo = AuthRepositorio(ApiCliente.auth(getApplication())).yo()
        autorizado.value = yo is Resultado.Exito && yo.dato.usuario.esAdminPrincipal
        if (autorizado.value == true) {
            when (val r = repo.carrerasAdmin(null, todas = true)) {
                is Resultado.Exito -> { opcionesCarreras.value = r.dato.data; carreras.value = r.dato.data }
                else -> mensaje.value = r.mensajeError()
            }
        }
    }

    fun buscarClases(texto: String, pagina: Int) = buscar(true, texto, pagina)
    fun buscarCarreras(texto: String, pagina: Int) = buscar(false, texto, pagina)

    private fun buscar(sonClases: Boolean, texto: String, pagina: Int) {
        consulta?.cancel()
        ultimaConsultaClases = sonClases
        ultimoTexto = texto
        ultimaPagina = pagina
        consulta = viewModelScope.launch {
            trabajando.value = true
            try {
                if (sonClases) when (val r = repo.clases(texto, carreraId = carreraFiltro, pagina = pagina)) {
                    is Resultado.Exito -> { clases.value = r.dato.data; meta.value = r.dato.meta }
                    else -> mensaje.value = r.mensajeError()
                } else when (val r = repo.carrerasAdmin(texto, pagina)) {
                    is Resultado.Exito -> { carrerasAdmin.value = r.dato.data; meta.value = r.dato.meta }
                    else -> mensaje.value = r.mensajeError()
                }
            } finally {
                trabajando.value = false
            }
        }
    }

    fun crearCarrera(codigo: String, nombre: String, facultad: String? = null) = ejecutar { guardar(repo.crearCarrera(codigo, nombre, facultad), R.string.catalogo_carrera_creada) }
    fun editarCarrera(id: Long, codigo: String, nombre: String, facultad: String? = null) = ejecutar { guardar(repo.editarCarrera(id, codigo, nombre, facultad), R.string.catalogo_carrera_guardada) }
    fun eliminarCarrera(id: Long) = ejecutar { guardar(repo.eliminarCarrera(id), R.string.catalogo_carrera_eliminada) }
    fun crearClase(codigo: String, nombre: String, carrera: Long?) = ejecutar { guardar(repo.crearClase(codigo, nombre, carrera), R.string.catalogo_clase_creada) }
    fun editarClase(id: Long, codigo: String, nombre: String, carrera: Long?) = ejecutar { guardar(repo.editarClase(id, codigo, nombre, carrera), R.string.catalogo_clase_guardada) }
    fun eliminarClase(id: Long) = ejecutar { guardar(repo.eliminarClase(id), R.string.catalogo_clase_eliminada) }

    private suspend fun <T> guardar(resultado: Resultado<T>, mensajeExito: Int) {
        when (resultado) {
            is Resultado.Exito -> {
                errores.value = null
                mensaje.value = getApplication<Application>().getString(mensajeExito)
                when (val opciones = repo.carrerasAdmin(null, todas = true)) {
                    is Resultado.Exito -> { opcionesCarreras.value = opciones.dato.data; carreras.value = opciones.dato.data }
                    else -> mensaje.value = opciones.mensajeError()
                }
                buscar(ultimaConsultaClases, ultimoTexto, ultimaPagina)
            }
            is Resultado.ErrorValidacion -> { errores.value = resultado.errores; mensaje.value = resultado.mensaje }
            else -> mensaje.value = resultado.mensajeError()
        }
    }

    private fun ejecutar(bloque: suspend () -> Unit) = viewModelScope.launch {
        trabajando.value = true
        try { bloque() } finally { trabajando.value = false }
    }
}

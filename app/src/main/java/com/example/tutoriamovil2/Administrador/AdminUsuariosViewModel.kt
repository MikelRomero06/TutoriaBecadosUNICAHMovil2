package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.UsuarioAdminRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.TutorCompletadasDto
import com.example.tutoriamovil2.red.dto.UsuarioAdminDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.launch

class AdminUsuariosViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = UsuarioAdminRepositorio(ApiCliente.admin(app))
    private val tutoresMutable = MutableLiveData<EstadoLista<UsuarioAdminDto>>(EstadoLista.Cargando)
    val tutores: LiveData<EstadoLista<UsuarioAdminDto>> = tutoresMutable
    private val estudiantesMutable = MutableLiveData<EstadoLista<UsuarioAdminDto>>(EstadoLista.Cargando)
    val estudiantes: LiveData<EstadoLista<UsuarioAdminDto>> = estudiantesMutable
    val paginaTutores = MutableLiveData(1)
    val totalPaginasTutores = MutableLiveData(1)
    val paginaEstudiantes = MutableLiveData(1)
    val totalPaginasEstudiantes = MutableLiveData(1)
    val totalTutores = MutableLiveData<Int?>(null)
    val totalEstudiantes = MutableLiveData<Int?>(null)
    fun filtroActual(tipo: String): String = if (tipo == TUTORES) buscarTutores else buscarEstudiantes
    val cargandoTutores = MutableLiveData(false)
    val cargandoEstudiantes = MutableLiveData(false)
    val detalle = MutableLiveData<Map<Long, TutorCompletadasDto>>(emptyMap())
    val detallesCargando = MutableLiveData<Set<Long>>(emptySet())
    val erroresDetalle = MutableLiveData<Map<Long, String>>(emptyMap())
    private var buscarTutores = ""
    private var buscarEstudiantes = ""
    private var trabajoTutores: Job? = null
    private var trabajoEstudiantes: Job? = null

    fun cargarTodo() { cargar("tutores"); cargar("estudiantes") }
    fun buscar(tipo: String, texto: String) {
        if (tipo == TUTORES) buscarTutores = texto.trim() else buscarEstudiantes = texto.trim()
        if (tipo == TUTORES) paginaTutores.value = 1 else paginaEstudiantes.value = 1
        cargar(tipo)
    }
    fun cambiarPagina(tipo: String, pagina: Int) {
        if (tipo == TUTORES) paginaTutores.value = pagina.coerceAtLeast(1) else paginaEstudiantes.value = pagina.coerceAtLeast(1)
        cargar(tipo)
    }
    fun cargarDetalle(id: Long, reintentar: Boolean = false) {
        if (id in detallesCargando.value.orEmpty() || (!reintentar && detalle.value?.containsKey(id) == true)) return
        detallesCargando.value = detallesCargando.value.orEmpty() + id
        erroresDetalle.value = erroresDetalle.value.orEmpty() - id
        viewModelScope.launch {
            when (val resultado = repo.tutoriasCompletadas(id)) {
                is Resultado.Exito -> detalle.value = detalle.value.orEmpty() + (id to resultado.dato)
                else -> erroresDetalle.value = erroresDetalle.value.orEmpty() + (id to resultado.mensajeError())
            }
            detallesCargando.value = detallesCargando.value.orEmpty() - id
        }
    }

    private fun cargar(tipo: String) {
        val tutores = tipo == TUTORES
        val trabajo = if (tutores) trabajoTutores else trabajoEstudiantes
        trabajo?.cancel()
        if (tutores) cargandoTutores.value = true else cargandoEstudiantes.value = true
        if (tutores) { totalTutores.value = null; tutoresMutable.value = EstadoLista.Cargando }
        else { totalEstudiantes.value = null; estudiantesMutable.value = EstadoLista.Cargando }
        val pagina = if (tutores) paginaTutores.value ?: 1 else paginaEstudiantes.value ?: 1
        val filtro = if (tutores) buscarTutores else buscarEstudiantes
        val job = viewModelScope.launch {
            val resultado = repo.listar(tipo, filtro, pagina)
            coroutineContext.ensureActive()
            when (resultado) {
                is Resultado.Exito -> {
                    val lista = resultado.dato.items
                    if (tutores) {
                        paginaTutores.value = resultado.dato.meta?.paginaActual ?: pagina
                        totalPaginasTutores.value = resultado.dato.meta?.ultimaPagina ?: 1
                        totalTutores.value = resultado.dato.meta?.total
                        tutoresMutable.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista)
                    } else {
                        paginaEstudiantes.value = resultado.dato.meta?.paginaActual ?: pagina
                        totalPaginasEstudiantes.value = resultado.dato.meta?.ultimaPagina ?: 1
                        totalEstudiantes.value = resultado.dato.meta?.total
                        estudiantesMutable.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista)
                    }
                }
                else -> if (tutores) tutoresMutable.value = EstadoLista.Error(resultado.mensajeError()) else estudiantesMutable.value = EstadoLista.Error(resultado.mensajeError())
            }
            if (tutores) cargandoTutores.value = false else cargandoEstudiantes.value = false
        }
        if (tutores) trabajoTutores = job else trabajoEstudiantes = job
    }

    companion object { const val TUTORES = "tutores"; const val ESTUDIANTES = "estudiantes" }
}


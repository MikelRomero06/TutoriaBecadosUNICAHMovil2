package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.data.AuthRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.AdminResumenDto
import com.example.tutoriamovil2.red.dto.TutoriaDto
import kotlinx.coroutines.launch

sealed class EstadoAdminInicio {
    data object Cargando : EstadoAdminInicio()
    data class Exito(val resumen: AdminResumenDto, val tutorias: List<TutoriaDto>) : EstadoAdminInicio()
    data class Error(val mensaje: String) : EstadoAdminInicio()
}

/** Contadores del día y lista de tutorías de hoy. */
class AdminInicioViewModel(app: Application) : AndroidViewModel(app) {

    var facultadResumen: String? = null
        private set
    var facultadPrograma: String? = null
        private set
    private var consultaResumen: kotlinx.coroutines.Job? = null
    private var consultaPrograma: kotlinx.coroutines.Job? = null

    private val repo = AdminRepositorio(ApiCliente.admin(app))
    private val authRepo = AuthRepositorio(ApiCliente.auth(app))
    val programa = MutableLiveData<com.example.tutoriamovil2.red.dto.ProgramaContadoresDto?>()
    val errorPrograma = MutableLiveData<String?>()
    val esPrincipal = MutableLiveData(false)
    val subtituloPrograma = MutableLiveData<String>()

    private val _estado = MutableLiveData<EstadoAdminInicio>(EstadoAdminInicio.Cargando)
    val estado: LiveData<EstadoAdminInicio> = _estado

    fun cargar() {
        viewModelScope.launch {
            when (val yo = authRepo.yo()) {
                is Resultado.Exito -> {
                    esPrincipal.value = yo.dato.usuario.esAdminPrincipal
                    programa.value = null
                    errorPrograma.value = null
                    if (yo.dato.usuario.esAdminPrincipal) {
                        when (val global = com.example.tutoriamovil2.data.llamarApi({ ApiCliente.admin(getApplication()).programa(facultadPrograma) }) { it.data }) {
                            is Resultado.Exito -> programa.value = global.dato
                            else -> errorPrograma.value = global.mensajeError()
                        }
                    }
                    subtituloPrograma.value = subtitulo(
                    yo.dato.usuario.esAdminPrincipal,
                    yo.dato.usuario.campus?.nombre,
                    getApplication<Application>().getString(com.example.tutoriamovil2.R.string.admin_todo_programa),
                )
                }
                else -> Unit
            }
        }
        // Si ya hay datos en pantalla se refrescan sin tapar el contenido con el indicador de carga.
        if (_estado.value !is EstadoAdminInicio.Exito) _estado.value = EstadoAdminInicio.Cargando
        viewModelScope.launch {
            _estado.value = when (val r = repo.resumen(facultadResumen)) {
                is Resultado.Exito ->
                    EstadoAdminInicio.Exito(r.dato, r.dato.tutoriasHoy.sortedBy { it.horaInicio ?: 0 })
                else -> EstadoAdminInicio.Error(r.mensajeError())
            }
        }
    }

    fun filtrarResumen(facultad: String?) {
        facultadResumen = facultad
        consultaResumen?.cancel()
        consultaResumen = viewModelScope.launch {
            when (val res = repo.resumen(facultad)) {
                is Resultado.Exito -> {
                    val actual = _estado.value as? EstadoAdminInicio.Exito ?: return@launch
                    _estado.value = actual.copy(resumen = res.dato)
                }
                else -> errorFiltro.value = res.mensajeError()
            }
        }
    }

    val errorFiltro = MutableLiveData<String?>()

    fun filtrarPrograma(facultad: String?) {
        facultadPrograma = facultad
        consultaPrograma?.cancel()
        consultaPrograma = viewModelScope.launch {
            when (val res = com.example.tutoriamovil2.data.llamarApi({ ApiCliente.admin(getApplication()).programa(facultad) }) { it.data }) {
                is Resultado.Exito -> programa.value = res.dato
                else -> errorFiltro.value = res.mensajeError()
            }
        }
    }

    companion object {
        fun subtitulo(esPrincipal: Boolean, campus: String?, programa: String): String =
            campus?.takeIf(String::isNotBlank) ?: programa
    }
}

package com.example.tutoriamovil2.perfil

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.Administrador.EstadoLista
import com.example.tutoriamovil2.Administrador.fechaHoraTutoria
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.SugerenciasRepositorio
import com.example.tutoriamovil2.data.TutoriasRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.ListaTutoriasRespuesta
import com.example.tutoriamovil2.red.dto.SugerenciaDto
import com.example.tutoriamovil2.red.dto.SugerenciaPeticion
import com.example.tutoriamovil2.red.dto.TutoriaDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Una tutoría que se puede ligar al envío. */
data class OpcionTutoria(val id: Long, val etiqueta: String)

/** Formulario del buzón y lista de "Mis envíos". */
class BuzonViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SugerenciasRepositorio(ApiCliente.sugerencias(app))
    private val tutorias = TutoriasRepositorio(ApiCliente.tutorias(app))

    private val _estado = MutableLiveData<EstadoLista<SugerenciaDto>>(EstadoLista.Cargando)
    val estado: LiveData<EstadoLista<SugerenciaDto>> = _estado

    val hayMas = MutableLiveData(false)
    val cargando = MutableLiveData(false)
    val enviando = MutableLiveData(false)

    /** Resultado del último envío; el fragmento lo consume y lo deja en null. */
    val resultado = MutableLiveData<Resultado<SugerenciaDto>?>(null)

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val _opciones = MutableLiveData<List<OpcionTutoria>>(emptyList())
    val opciones: LiveData<List<OpcionTutoria>> = _opciones

    // Lo elegido en el formulario sobrevive a un giro de pantalla.
    var tipo: String = TIPO_SUGERENCIA
    var categoria: String? = null
    var tutoriaId: Long? = null
    private var formularioListo = false
    private var opcionesCargadas = false

    private val lista = mutableListOf<SugerenciaDto>()
    var filtro = com.example.tutoriamovil2.base.FiltroListado()
        private set
    fun filtrar(nuevo: com.example.tutoriamovil2.base.FiltroListado) {
        filtro = nuevo
        cargar(forzarCarga = true)
    }
    private var pagina = 0
    private var trabajo: Job? = null
    var errorMas = false
        private set

    /** Aplica el tipo y la tutoría con que se abrió la pantalla; solo la primera vez. */
    fun prepararFormulario(tipoInicial: String?, tutoriaInicial: Long?, etiqueta: String?) {
        if (formularioListo) return
        formularioListo = true
        if (tipoInicial == TIPO_QUEJA || tipoInicial == TIPO_SUGERENCIA) tipo = tipoInicial
        tutoriaId = tutoriaInicial?.takeIf { it > 0 }
        if (tutoriaId != null && etiqueta != null) _opciones.value = listOf(OpcionTutoria(tutoriaId!!, etiqueta))
    }

    fun cargarOpciones(esTutor: Boolean) {
        if (opcionesCargadas) return
        opcionesCargadas = true
        viewModelScope.launch {
            val todas = coroutineScope {
                val proximas = async { tutorias.misTutorias("proximas", 1) }
                val historial = async { tutorias.misTutorias("historial", 1) }
                val agenda = if (esTutor) async { tutorias.miAgenda("historial", 1) } else null
                listOfNotNull(proximas.await(), historial.await(), agenda?.await())
            }
            val encontradas = todas.filterIsInstance<Resultado.Exito<ListaTutoriasRespuesta>>()
                .flatMap { it.dato.data }
                .distinctBy { it.id }
                .map { OpcionTutoria(it.id, etiquetaTutoria(it, esTutor)) }
            val actual = _opciones.value.orEmpty()
            _opciones.value = actual + encontradas.filter { nueva -> actual.none { it.id == nueva.id } }
            // Si no se pudo traer ninguna, se permite reintentar al volver a abrir la pantalla.
            if (todas.none { it is Resultado.Exito }) opcionesCargadas = false
        }
    }

    private fun etiquetaTutoria(t: TutoriaDto, esTutor: Boolean): String {
        val ctx = getApplication<Application>()
        val materia = t.materia?.nombre?.ifBlank { null } ?: ctx.getString(R.string.buzon_tutoria_sin_materia)
        val fecha = fechaHoraTutoria(t)
        val otro = (if (esTutor) t.estudiante?.name else t.tutor?.name)?.ifBlank { null }
        return if (otro == null) ctx.getString(R.string.buzon_opcion_tutoria, materia, fecha)
        else ctx.getString(R.string.buzon_opcion_tutoria_con, materia, fecha, otro)
    }

    fun cargar(forzarCarga: Boolean = false, mas: Boolean = false) {
        if (mas && (trabajo?.isActive == true || hayMas.value != true)) return
        if (!mas) trabajo?.cancel()
        errorMas = false
        cargando.value = true
        if (!mas && (forzarCarga || _estado.value !is EstadoLista.Exito)) _estado.value = EstadoLista.Cargando
        trabajo = viewModelScope.launch {
            val siguiente = if (mas) pagina + 1 else 1
            when (val res = repo.listar(siguiente, filtro)) {
                is Resultado.Exito -> {
                    if (!mas) lista.clear()
                    lista.addAll(res.dato.items.filter { nuevo -> lista.none { it.id == nuevo.id } })
                    pagina = res.dato.meta?.paginaActual ?: siguiente
                    hayMas.value = res.dato.hayMas
                    publicar()
                }
                else -> if (mas) {
                    errorMas = true
                    _mensaje.value = res.mensajeError()
                } else _estado.value = EstadoLista.Error(res.mensajeError())
            }
            cargando.value = false
        }
    }

    fun enviar(asunto: String, descripcion: String) {
        val categoriaElegida = categoria ?: return
        if (enviando.value == true) return
        enviando.value = true
        viewModelScope.launch {
            val res = repo.enviar(SugerenciaPeticion(tipo, categoriaElegida, asunto, descripcion, tutoriaId))
            if (res is Resultado.Exito) {
                lista.add(0, res.dato)
                publicar()
                // El formulario queda limpio para el siguiente envío.
                categoria = null
                tutoriaId = null
            }
            resultado.value = res
            enviando.value = false
        }
    }

    fun consumirMensaje() {
        _mensaje.value = null
    }

    private fun publicar() {
        _estado.value = if (lista.isEmpty()) EstadoLista.Vacio else EstadoLista.Exito(lista.toList())
    }
}

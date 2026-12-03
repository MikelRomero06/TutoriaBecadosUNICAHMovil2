package com.example.tutoriamovil2.Tutor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.TutoriasRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.MateriaSeleccionDto
import kotlinx.coroutines.launch

class MisMateriasViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TutoriasRepositorio(ApiCliente.tutorias(app))
    val materias = MutableLiveData<List<MateriaSeleccionDto>>()
    val seleccionadas = linkedSetOf<Long>()
    val cargando = MutableLiveData(false)
    val mensaje = MutableLiveData<String?>()
    val error = MutableLiveData<String?>()
    val guardado = MutableLiveData(false)
    fun cargar() {
        if (cargando.value == true) return
        cargando.value = true
        error.value = null
        viewModelScope.launch {
            when (val res = repo.misMaterias()) {
                is Resultado.Exito -> {
                    seleccionadas.clear()
                    seleccionadas.addAll(res.dato.seleccionadas)
                    // Las que ya da van primero; el resto sigue en orden alfabético.
                    materias.value = res.dato.materias.sortedByDescending { it.id in seleccionadas }
                }
                else -> error.value = res.mensajeError()
            }
            cargando.value = false
        }
    }
    fun guardar() {
        if (cargando.value == true) return
        if (seleccionadas.size !in 1..10) {
            mensaje.value = getApplication<Application>().getString(com.example.tutoriamovil2.R.string.materias_limite)
            return
        }
        cargando.value = true
        viewModelScope.launch {
            when (val res = repo.guardarMaterias(seleccionadas.toList())) {
                is Resultado.Exito -> {
                    seleccionadas.clear(); seleccionadas.addAll(res.dato.seleccionadas)
                    guardado.value = true
                }
                else -> mensaje.value = res.mensajeError()
            }
            cargando.value = false
        }
    }
}

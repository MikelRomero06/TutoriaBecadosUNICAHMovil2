package com.example.tutoriamovil2.Tutor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.InicioRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import kotlinx.coroutines.launch

/** Cantidad de notificaciones sin leer para la campana de la Agenda del tutor. */
class ContadorNoLeidasViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = InicioRepositorio(ApiCliente.notificaciones(app))

    private val _sinLeer = MutableLiveData(0)
    val sinLeer: LiveData<Int> = _sinLeer

    fun cargar() {
        viewModelScope.launch {
            val res = repo.notificaciones()
            if (res is Resultado.Exito) _sinLeer.value = res.dato.count { !it.leida }
        }
    }
}

package com.example.tutoriamovil2.Administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import kotlinx.coroutines.launch

/** Envíos del buzón sin responder, para la insignia de la pestaña Más. */
class BuzonContadorViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepositorio(ApiCliente.admin(app))
    val sinResponder = MutableLiveData(0)

    fun cargar() {
        viewModelScope.launch {
            val res = repo.resumen()
            if (res is Resultado.Exito) sinResponder.value = res.dato.contadores.sugerenciasSinResponder
        }
    }
}

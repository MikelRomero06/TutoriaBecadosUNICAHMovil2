package com.example.tutoriamovil2.base

import android.view.View
import androidx.fragment.app.Fragment
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.EstadoVacioBinding

/** Vista de "no hay nada que mostrar" (ilustración y mensaje) para pantallas que arman su lista por código. */
fun Fragment.vistaVacia(mensaje: Int): View {
    val vacio = EstadoVacioBinding.inflate(layoutInflater)
    vacio.tvMensaje.setText(mensaje)
    vacio.btnReintentar.visibility = View.GONE
    return vacio.root
}

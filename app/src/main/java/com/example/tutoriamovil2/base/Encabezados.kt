package com.example.tutoriamovil2.base

import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.databinding.EncabezadoSeccionBinding

fun Fragment.configurarEncabezado(encabezado: EncabezadoSeccionBinding, titulo: Int, subtitulo: Int? = null, volver: Boolean = false) {
    encabezado.tvTitulo.setText(titulo)
    encabezado.tvSubtitulo.isVisible = subtitulo != null
    subtitulo?.let { encabezado.tvSubtitulo.setText(it) }
    encabezado.btnVolver.isVisible = volver
    encabezado.tvTitulo.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        marginStart = if (volver) (12 * resources.displayMetrics.density).toInt() else 0
    }
    encabezado.btnVolver.setOnClickListener { findNavController().popBackStack() }
}

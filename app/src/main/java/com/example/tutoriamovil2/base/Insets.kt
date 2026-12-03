package com.example.tutoriamovil2.base

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

fun prepararInsetsTeclado(
    contenedor: View,
    aplicar: ((View, WindowInsetsCompat, Int) -> Unit)? = null,
    espacioInferior: () -> Int = { 0 },
) {
    val inferiorInicial = contenedor.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(contenedor) { vista, insets ->
        val teclado = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        if (aplicar != null) aplicar(vista, insets, teclado)
        else vista.updatePadding(bottom = inferiorInicial + (teclado - espacioInferior()).coerceAtLeast(0))
        insets
    }
    ViewCompat.requestApplyInsets(contenedor)
}

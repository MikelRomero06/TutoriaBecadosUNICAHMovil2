package com.example.tutoriamovil2.base

import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputLayout

fun EditText.campoContenedor(): TextInputLayout? {
    var actual = parent
    while (actual is View) {
        if (actual is TextInputLayout) return actual
        actual = actual.parent
    }
    return null
}

fun prepararFormulario(boton: View, vararg campos: EditText, aviso: View? = null) {
    campos.forEachIndexed { indice, campo ->
        val ultimo = indice == campos.lastIndex
        campo.imeOptions = if (ultimo) EditorInfo.IME_ACTION_DONE else EditorInfo.IME_ACTION_NEXT
        campo.doAfterTextChanged {
            campo.error = null
            campo.campoContenedor()?.error = null
            aviso?.visibility = View.GONE
        }
        campo.setOnEditorActionListener { _, accion, _ ->
            when (accion) {
                EditorInfo.IME_ACTION_DONE -> { if (boton.isEnabled) boton.performClick(); true }
                EditorInfo.IME_ACTION_NEXT -> { campos.getOrNull(indice + 1)?.requestFocus(); true }
                else -> false
            }
        }
    }
}

fun EditText.mostrarErrorCampo(mensaje: String?) {
    val contenedor = campoContenedor()
    if (contenedor != null) contenedor.error = mensaje else error = mensaje
}

fun prepararCampos(campos: List<EditText>, boton: View, aviso: View? = null) {
    prepararFormulario(boton, *campos.toTypedArray(), aviso = aviso)
}

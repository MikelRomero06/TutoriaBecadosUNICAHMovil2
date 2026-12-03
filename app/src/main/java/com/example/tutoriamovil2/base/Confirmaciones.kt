package com.example.tutoriamovil2.base

import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.tutoriamovil2.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

fun confirmarAccion(fragment: Fragment, titulo: Int, mensaje: Int, accion: Int, alConfirmar: () -> Unit) {
    val vista = fragment.view ?: return
    if (vista.getTag(R.id.confirmacion_pendiente) != null) return
    val dialogo = MaterialAlertDialogBuilder(fragment.requireContext())
        .setTitle(titulo)
        .setMessage(mensaje)
        // "Volver" y no "Cancelar": en "¿Cancelar la tutoría?" se prestaría a confusión.
        .setNegativeButton(R.string.volver, null)
        .setPositiveButton(accion) { _, _ -> alConfirmar() }
        .create()
    val ciclo = fragment.viewLifecycleOwner.lifecycle
    val observador = object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) { dialogo.dismiss() }
    }
    vista.setTag(R.id.confirmacion_pendiente, dialogo)
    dialogo.setOnDismissListener {
        vista.setTag(R.id.confirmacion_pendiente, null)
        ciclo.removeObserver(observador)
    }
    ciclo.addObserver(observador)
    dialogo.show()
}

fun confirmarCerrarSesion(fragment: Fragment, alConfirmar: () -> Unit) {
    confirmarAccion(fragment, R.string.sesion_confirmar_titulo, R.string.sesion_confirmar_mensaje,
        R.string.sesion_confirmar_accion, alConfirmar)
}

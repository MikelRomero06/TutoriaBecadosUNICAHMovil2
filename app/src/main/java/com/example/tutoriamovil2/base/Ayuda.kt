package com.example.tutoriamovil2.base

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.red.ApiConfig
import com.example.tutoriamovil2.red.Enlaces

/** Abre "Ayuda y manual" de la web en el navegador. */
fun Fragment.abrirAyuda() {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(Enlaces.ayuda(ApiConfig.BASE_URL)))
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(requireContext(), R.string.ayuda_sin_navegador, Toast.LENGTH_LONG).show()
    }
}

package com.example.tutoriamovil2.graficas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import com.example.tutoriamovil2.data.ReporteRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.google.android.material.button.MaterialButton

internal fun LinearLayout.agregarDescargaGrafica(titulo: () -> String) {
    val grafica = this
    val boton = MaterialButton(context).apply {
        text = "Descargar gráfica"
        contentDescription = "Descargar gráfica en PNG"
    }
    addView(boton, LinearLayout.LayoutParams(-1, -2))
    boton.setOnClickListener {
        if (width <= 0 || height <= 0 || !boton.isEnabled) return@setOnClickListener
        boton.isEnabled = false
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        boton.visibility = View.INVISIBLE
        grafica.draw(canvas)
        boton.visibility = View.VISIBLE
        val nombre = titulo()
        val contexto = context.applicationContext
        Thread {
            val mensaje = try {
                val archivo = ReporteRepositorio(ApiCliente.admin(contexto), contexto).guardarImagen(bitmap, nombre)
                if (archivo.enDescargas) "Gráfica guardada en Descargas." else "Gráfica guardada en la carpeta de la app."
            } catch (_: Exception) {
                "No se pudo guardar la gráfica. Intente de nuevo."
            } finally {
                bitmap.recycle()
            }
            boton.post {
                boton.isEnabled = true
                Toast.makeText(contexto, mensaje, Toast.LENGTH_LONG).show()
            }
        }.start()
    }
}

package com.example.tutoriamovil2.base

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.ArchivoReporte
import com.example.tutoriamovil2.data.ReporteRepositorio
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Descarga un reporte (`csv` o `pdf`) y ofrece abrirlo. Evita pedidos repetidos con [enCurso]
 * y avisa del resultado; [alCambiar] sirve para deshabilitar los botones mientras tanto.
 */
fun Fragment.descargarReporte(
    tipo: String,
    formato: String,
    filtros: Map<String, String> = emptyMap(),
    alCambiar: (Boolean) -> Unit = {},
) {
    val vista = view ?: return
    if (vista.getTag(R.id.descarga_en_curso) != null) return
    vista.setTag(R.id.descarga_en_curso, true)
    alCambiar(true)
    Toast.makeText(requireContext(), R.string.reporte_preparando, Toast.LENGTH_SHORT).show()
    val contexto = requireContext().applicationContext
    viewLifecycleOwner.lifecycleScope.launch {
        val repo = ReporteRepositorio(ApiCliente.admin(contexto), contexto)
        val resultado = repo.descargar(tipo, formato, filtros)
        vista.setTag(R.id.descarga_en_curso, null)
        alCambiar(false)
        if (!isAdded) return@launch
        when (resultado) {
            is Resultado.Exito -> avisarArchivo(resultado.dato)
            else -> Snackbar.make(vista, getString(R.string.reporte_error, resultado.mensajeError()), Snackbar.LENGTH_LONG).show()
        }
    }
}

private fun Fragment.avisarArchivo(archivo: ArchivoReporte) {
    val vista = view ?: return
    val mensaje = getString(if (archivo.enDescargas) R.string.reporte_guardado else R.string.reporte_guardado_app, archivo.nombre)
    Snackbar.make(vista, mensaje, 8000)
        .setAction(R.string.reporte_abrir) { abrirArchivo(archivo) }
        .show()
}

/** Abre el archivo con la app que el teléfono tenga para ese tipo; si no hay, lo dice. */
fun Fragment.abrirArchivo(archivo: ArchivoReporte) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(archivo.uri, archivo.mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        startActivity(Intent.createChooser(intent, getString(R.string.reporte_abrir_con)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(requireContext(), R.string.reporte_sin_visor, Toast.LENGTH_LONG).show()
    }
}

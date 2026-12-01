package com.example.tutoriamovil2.Administrador

import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
import com.example.tutoriamovil2.Estudiante.horaTexto
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.red.dto.TutoriaDto
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** "30/11 14:00" con la fecha y la hora de inicio de la tutoría. */
fun fechaHoraTutoria(tutoria: TutoriaDto?): String {
    val fecha = tutoria?.fecha ?: return ""
    val dia = try {
        val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha)
        SimpleDateFormat("dd/MM", Locale.US).format(entrada!!)
    } catch (_: Exception) {
        fecha
    }
    val hora = tutoria.horaInicio?.let { horaTexto(it) }
    return if (hora == null) dia else "$dia $hora"
}

/** "30/11 14:00" a partir de una fecha ISO del servidor (viene en UTC). */
fun fechaHoraIso(iso: String?): String {
    if (iso.isNullOrBlank() || iso.length < 19) return iso.orEmpty()
    return try {
        val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(iso.substring(0, 19))
        SimpleDateFormat("dd/MM HH:mm", Locale.US).format(entrada!!)
    } catch (_: Exception) {
        iso
    }
}

/** Pinta un botón de filtro como activo (relleno azul) o inactivo (borde azul). */
fun MaterialButton.marcarFiltro(activo: Boolean) {
    val azul = ContextCompat.getColor(context, R.color.primary)
    val blanco = ContextCompat.getColor(context, R.color.white)
    backgroundTintList = ColorStateList.valueOf(if (activo) azul else blanco)
    setTextColor(if (activo) blanco else azul)
}

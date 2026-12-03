package com.example.tutoriamovil2.perfil

import android.content.Context
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tutoriamovil2.Estudiante.horaTexto
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.red.dto.SugerenciaTutoriaDto
import java.text.SimpleDateFormat
import java.util.Locale

const val TIPO_SUGERENCIA = "SUGERENCIA"
const val TIPO_QUEJA = "QUEJA"

/** Códigos de categoría en el orden en que se ofrecen. */
val categoriasBuzon = listOf("SOBRE_TUTOR", "SOBRE_ESTUDIANTE", "SOBRE_EL_SISTEMA", "OTRO")

fun textoTipo(ctx: Context, tipo: String?): String =
    ctx.getString(if (tipo == TIPO_QUEJA) R.string.buzon_tipo_queja else R.string.buzon_tipo_sugerencia)

fun textoCategoria(ctx: Context, categoria: String?): String = ctx.getString(
    when (categoria) {
        "SOBRE_TUTOR" -> R.string.buzon_cat_tutor
        "SOBRE_ESTUDIANTE" -> R.string.buzon_cat_estudiante
        "SOBRE_EL_SISTEMA" -> R.string.buzon_cat_sistema
        else -> R.string.buzon_cat_otro
    },
)

/** Pinta la píldora del estado: Abierta, En revisión o Respondida. */
fun TextView.mostrarEstadoBuzon(estado: String?) {
    val (texto, fondo, color) = when (estado) {
        "EN_REVISION" -> Triple(R.string.buzon_estado_revision, R.drawable.bg_pill_blue, R.color.primary)
        "CERRADA" -> Triple(R.string.buzon_estado_respondida, R.drawable.bg_pill_green, R.color.success)
        else -> Triple(R.string.buzon_estado_abierta, R.drawable.bg_pill_yellow, R.color.warning_text)
    }
    setText(texto)
    setBackgroundResource(fondo)
    setTextColor(ContextCompat.getColor(context, color))
}

/** "30/11 14:00" con la fecha `Y-m-d` y la hora de inicio de la tutoría ligada. */
fun fechaHoraSugerenciaTutoria(tutoria: SugerenciaTutoriaDto): String {
    val fecha = tutoria.fecha
    val dia = if (fecha == null) "" else try {
        SimpleDateFormat("dd/MM", Locale.US).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha)!!)
    } catch (_: Exception) {
        fecha
    }
    val hora = tutoria.horaInicio?.let { horaTexto(it) }.orEmpty()
    return listOf(dia, hora).filter { it.isNotBlank() }.joinToString(" ")
}

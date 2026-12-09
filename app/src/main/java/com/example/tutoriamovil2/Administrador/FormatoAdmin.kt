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

/**
 * "30/11 14:00" a partir de una fecha ISO del servidor. Unas respuestas vienen en UTC
 * ("…Z") y otras con la zona de Honduras ("…-06:00"), así que se respeta el desfase.
 */
fun fechaHoraIso(iso: String?): String {
    if (iso.isNullOrBlank() || iso.length < 19) return iso.orEmpty()
    val desfase = Regex("[+-]\\d{2}:?\\d{2}$").find(iso)?.value.orEmpty()
    return try {
        val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT$desfase")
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

fun nombreEvento(contexto: android.content.Context, tipo: String?): String {
    val recurso = when (tipo) {
        "ADMIN_ACTIVADO" -> R.string.evento_admin_activado
        "ADMIN_CREADO" -> R.string.evento_admin_creado
        "ADMIN_DESACTIVADO" -> R.string.evento_admin_desactivado
        "ASISTENCIA_CONFIRMADA" -> R.string.evento_asistencia_confirmada
        "CITACION_CREADA" -> R.string.evento_citacion_creada
        "CUENTA_APROBADA" -> R.string.evento_cuenta_aprobada
        "CUENTA_DESACTIVADA" -> R.string.evento_cuenta_desactivada
        "CUENTA_RECHAZADA" -> R.string.evento_cuenta_rechazada
        "CUENTA_SOLICITADA" -> R.string.evento_cuenta_solicitada
        "EDICION_PERFIL_APROBADA" -> R.string.evento_edicion_perfil_aprobada
        "EDICION_PERFIL_RECHAZADA" -> R.string.evento_edicion_perfil_rechazada
        "EDICION_PERFIL_SOLICITADA" -> R.string.evento_edicion_perfil_solicitada
        "FOTO_APROBADA" -> R.string.evento_foto_aprobada
        "FOTO_RECHAZADA" -> R.string.evento_foto_rechazada
        "INASISTENCIA_REPORTADA" -> R.string.evento_inasistencia_reportada
        "NO_REALIZADA_REVISADA" -> R.string.evento_no_realizada_revisada
        "PARAMETRO_ACTUALIZADO" -> R.string.evento_parametro_actualizado
        "TUTORIA_CANCELADA" -> R.string.evento_tutoria_cancelada
        "TUTORIA_CALIFICADA" -> R.string.evento_tutoria_calificada
        "TUTORIA_RESERVADA" -> R.string.evento_tutoria_reservada
        "TUTORIA_SIN_CONFIRMAR" -> R.string.evento_tutoria_sin_confirmar
        "TUTOR_APROBADO" -> R.string.evento_tutor_aprobado
        "TUTOR_MATERIAS_ACTUALIZADAS" -> R.string.evento_tutor_materias_actualizadas
        "TUTOR_POSTULADO" -> R.string.evento_tutor_postulado
        "TUTOR_RECHAZADO" -> R.string.evento_tutor_rechazado
        "USUARIO_REACTIVADO" -> R.string.evento_usuario_reactivado
        "USUARIO_REGISTRADO" -> R.string.evento_usuario_registrado
        "USUARIO_ROL_CAMBIADO" -> R.string.evento_usuario_rol_cambiado
        "USUARIO_SUSPENDIDO" -> R.string.evento_usuario_suspendido
        "VALIDADOR_ACTIVADO" -> R.string.evento_validador_activado
        "VALIDADOR_CLAVE_RESTABLECIDA" -> R.string.evento_validador_clave_restablecida
        "VALIDADOR_CREADO" -> R.string.evento_validador_creado
        "VALIDADOR_DESACTIVADO" -> R.string.evento_validador_desactivado
        else -> null
    }
    return recurso?.let { contexto.getString(it) }
        ?: tipo.orEmpty().replace('_', ' ').lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
}

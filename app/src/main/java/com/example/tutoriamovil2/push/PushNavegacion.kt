package com.example.tutoriamovil2.push

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.tutoriamovil2.Administrador.Administrador
import com.example.tutoriamovil2.Estudiante.Estudiante
import com.example.tutoriamovil2.Estudiante.MisTutoriasViewModel
import com.example.tutoriamovil2.Tutor.Tutor
import com.example.tutoriamovil2.data.TutoriasRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.example.tutoriamovil2.red.dto.TutoriaDto

/** Qué pantalla abrir al tocar una notificación. */
object PushNavegacion {

    const val DESTINO_ESTUDIANTE = "estudiante"
    const val DESTINO_TUTOR = "tutor"
    const val DESTINO_ADMIN = "admin"

    // PENDIENTE API: nombres de las claves del `data` del push (supuestos; confirmar con el backend).
    private const val CLAVE_TUTORIA = "tutoria_id"
    private const val CLAVE_CITACION = "citacion_id"
    private const val CLAVE_TIPO = "tipo"

    /** Con la app cerrada, FCM abre el launcher con estas claves en los extras del Intent. */
    private const val CLAVE_FCM = "google.message_id"

    data class Datos(val tutoriaId: Long?, val citacionId: Long?, val esCitacion: Boolean)

    fun esPush(extras: Bundle?): Boolean =
        extras != null && listOf(CLAVE_FCM, CLAVE_TUTORIA, CLAVE_CITACION).any { extras.containsKey(it) }

    fun datos(extras: Bundle?): Datos {
        val citacionId = extras?.getString(CLAVE_CITACION)?.toLongOrNull()
        val tipo = extras?.getString(CLAVE_TIPO)
        return Datos(
            tutoriaId = extras?.getString(CLAVE_TUTORIA)?.toLongOrNull(),
            citacionId = citacionId,
            esCitacion = citacionId != null || tipo?.contains("citacion", ignoreCase = true) == true,
        )
    }

    /** Pantalla de inicio del rol de la sesión guardada, con los extras del push. Null si no hay sesión. */
    fun intentPara(context: Context, extras: Bundle?): Intent? {
        SesionStore.cargar(context)
        if (!SesionStore.hayToken()) return null
        val actividad = when (SesionStore.destino()) {
            DESTINO_ESTUDIANTE -> Estudiante::class.java
            DESTINO_TUTOR -> Tutor::class.java
            DESTINO_ADMIN -> Administrador::class.java
            else -> return null
        }
        return Intent(context, actividad).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (extras != null) putExtras(extras)
        }
    }

    /** No hay `GET tutorias/{id}`: se busca en la primera página de próximas e historial. */
    suspend fun buscarTutoria(context: Context, id: Long): TutoriaDto? {
        val repo = TutoriasRepositorio(ApiCliente.tutorias(context))
        for (tipo in listOf(MisTutoriasViewModel.PROXIMAS, MisTutoriasViewModel.HISTORIAL)) {
            val encontrada = (repo.misTutorias(tipo) as? Resultado.Exito)?.dato?.data?.firstOrNull { it.id == id }
            if (encontrada != null) return encontrada
        }
        return null
    }
}

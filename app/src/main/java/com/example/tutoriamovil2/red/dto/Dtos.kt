package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

data class LoginPeticion(
    val email: String,
    val password: String,
    @SerializedName("device_name") val deviceName: String,
)

data class LoginRespuesta(
    val message: String?,
    val token: String,
    val usuario: UsuarioDto,
)

/** `GET auth/yo` responde `{ "usuario": {...} }`. */
data class UsuarioRespuesta(
    val usuario: UsuarioDto,
)

data class UsuarioDto(
    val id: Long,
    val name: String,
    val email: String,
    val rol: String,
    @SerializedName("carrera_id") val carreraId: Long?,
    val carrera: CarreraDto?,
    val telefono: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
    val activo: Boolean,
    @SerializedName("es_tutor_aprobado") val esTutorAprobado: Boolean,
    @SerializedName("estado_cuenta") val estadoCuenta: String? = null,
    @SerializedName("motivo_rechazo") val motivoRechazo: String? = null,
    @SerializedName("categoria_motivo") val categoriaMotivo: String? = null,
    @SerializedName("campus_id") val campusId: Long? = null,
    val campus: CampusDto? = null,
    @SerializedName("numero_cuenta") val numeroCuenta: String? = null,
    @SerializedName("es_validador") val esValidador: Boolean = false,
    @SerializedName("es_admin_principal") val esAdminPrincipal: Boolean = false,
    @SerializedName("revision_solicitada_at") val revisionSolicitadaEn: String? = null,
    /** False cuando pasó la vigencia anual del correo; null si el servidor no lo manda. */
    @SerializedName("correo_vigente") val correoVigente: Boolean? = null,
    @SerializedName("correo_verificado_en") val correoVerificadoEn: String? = null,
)

/** True si hay que confirmar el correo antes de usar la app. */
val UsuarioDto.correoVencido: Boolean get() = correoVigente == false

data class VerificarCorreoPeticion(val codigo: String)

data class VerificarCorreoRespuesta(val message: String? = null, val usuario: UsuarioDto? = null)

/** Valores de `estado_cuenta`: mientras esté en uno de los dos primeros el usuario no puede usar la app. */
object EstadoCuenta {
    const val PENDIENTE = "PENDIENTE"
    const val RECHAZADA = "RECHAZADA"

    fun enRevision(estado: String?): Boolean =
        estado.equals(PENDIENTE, ignoreCase = true) || estado.equals(RECHAZADA, ignoreCase = true)
}

/** True si Bienestar todavía no aprobó la cuenta (pendiente o rechazada). */
val UsuarioDto.cuentaEnRevision: Boolean get() = EstadoCuenta.enRevision(estadoCuenta)

data class MensajeRespuesta(
    val message: String?,
    val correo: String? = null,
)

/** Formato de error de validación de la API: `{ "message", "errors": { campo: [...] } }`. */
data class ErrorValidacionDto(
    val message: String?,
    val errors: Map<String, List<String>>?,
    val codigo: String? = null,
    @SerializedName("estado_cuenta") val estadoCuenta: String? = null,
)

/** Datos de paginación de Laravel (`meta` en los listados paginados). */
data class MetaPaginacion(
    @SerializedName("current_page") val paginaActual: Int,
    @SerializedName("last_page") val ultimaPagina: Int,
    val total: Int,
)

data class MateriaDto(
    val id: Long,
    val nombre: String?,
    @SerializedName("carrera_id") val carreraId: Long?,
)

/** `GET materias?carrera_id=` responde `{ "data": [...] }`. */
data class ListaMateriasRespuesta(
    val data: List<MateriaDto>,
)

/** `GET tutores` responde paginado: `{ "data": [...], "meta": {...} }`. */
data class ListaTutoresRespuesta(
    val data: List<TutorDto>,
    val meta: MetaPaginacion?,
)

/** `GET tutores/{id}` responde `{ "data": {...} }`. */
data class TutorRespuesta(
    val data: TutorDto,
)

data class TutorDto(
    val id: Long,
    val name: String?,
    val carrera: CarreraDto?,
    @SerializedName("foto_url") val fotoUrl: String?,
    val materias: List<MateriaDto>?,
    @SerializedName("promedio_calificacion") val promedio: Double?,
    @SerializedName("total_calificaciones") val totalCalificaciones: Int?,
    val nuevo: Boolean?,
    val bio: String? = null,
    @SerializedName("total_cumplidas") val totalCumplidas: Int? = null,
)

/** `GET mis-tutorias?tipo=` responde paginado: `{ "data": [...], "meta": {...} }`. */
data class ListaTutoriasRespuesta(
    val data: List<TutoriaDto>,
    val meta: MetaPaginacion?,
)

data class TutoriaDto(
    val id: Long,
    val tema: String?,
    val descripcion: String?,
    val fecha: String?,
    @SerializedName("hora_inicio") val horaInicio: Int?,
    @SerializedName("hora_fin") val horaFin: Int?,
    val modalidad: String?,
    @SerializedName("lugar_o_enlace") val lugarOEnlace: String?,
    val estado: String?,
    @SerializedName("asistencia_confirmada") val asistenciaConfirmada: Boolean?,
    val materia: MateriaDto?,
    val tutor: TutorResumenDto?,
    val calificada: Boolean?,
    val estudiante: EstudianteResumenDto? = null,
)

data class EstudianteResumenDto(
    val id: Long,
    val name: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
    // Puede llegar como texto o como objeto con `nombre`; `Any?` evita que Gson falle si cambia.
    val carrera: Any? = null,
) {
    val nombreCarrera: String?
        get() = when (val c = carrera) {
            is String -> c
            is Map<*, *> -> c["nombre"] as? String
            else -> null
        }
}

data class CancelacionPeticion(val motivo: String)

/** `POST tutorias/{id}/calificar`: `puntuacion` de 1 a 5 (público); el comentario solo lo ve Bienestar. */
data class CalificacionPeticion(
    @SerializedName("puntuacion") val puntaje: Int,
    val comentario: String? = null,
)

/** `POST postulaciones`: materias en las que el estudiante quiere dar tutoría y una presentación opcional. */
data class PostulacionPeticion(
    @SerializedName("materias") val materiaIds: List<Long>,
    val bio: String? = null,
)

/** `POST tutorias/{id}/inasistencia`: el motivo es privado, solo lo lee administración. */
data class InasistenciaPeticion(val motivo: String)

data class TutorResumenDto(
    val id: Long,
    val name: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
)

/** `GET notificaciones` y `GET citaciones` responden paginado: `{ "data": [...] }`. */
data class ListaNotificacionesRespuesta(
    val data: List<NotificacionDto>,
    val meta: MetaPaginacion? = null,
)

data class NoLeidasRespuesta(@SerializedName("no_leidas") val noLeidas: Int)

data class NotificacionDto(
    val id: String,
    val tipo: String?,
    val data: Map<String, Any?>?,
    val leida: Boolean,
    @SerializedName("created_at") val creadaEn: String?,
)

/** `POST/DELETE dispositivos`: la API solo pide el token de FCM. */
data class DispositivoPeticion(
    @SerializedName("fcm_token") val fcmToken: String,
)

data class ListaCitacionesRespuesta(
    val data: List<CitacionDto>,
    val meta: MetaPaginacion? = null,
)

data class CitacionDto(
    val id: Long,
    val mensaje: String?,
    @SerializedName("fecha_cita") val fechaCita: String?,
    val enterado: Boolean,
)

/** `POST tutorias`: modalidad y lugar salen del horario del tutor, no se envían. `fecha` = `yyyy-MM-dd`. */
data class SolicitudPeticion(
    @SerializedName("tutor_id") val tutorId: Long,
    val fecha: String,
    @SerializedName("hora_inicio") val horaInicio: Int,
    @SerializedName("materia_id") val materiaId: Long,
    val tema: String,
    val descripcion: String,
)

/** `POST tutorias` responde `{ "data": {...} }`. */
data class TutoriaRespuesta(
    val data: TutoriaDto,
)

/** `GET app/version`. */
data class VersionAppDto(
    val version: String? = null,
    val url: String? = null,
    val ayuda: String? = null,
)

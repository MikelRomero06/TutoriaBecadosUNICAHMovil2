package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

data class PasswordPeticion(
    @SerializedName("current_password") val actual: String,
    val password: String,
    @SerializedName("password_confirmation") val confirmacion: String,
)

data class RestablecerPasswordPeticion(
    val correo: String,
    val codigo: String,
    val password: String,
    @SerializedName("password_confirmation") val confirmacion: String,
)

data class EdicionPerfilPeticion(
    val name: String,
    @SerializedName("numero_cuenta") val numeroCuenta: String,
    @SerializedName("carrera_id") val carreraId: Long,
    @SerializedName("campus_id") val campusId: Long,
    val motivo: String,
)

data class CambioDatoDto(val antes: Any?, val despues: Any?)

data class EdicionPerfilDto(
    val id: Long,
    val cambios: Map<String, CambioDatoDto>,
    val motivo: String,
    val estado: String,
    @SerializedName("motivo_rechazo") val motivoRechazo: String?,
    val usuario: UsuarioDto?,
)

data class MisEdicionesRespuesta(val solicitudes: List<EdicionPerfilDto>)
data class EdicionPerfilRespuesta(val solicitud: EdicionPerfilDto)
data class ListaEdicionesRespuesta(val data: List<EdicionPerfilDto>, val meta: MetaPaginacion?)

/** Estudiante tal como lo manda `admin/ediciones-perfil` (solo los campos que trae el Resource). */
data class UsuarioEdicionDto(
    val id: Long,
    val name: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
    @SerializedName("numero_cuenta") val numeroCuenta: String?,
    val carrera: NombreDto?,
    val campus: NombreDto?,
)
data class NombreDto(val id: Long?, val nombre: String?)

/** Solicitud de cambio de datos vista por el administrador. */
data class EdicionAdminDto(
    val id: Long,
    val cambios: Map<String, CambioDatoDto>?,
    val motivo: String?,
    val estado: String?,
    @SerializedName("created_at") val creadaEn: String?,
    val usuario: UsuarioEdicionDto?,
)
data class ListaEdicionesAdminRespuesta(val data: List<EdicionAdminDto>, val meta: MetaPaginacion?)

data class EvaluacionDto(
    val id: Long,
    @SerializedName("tutoria_id") val tutoriaId: Long,
    val puntuacion: Int,
    val comentario: String?,
    @SerializedName("created_at") val creadaEn: String?,
)
data class EvaluacionRespuesta(val data: EvaluacionDto)

data class EvaluacionAdminDto(
    val id: Long,
    val tutor: PersonaResumenDto,
    val estudiante: PersonaResumenDto,
    val materia: MateriaDto,
    val puntuacion: Int,
    val comentario: String?,
    @SerializedName("created_at") val creadaEn: String?,
)
data class ResumenTutorDto(
    @SerializedName("tutor_id") val tutorId: Long,
    val tutor: String,
    val promedio: Double,
    val cantidad: Int,
)
data class ListaEvaluacionesRespuesta(
    val data: List<EvaluacionAdminDto>,
    val meta: MetaPaginacion?,
    @SerializedName("resumen_tutores") val resumenTutores: List<ResumenTutorDto>,
)

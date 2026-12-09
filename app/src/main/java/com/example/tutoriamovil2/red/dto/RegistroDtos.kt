package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

data class EnviarCodigoPeticion(
    val correo: String,
)

data class EnviarCodigoRespuesta(
    val message: String?,
    val correo: String? = null,
    @SerializedName("expira_en_minutos") val expiraEnMinutos: Int?,
    @SerializedName("reenviar_en_segundos") val reenviarEnSegundos: Int?,
)

data class VerificarCodigoPeticion(
    val correo: String,
    val codigo: String,
)

data class VerificarCodigoRespuesta(
    val message: String?,
    @SerializedName("registro_token") val registroToken: String,
    @SerializedName("expira_en_minutos") val expiraEnMinutos: Int?,
)

/**
 * Datos del paso "Completar". Se mandan como `multipart/form-data` junto con la foto,
 * por eso no se serializan con Gson: el repositorio los pasa a partes de texto.
 */
data class CompletarRegistroPeticion(
    val registroToken: String,
    val name: String,
    val carreraId: Long,
    val campusId: Long,
    val numeroCuenta: String,
    val telefono: String,
    val password: String,
    val passwordConfirmation: String,
    val deviceName: String,
)

data class CompletarRegistroRespuesta(
    val message: String?,
    val token: String,
    val usuario: UsuarioDto,
)

/** `GET auth/registro/carreras` responde `{ "data": [ {...} ] }` (colección de API Resources). */
data class CarrerasRespuesta(
    val data: List<CarreraDto>,
)

data class CarreraDto(
    val id: Long,
    val nombre: String,
    val codigo: String? = null,
    val facultad: String? = null,
)

/** `GET auth/registro/campus` responde `{ "data": [ {...} ] }`, igual que las carreras. */
data class CampusRespuesta(
    val data: List<CampusDto>,
)

data class CampusDto(
    val id: Long,
    val nombre: String,
    // Solo viene en admin/campus; en el registro ya llegan solo los activos.
    val activo: Boolean? = null,
)

data class FotoRespuesta(
    val message: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
)

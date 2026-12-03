package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

/** Persona mínima de una tutoría ligada a un envío. */
data class SugerenciaPersonaDto(val id: Long, val name: String?)

/** Tutoría a la que se refiere un envío. `fecha` va como `Y-m-d`. */
data class SugerenciaTutoriaDto(
    val id: Long,
    val materia: String?,
    val fecha: String?,
    @SerializedName("hora_inicio") val horaInicio: Int?,
    val tutor: SugerenciaPersonaDto?,
    val estudiante: SugerenciaPersonaDto?,
)

/** Quien escribió el envío; solo llega en las respuestas de administración. */
data class SugerenciaAutorDto(
    val id: Long,
    val name: String?,
    val email: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
    @SerializedName("numero_cuenta") val numeroCuenta: String?,
    @SerializedName("es_tutor") val esTutor: Boolean = false,
    val campus: CampusDto?,
    val carrera: CarreraDto?,
)

/** `tipo`: SUGERENCIA o QUEJA. `estado`: ABIERTA, EN_REVISION o CERRADA. */
data class SugerenciaDto(
    val id: Long,
    val tipo: String?,
    val categoria: String?,
    val asunto: String?,
    val descripcion: String?,
    val estado: String?,
    val respuesta: String? = null,
    @SerializedName("atendida_at") val atendidaEn: String? = null,
    @SerializedName("created_at") val creadaEn: String?,
    val tutoria: SugerenciaTutoriaDto? = null,
    val autor: SugerenciaAutorDto? = null,
    @SerializedName("atendida_por") val atendidaPor: SugerenciaPersonaDto? = null,
)

data class SugerenciaRespuesta(val data: SugerenciaDto)

data class ListaSugerenciasRespuesta(val data: List<SugerenciaDto>, val meta: MetaPaginacion? = null)

/** `POST sugerencias`. `tutoria_id` es opcional. */
data class SugerenciaPeticion(
    val tipo: String,
    val categoria: String,
    val asunto: String,
    val descripcion: String,
    @SerializedName("tutoria_id") val tutoriaId: Long? = null,
)

/** `POST admin/sugerencias/{id}/responder`. */
data class RespuestaSugerenciaPeticion(val respuesta: String)

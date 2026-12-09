package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

data class SolicitudFotoDto(
    val id: Long,
    @SerializedName("foto_nueva_url") val fotoNuevaUrl: String?,
    val estado: String?,
    @SerializedName("motivo_rechazo") val motivoRechazo: String?,
)

// 200 trae foto_url (se aplicó); 202 trae la solicitud pendiente.
data class SubirFotoRespuesta(
    val message: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
    val solicitud: SolicitudFotoDto?,
)

data class SolicitudFotoRespuesta(
    val solicitud: SolicitudFotoDto?,
)

/**
 * `PUT perfil`. `carreraId` solo lo manda el estudiante o tutor (igual a la actual); el admin la deja en null.
 * `campusId` solo lo manda el admin; para otros roles el API lo prohíbe, así que va en null y no se serializa.
 */
data class ActualizarPerfilPeticion(
    val name: String,
    val telefono: String,
    @SerializedName("carrera_id") val carreraId: Long? = null,
    @SerializedName("campus_id") val campusId: Long? = null,
)

/** `POST admin/administradores/{id}/principal`: solo el administrador principal puede mandarlo. */
data class PrincipalPeticion(
    @SerializedName("es_admin_principal") val esAdminPrincipal: Boolean,
)

data class ActualizarPerfilRespuesta(val message: String?, val usuario: UsuarioDto)

package com.example.tutoriamovil2.red.dto

import com.example.tutoriamovil2.R
import com.google.gson.annotations.SerializedName

data class ListaUsuariosRespuesta(val data: List<UsuarioDto>, val meta: MetaPaginacion?)
data class UsuarioDataRespuesta(val data: UsuarioDto)
data class RechazoCuentaPeticion(@SerializedName("categoria_motivo") val categoriaMotivo: String, val motivo: String)
data class CrearPersonalPeticion(
    val name: String,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation") val confirmacion: String,
    @SerializedName("campus_id") val campusId: Long? = null,
    val rol: String? = null,
    @SerializedName("es_admin_principal") val esAdminPrincipal: Boolean? = null,
) {
    companion object {
        fun paraAdminCampus(name: String, email: String, password: String, confirmacion: String) =
            CrearPersonalPeticion(name, email, password, confirmacion, rol = "ADMIN")
    }
}
data class RestablecerClavePeticion(
    val password: String,
    @SerializedName("password_confirmation") val confirmacion: String,
)
data class MateriaSeleccionDto(val id: Long, val nombre: String, val seleccionada: Boolean = false)
data class MateriasTutorRespuesta(val materias: List<MateriaSeleccionDto>, val seleccionadas: List<Long>)
data class MateriasTutorPeticion(val materias: List<Long>)

val categoriasRechazo = listOf("FOTO", "NUMERO_CUENTA", "CAMPUS", "DATOS", "OTRO")
fun categoriaRechazo(codigo: String?): Int = when (codigo) {
    "FOTO" -> R.string.categoria_foto
    "NUMERO_CUENTA" -> R.string.categoria_numero
    "CAMPUS" -> R.string.categoria_campus
    "DATOS" -> R.string.categoria_datos
    else -> R.string.categoria_otro
}

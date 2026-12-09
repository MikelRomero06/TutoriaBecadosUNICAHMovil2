package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

data class CarreraCatalogoRespuesta(val data: CarreraDto)
data class ListaCarrerasCatalogoRespuesta(val data: List<CarreraDto>, val meta: MetaPaginacion? = null)
data class CarreraCatalogoPeticion(val codigo: String, val nombre: String, val facultad: String? = null)

data class ClaseCatalogoDto(
    val id: Long,
    val codigo: String?,
    val nombre: String,
    val carrera: CarreraDto?,
    @SerializedName("carrera_id") val carreraId: Long? = null,
    @SerializedName("en_uso") val enUso: Boolean = false,
)

val ClaseCatalogoDto.nombreCarrera: String get() = carrera?.nombre ?: "General"

data class ClaseCatalogoRespuesta(val data: ClaseCatalogoDto)
data class ListaClasesCatalogoRespuesta(val data: List<ClaseCatalogoDto>, val meta: MetaPaginacion? = null)
data class ClaseCatalogoPeticion(
    val codigo: String,
    val nombre: String,
    @SerializedName("carrera_id") val carreraId: Long?,
)

data class BusquedaCatalogo(val buscar: String? = null, val pagina: Int = 1) {
    fun query(): Map<String, String> = buildMap {
        buscar?.trim()?.takeIf(String::isNotEmpty)?.let { put("buscar", it) }
        put("page", pagina.coerceAtLeast(1).toString())
    }
}

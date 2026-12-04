package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

data class FacultadCatalogoDto(
    val id: Long,
    val codigo: String,
    val nombre: String,
    @SerializedName("materias_count") val materiasCount: Int = 0,
)

data class FacultadCatalogoRespuesta(val data: FacultadCatalogoDto)
data class ListaFacultadesCatalogoRespuesta(val data: List<FacultadCatalogoDto>, val meta: MetaPaginacion? = null)
data class FacultadCatalogoPeticion(val codigo: String, val nombre: String)

data class ClaseCatalogoDto(
    val id: Long,
    val codigo: String?,
    val nombre: String,
    val carrera: CarreraDto?,
    val facultad: FacultadCatalogoDto?,
    @SerializedName("en_uso") val enUso: Boolean = false,
)

data class ClaseCatalogoRespuesta(val data: ClaseCatalogoDto)
data class ListaClasesCatalogoRespuesta(val data: List<ClaseCatalogoDto>, val meta: MetaPaginacion? = null)
data class ClaseCatalogoPeticion(
    val codigo: String,
    val nombre: String,
    @SerializedName("carrera_id") val carreraId: Long,
    @SerializedName("facultad_id") val facultadId: Long,
)

data class BusquedaCatalogo(val buscar: String? = null, val pagina: Int = 1) {
    fun query(): Map<String, String> = buildMap {
        buscar?.trim()?.takeIf(String::isNotEmpty)?.let { put("buscar", it) }
        put("page", pagina.coerceAtLeast(1).toString())
    }
}

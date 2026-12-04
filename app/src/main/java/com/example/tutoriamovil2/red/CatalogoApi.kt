package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.*
import retrofit2.Response
import retrofit2.http.*

interface CatalogoApi {
    @GET("admin/facultades")
    suspend fun facultades(@Query("buscar") buscar: String? = null, @Query("page") pagina: Int? = 1, @Query("todas") todas: Int? = null): Response<ListaFacultadesCatalogoRespuesta>

    @POST("admin/facultades")
    suspend fun crearFacultad(@Body peticion: FacultadCatalogoPeticion): Response<FacultadCatalogoRespuesta>

    @PUT("admin/facultades/{id}")
    suspend fun editarFacultad(@Path("id") id: Long, @Body peticion: FacultadCatalogoPeticion): Response<FacultadCatalogoRespuesta>

    @DELETE("admin/facultades/{id}")
    suspend fun eliminarFacultad(@Path("id") id: Long): Response<Unit>

    @GET("admin/materias")
    suspend fun clases(@Query("buscar") buscar: String? = null, @Query("facultad_id") facultadId: Long? = null, @Query("carrera_id") carreraId: Long? = null, @Query("page") pagina: Int = 1): Response<ListaClasesCatalogoRespuesta>

    @POST("admin/materias")
    suspend fun crearClase(@Body peticion: ClaseCatalogoPeticion): Response<ClaseCatalogoRespuesta>

    @PUT("admin/materias/{id}")
    suspend fun editarClase(@Path("id") id: Long, @Body peticion: ClaseCatalogoPeticion): Response<ClaseCatalogoRespuesta>

    @DELETE("admin/materias/{id}")
    suspend fun eliminarClase(@Path("id") id: Long): Response<Unit>
}

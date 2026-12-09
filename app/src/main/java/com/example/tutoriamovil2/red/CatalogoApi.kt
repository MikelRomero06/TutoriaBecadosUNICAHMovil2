package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.*
import retrofit2.Response
import retrofit2.http.*

interface CatalogoApi {
    @GET("admin/carreras")
    suspend fun carreras(@Query("buscar") buscar: String? = null, @Query("page") pagina: Int? = 1, @Query("todas") todas: Int? = null): Response<ListaCarrerasCatalogoRespuesta>

    @POST("admin/carreras")
    suspend fun crearCarrera(@Body peticion: CarreraCatalogoPeticion): Response<CarreraCatalogoRespuesta>

    @PUT("admin/carreras/{id}")
    suspend fun editarCarrera(@Path("id") id: Long, @Body peticion: CarreraCatalogoPeticion): Response<CarreraCatalogoRespuesta>

    @DELETE("admin/carreras/{id}")
    suspend fun eliminarCarrera(@Path("id") id: Long): Response<Unit>

    @GET("admin/materias")
    suspend fun clases(@Query("buscar") buscar: String? = null, @Query("carrera_id") carreraId: String? = null, @Query("page") pagina: Int = 1): Response<ListaClasesCatalogoRespuesta>

    @POST("admin/materias")
    suspend fun crearClase(@Body peticion: ClaseCatalogoPeticion): Response<ClaseCatalogoRespuesta>

    @PUT("admin/materias/{id}")
    suspend fun editarClase(@Path("id") id: Long, @Body peticion: ClaseCatalogoPeticion): Response<ClaseCatalogoRespuesta>

    @DELETE("admin/materias/{id}")
    suspend fun eliminarClase(@Path("id") id: Long): Response<Unit>
}

package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.AdminResumenRespuesta
import com.example.tutoriamovil2.red.dto.CitacionCreadaRespuesta
import com.example.tutoriamovil2.red.dto.CitacionPeticion
import com.example.tutoriamovil2.red.dto.ListaBitacoraRespuesta
import com.example.tutoriamovil2.red.dto.ListaCambiosFotoRespuesta
import com.example.tutoriamovil2.red.dto.ListaNoRealizadasRespuesta
import com.example.tutoriamovil2.red.dto.ListaPostulacionesRespuesta
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.RechazoPeticion
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del administrador (Bienestar).
 * Rutas y formas de respuesta tomadas de la API de Laravel.
 */
interface AdminApi {

    @GET("admin/resumen")
    suspend fun resumen(): Response<AdminResumenRespuesta>

    @GET("admin/postulaciones")
    suspend fun postulaciones(): Response<ListaPostulacionesRespuesta>

    @POST("admin/postulaciones/{id}/aprobar")
    suspend fun aprobarPostulacion(@Path("id") id: Long): Response<MensajeRespuesta>

    /** El motivo es obligatorio al rechazar una postulación. */
    @POST("admin/postulaciones/{id}/rechazar")
    suspend fun rechazarPostulacion(@Path("id") id: Long, @Body peticion: RechazoPeticion): Response<MensajeRespuesta>

    @GET("admin/fotos")
    suspend fun cambiosFoto(): Response<ListaCambiosFotoRespuesta>

    @POST("admin/fotos/{id}/aprobar")
    suspend fun aprobarFoto(@Path("id") id: Long): Response<MensajeRespuesta>

    @POST("admin/fotos/{id}/rechazar")
    suspend fun rechazarFoto(@Path("id") id: Long, @Body peticion: RechazoPeticion): Response<MensajeRespuesta>

    /** `tipo` va con los valores de la API (p. ej. CANCELADA_TUTOR); `revisado` es 0 o 1. */
    @GET("admin/no-realizadas")
    suspend fun noRealizadas(
        @Query("tipo") tipo: String? = null,
        @Query("revisado") revisado: Int? = null,
        @Query("page") pagina: Int? = null,
    ): Response<ListaNoRealizadasRespuesta>

    @GET("admin/bitacora")
    suspend fun bitacora(
        @Query("pendientes") pendientes: Int? = null,
        @Query("requiere_atencion") requiereAtencion: Int? = null,
        @Query("page") pagina: Int? = null,
    ): Response<ListaBitacoraRespuesta>

    @POST("admin/citaciones")
    suspend fun citar(@Body peticion: CitacionPeticion): Response<CitacionCreadaRespuesta>
}

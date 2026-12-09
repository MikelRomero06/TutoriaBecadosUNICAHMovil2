package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.ListaSugerenciasRespuesta
import com.example.tutoriamovil2.red.dto.SugerenciaPeticion
import com.example.tutoriamovil2.red.dto.SugerenciaRespuesta
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Buzón de sugerencias y quejas del estudiante y del tutor. */
interface SugerenciasApi {
    @GET("sugerencias")
    suspend fun sugerencias(@Query("page") pagina: Int = 1, @retrofit2.http.QueryMap filtros: Map<String, String> = emptyMap()): Response<ListaSugerenciasRespuesta>

    @POST("sugerencias")
    suspend fun enviar(@Body peticion: SugerenciaPeticion): Response<SugerenciaRespuesta>

    @GET("sugerencias/{id}")
    suspend fun sugerencia(@Path("id") id: Long): Response<SugerenciaRespuesta>
}

package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.DispositivoPeticion
import com.example.tutoriamovil2.red.dto.ListaCitacionesRespuesta
import com.example.tutoriamovil2.red.dto.ListaNotificacionesRespuesta
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.NoLeidasRespuesta
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificacionesApi {

    @GET("notificaciones")
    suspend fun notificaciones(@Query("page") pagina: Int = 1, @retrofit2.http.QueryMap filtros: Map<String, String> = emptyMap()): Response<ListaNotificacionesRespuesta>

    @GET("notificaciones/no-leidas")
    suspend fun noLeidas(): Response<NoLeidasRespuesta>

    @POST("notificaciones/leer-todas")
    suspend fun leerTodas(): Response<MensajeRespuesta>

    @GET("citaciones")
    suspend fun citaciones(@Query("page") pagina: Int = 1, @retrofit2.http.QueryMap filtros: Map<String, String> = emptyMap()): Response<ListaCitacionesRespuesta>

    @POST("dispositivos")
    suspend fun registrarDispositivo(@Body peticion: DispositivoPeticion): Response<Unit>

    @HTTP(method = "DELETE", path = "dispositivos", hasBody = true)
    suspend fun eliminarDispositivo(@Body peticion: DispositivoPeticion): Response<Unit>

    @POST("citaciones/{id}/enterado")
    suspend fun marcarEnterado(@Path("id") id: Long): Response<MensajeRespuesta>
}

package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.DispositivoPeticion
import com.example.tutoriamovil2.red.dto.ListaCitacionesRespuesta
import com.example.tutoriamovil2.red.dto.ListaNotificacionesRespuesta
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.Path

interface NotificacionesApi {

    @GET("notificaciones")
    suspend fun notificaciones(): Response<ListaNotificacionesRespuesta>

    @POST("notificaciones/leer-todas")
    suspend fun leerTodas(): Response<MensajeRespuesta>

    @GET("citaciones")
    suspend fun citaciones(): Response<ListaCitacionesRespuesta>

    @POST("dispositivos")
    suspend fun registrarDispositivo(@Body peticion: DispositivoPeticion): Response<Unit>

    @HTTP(method = "DELETE", path = "dispositivos", hasBody = true)
    suspend fun eliminarDispositivo(@Body peticion: DispositivoPeticion): Response<Unit>

    @POST("citaciones/{id}/enterado")
    suspend fun marcarEnterado(@Path("id") id: Long): Response<MensajeRespuesta>
}

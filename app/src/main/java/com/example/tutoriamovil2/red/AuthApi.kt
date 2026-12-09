package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.LoginPeticion
import com.example.tutoriamovil2.red.dto.LoginRespuesta
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.UsuarioRespuesta
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {
    @POST("auth/recuperar/enviar-codigo")
    suspend fun enviarRecuperacion(@Body datos: com.example.tutoriamovil2.red.dto.EnviarCodigoPeticion): Response<MensajeRespuesta>

    @POST("auth/recuperar/restablecer")
    suspend fun restablecer(@Body datos: com.example.tutoriamovil2.red.dto.RestablecerPasswordPeticion): Response<MensajeRespuesta>


    @POST("auth/login")
    suspend fun login(@Body peticion: LoginPeticion): Response<LoginRespuesta>

    @GET("auth/yo")
    suspend fun yo(): Response<UsuarioRespuesta>

    /** Público: versión vigente de la app y enlaces de descarga y ayuda. */
    @GET("app/version")
    suspend fun versionApp(): Response<com.example.tutoriamovil2.red.dto.VersionAppDto>

    @POST("auth/logout")
    suspend fun logout(): Response<MensajeRespuesta>
}

package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.UsuarioRespuesta
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap

interface CuentaApi {
    /** Manda un código al correo de la cuenta para confirmarlo (validación anual). */
    @POST("cuenta/correo/enviar-codigo")
    suspend fun enviarCodigoCorreo(): Response<com.example.tutoriamovil2.red.dto.MensajeRespuesta>

    /** Verifica el código; responde `{ message, usuario }`. */
    @POST("cuenta/correo/verificar")
    suspend fun verificarCorreo(@retrofit2.http.Body datos: com.example.tutoriamovil2.red.dto.VerificarCorreoPeticion): Response<com.example.tutoriamovil2.red.dto.VerificarCorreoRespuesta>


    /** Corrige los datos de una cuenta RECHAZADA y la manda otra vez a revisión. La foto es opcional. */
    @Multipart
    @POST("cuenta/reenviar-revision")
    suspend fun reenviarRevision(
        @PartMap campos: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part foto: MultipartBody.Part?,
    ): Response<UsuarioRespuesta>
}

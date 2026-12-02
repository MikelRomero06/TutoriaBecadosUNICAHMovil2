package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.CampusRespuesta
import com.example.tutoriamovil2.red.dto.CarrerasRespuesta
import com.example.tutoriamovil2.red.dto.CompletarRegistroRespuesta
import com.example.tutoriamovil2.red.dto.EnviarCodigoPeticion
import com.example.tutoriamovil2.red.dto.EnviarCodigoRespuesta
import com.example.tutoriamovil2.red.dto.VerificarCodigoPeticion
import com.example.tutoriamovil2.red.dto.VerificarCodigoRespuesta
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap

interface RegistroApi {

    @POST("auth/registro/enviar-codigo")
    suspend fun enviarCodigo(@Body peticion: EnviarCodigoPeticion): Response<EnviarCodigoRespuesta>

    @POST("auth/registro/verificar-codigo")
    suspend fun verificarCodigo(@Body peticion: VerificarCodigoPeticion): Response<VerificarCodigoRespuesta>

    /** Crea la cuenta (queda en revisión) con todos los datos y la foto obligatoria en un solo envío. */
    @Multipart
    @POST("auth/registro/completar")
    suspend fun completar(
        @PartMap campos: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part foto: MultipartBody.Part,
    ): Response<CompletarRegistroRespuesta>

    @GET("auth/registro/carreras")
    suspend fun carreras(): Response<CarrerasRespuesta>

    @GET("auth/registro/campus")
    suspend fun campus(): Response<CampusRespuesta>
}

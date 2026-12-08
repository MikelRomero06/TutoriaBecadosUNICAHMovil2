package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.SolicitudFotoRespuesta
import com.example.tutoriamovil2.red.dto.SubirFotoRespuesta
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

// Foto de perfil. La primera foto se aplica directo; los cambios después quedan pendientes de aprobación.
interface PerfilApi {
    @retrofit2.http.HTTP(method = "DELETE", path = "perfil", hasBody = true)
    suspend fun desactivar(@retrofit2.http.Body datos: DesactivarCuentaPeticion): Response<com.example.tutoriamovil2.red.dto.MensajeRespuesta>

    // Estudiante y tutor: solo cambia el teléfono (nombre y carrera van iguales). Admin: nombre y teléfono.
    @retrofit2.http.PUT("perfil")
    suspend fun actualizar(@retrofit2.http.Body datos: com.example.tutoriamovil2.red.dto.ActualizarPerfilPeticion): Response<com.example.tutoriamovil2.red.dto.ActualizarPerfilRespuesta>

    @retrofit2.http.PUT("perfil/password")
    suspend fun password(@retrofit2.http.Body datos: com.example.tutoriamovil2.red.dto.PasswordPeticion): Response<com.example.tutoriamovil2.red.dto.MensajeRespuesta>

    @GET("perfil/ediciones")
    suspend fun ediciones(): Response<com.example.tutoriamovil2.red.dto.MisEdicionesRespuesta>

    @POST("perfil/ediciones")
    suspend fun solicitarEdicion(@retrofit2.http.Body datos: com.example.tutoriamovil2.red.dto.EdicionPerfilPeticion): Response<com.example.tutoriamovil2.red.dto.EdicionPerfilRespuesta>


    @Multipart
    @POST("perfil/foto")
    suspend fun subirFoto(@Part foto: MultipartBody.Part): Response<SubirFotoRespuesta>

    @GET("perfil/foto/solicitud")
    suspend fun solicitudFoto(): Response<SolicitudFotoRespuesta>
}

data class DesactivarCuentaPeticion(val password: String)

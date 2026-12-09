package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.red.dto.AdminResumenRespuesta
import com.example.tutoriamovil2.red.dto.CitacionCreadaRespuesta
import com.example.tutoriamovil2.red.dto.CitacionPeticion
import com.example.tutoriamovil2.red.dto.ListaBitacoraRespuesta
import com.example.tutoriamovil2.red.dto.ListaEdicionesAdminRespuesta
import com.example.tutoriamovil2.red.dto.ListaEvaluacionesRespuesta
import com.example.tutoriamovil2.red.dto.EdicionPerfilRespuesta
import com.example.tutoriamovil2.red.dto.ListaCambiosFotoRespuesta
import com.example.tutoriamovil2.red.dto.ListaNoRealizadasRespuesta
import com.example.tutoriamovil2.red.dto.ListaPostulacionesRespuesta
import com.example.tutoriamovil2.red.dto.ListaSugerenciasRespuesta
import com.example.tutoriamovil2.red.dto.ListaUsuariosAdminRespuesta
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.RechazoPeticion
import com.example.tutoriamovil2.red.dto.RespuestaSugerenciaPeticion
import com.example.tutoriamovil2.red.dto.SugerenciaRespuesta
import com.example.tutoriamovil2.red.dto.UsuarioCompletadasRespuesta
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
    @GET("admin/programa")
    suspend fun programa(@Query("facultad") facultad: String? = null): Response<com.example.tutoriamovil2.red.dto.ProgramaContadoresRespuesta>

    @GET("admin/cuentas")
    suspend fun cuentas(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<com.example.tutoriamovil2.red.dto.ListaUsuariosRespuesta>

    @POST("admin/cuentas/{id}/aprobar")
    suspend fun aprobarCuenta(@Path("id") id: Long): Response<com.example.tutoriamovil2.red.dto.UsuarioDataRespuesta>

    @POST("admin/cuentas/{id}/rechazar")
    suspend fun rechazarCuenta(@Path("id") id: Long, @Body datos: com.example.tutoriamovil2.red.dto.RechazoCuentaPeticion): Response<com.example.tutoriamovil2.red.dto.UsuarioDataRespuesta>

    @GET("admin/validadores")
    suspend fun validadores(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<com.example.tutoriamovil2.red.dto.ListaUsuariosRespuesta>

    @GET("admin/admins")
    suspend fun administradores(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<com.example.tutoriamovil2.red.dto.ListaUsuariosRespuesta>

    @POST("admin/validadores")
    suspend fun crearValidador(@Body datos: com.example.tutoriamovil2.red.dto.CrearPersonalPeticion): Response<com.example.tutoriamovil2.red.dto.UsuarioRespuesta>

    @POST("admin/admins")
    suspend fun crearAdministrador(@Body datos: com.example.tutoriamovil2.red.dto.CrearPersonalPeticion): Response<com.example.tutoriamovil2.red.dto.UsuarioRespuesta>

    @retrofit2.http.DELETE("admin/validadores/{id}")
    suspend fun desactivarValidador(@Path("id") id: Long): Response<MensajeRespuesta>

    @POST("admin/validadores/{id}/activar")
    suspend fun activarValidador(@Path("id") id: Long): Response<MensajeRespuesta>

    @retrofit2.http.DELETE("admin/admins/{id}")
    suspend fun desactivarAdministrador(@Path("id") id: Long): Response<MensajeRespuesta>

    @POST("admin/administradores/{id}/principal")
    suspend fun cambiarPrincipal(@Path("id") id: Long, @Body datos: com.example.tutoriamovil2.red.dto.PrincipalPeticion): Response<MensajeRespuesta>

    @POST("admin/admins/{id}/activar")
    suspend fun activarAdministrador(@Path("id") id: Long): Response<MensajeRespuesta>

    @POST("admin/validadores/{id}/restablecer-clave")
    suspend fun restablecerClave(@Path("id") id: Long, @Body datos: com.example.tutoriamovil2.red.dto.RestablecerClavePeticion): Response<MensajeRespuesta>

    @GET("admin/campus")
    suspend fun campus(): Response<com.example.tutoriamovil2.red.dto.CampusRespuesta>

    /** Campus con todos sus datos y los inactivos (solo admin principal). */
    @GET("admin/campus")
    suspend fun campusAdmin(@Query("buscar") buscar: String? = null): Response<com.example.tutoriamovil2.red.dto.ListaCampusAdminRespuesta>

    @POST("admin/campus")
    suspend fun crearCampus(@Body datos: com.example.tutoriamovil2.red.dto.CampusPeticion): Response<com.example.tutoriamovil2.red.dto.CampusAdminRespuesta>

    @retrofit2.http.PUT("admin/campus/{id}")
    suspend fun actualizarCampus(@Path("id") id: Long, @Body datos: com.example.tutoriamovil2.red.dto.CampusPeticion): Response<com.example.tutoriamovil2.red.dto.CampusAdminRespuesta>

    /** Archivo de un reporte (`formato` csv o pdf) con los mismos filtros del listado. */
    @retrofit2.http.Streaming
    @GET("admin/reportes/{tipo}")
    suspend fun reporte(@Path("tipo") tipo: String, @retrofit2.http.QueryMap filtros: Map<String, String>): Response<okhttp3.ResponseBody>


    @GET("admin/resumen")
    suspend fun resumen(@Query("facultad") facultad: String? = null): Response<AdminResumenRespuesta>

    @GET("admin/usuarios")
    suspend fun usuarios(@Query("tipo") tipo: String, @Query("buscar") buscar: String? = null, @Query("page") pagina: Int = 1): Response<ListaUsuariosAdminRespuesta>

    @GET("admin/usuarios/{id}/tutorias-completadas")
    suspend fun tutoriasCompletadas(@Path("id") id: Long): Response<UsuarioCompletadasRespuesta>

    @GET("admin/postulaciones")
    suspend fun postulaciones(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<ListaPostulacionesRespuesta>

    @POST("admin/postulaciones/{id}/aprobar")
    suspend fun aprobarPostulacion(@Path("id") id: Long): Response<MensajeRespuesta>

    /** El motivo es obligatorio al rechazar una postulación. */
    @POST("admin/postulaciones/{id}/rechazar")
    suspend fun rechazarPostulacion(@Path("id") id: Long, @Body peticion: RechazoPeticion): Response<MensajeRespuesta>

    @GET("admin/fotos")
    suspend fun cambiosFoto(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<ListaCambiosFotoRespuesta>

    @POST("admin/fotos/{id}/aprobar")
    suspend fun aprobarFoto(@Path("id") id: Long): Response<com.example.tutoriamovil2.red.dto.CambioFotoRespuesta>

    @POST("admin/fotos/{id}/rechazar")
    suspend fun rechazarFoto(@Path("id") id: Long, @Body peticion: RechazoPeticion): Response<com.example.tutoriamovil2.red.dto.CambioFotoRespuesta>

    /** `tipo` va con los valores de la API (p. ej. CANCELADA_TUTOR); `revisado` es 0 o 1. */
    @GET("admin/no-realizadas")
    suspend fun noRealizadas(
        @Query("tipo") tipo: String? = null,
        @Query("revisado") revisado: Int? = null,
        @Query("page") pagina: Int? = null,
        @Query("buscar") buscar: String? = null,
        @Query("orden") orden: String? = null,
        @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap(),
    ): Response<ListaNoRealizadasRespuesta>

    /** Cierra el caso; si ya estaba revisado, responde igual con el caso. */
    @POST("admin/no-realizadas/{id}/revisar")
    suspend fun revisarNoRealizada(@Path("id") id: Long): Response<com.example.tutoriamovil2.red.dto.NoRealizadaRespuesta>

    @GET("admin/bitacora")
    suspend fun bitacora(
        @Query("pendientes") pendientes: Int? = null,
        @Query("requiere_atencion") requiereAtencion: Int? = null,
        @Query("page") pagina: Int? = null,
        @Query("buscar") buscar: String? = null,
        @Query("orden") orden: String? = null,
        @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap(),
    ): Response<ListaBitacoraRespuesta>

    @POST("admin/citaciones")
    suspend fun citar(@Body peticion: CitacionPeticion): Response<CitacionCreadaRespuesta>

    @GET("admin/ediciones-perfil")
    suspend fun edicionesPerfil(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<ListaEdicionesAdminRespuesta>

    @POST("admin/ediciones-perfil/{id}/aprobar")
    suspend fun aprobarEdicionPerfil(@Path("id") id: Long): Response<EdicionPerfilRespuesta>

    @POST("admin/ediciones-perfil/{id}/rechazar")
    suspend fun rechazarEdicionPerfil(@Path("id") id: Long, @Body peticion: RechazoPeticion): Response<EdicionPerfilRespuesta>

    @GET("admin/evaluaciones")
    suspend fun evaluaciones(@Query("page") pagina: Int = 1, @Query("buscar") buscar: String? = null, @Query("orden") orden: String? = null, @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap()): Response<ListaEvaluacionesRespuesta>

    /** `estado`: ABIERTA, EN_REVISION o CERRADA; `tipo`: SUGERENCIA o QUEJA. */
    @GET("admin/sugerencias")
    suspend fun sugerencias(
        @Query("estado") estado: String? = null,
        @Query("tipo") tipo: String? = null,
        @Query("page") pagina: Int = 1,
        @Query("buscar") buscar: String? = null,
        @Query("orden") orden: String? = null,
        @retrofit2.http.QueryMap fechas: Map<String, String> = emptyMap(),
    ): Response<ListaSugerenciasRespuesta>

    @POST("admin/sugerencias/{id}/tomar")
    suspend fun tomarSugerencia(@Path("id") id: Long): Response<SugerenciaRespuesta>

    @POST("admin/sugerencias/{id}/responder")
    suspend fun responderSugerencia(@Path("id") id: Long, @Body peticion: RespuestaSugerenciaPeticion): Response<SugerenciaRespuesta>
}

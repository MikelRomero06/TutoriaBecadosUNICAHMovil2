package com.example.tutoriamovil2.data

import android.util.Log
import com.example.tutoriamovil2.red.EventosSesion
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.ErrorValidacionDto
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private val gson = Gson()

/** Textos por defecto cuando el servidor no manda `message`. Un solo lugar para todos los errores de la API. */
object MensajesApi {
    const val SIN_CONTENIDO = "El servidor respondió sin contenido."
    const val SIN_CONEXION = "No se pudo conectar con el servidor."
    const val SIN_INTERNET = "No hay conexión a internet."
    const val TIEMPO_AGOTADO = "La conexión tardó demasiado. Intente de nuevo."
    const val INESPERADO = "Ocurrió un error inesperado."
    const val VALIDACION = "Revise los datos ingresados."
    const val SESION_VENCIDA = "Su sesión venció. Inicie sesión de nuevo."
    const val PROHIBIDO = "No tiene permiso para hacer esto."
    const val NO_ENCONTRADO = "No encontramos lo que buscaba."
    const val CONFLICTO = "Los datos cambiaron mientras los veía. Actualice e intente de nuevo."
    const val DEMASIADAS_PETICIONES = "Demasiados intentos. Espere un momento y vuelva a probar."
    const val SERVIDOR = "El servidor tuvo un problema. Intente más tarde."
    const val CUENTA_EN_REVISION = "Su cuenta todavía está en revisión."

    /** Mensaje por código HTTP cuando la respuesta de error no trae uno propio. */
    fun porCodigo(codigo: Int): String = when (codigo) {
        403 -> PROHIBIDO
        404 -> NO_ENCONTRADO
        409 -> CONFLICTO
        422 -> VALIDACION
        429 -> DEMASIADAS_PETICIONES
        in 500..599 -> SERVIDOR
        else -> "Error del servidor ($codigo)."
    }
}

/**
 * Ejecuta una llamada a la API y la traduce a [Resultado], quedándose con lo que devuelve [extraer].
 *
 * Mapeo uniforme:
 * - 2xx → [Resultado.Exito]
 * - 401 → [Resultado.NoAutorizado]
 * - 422 → [Resultado.ErrorValidacion] (mensaje + errores por campo)
 * - 409 → [Resultado.ErrorApi] con `esConflicto` (p. ej. bloque ya reservado)
 * - 403 con `codigo` CUENTA_PENDIENTE/CUENTA_RECHAZADA → [Resultado.ErrorApi] con `cuentaEnRevision` y aviso a [EventosSesion]
 * - 403, 404, 429, 5xx y demás → [Resultado.ErrorApi] con el mensaje del servidor o el de [MensajesApi]
 * - sin red / timeout → [Resultado.ErrorRed]
 */
suspend fun <T, R> llamarApi(
    bloque: suspend () -> Response<T>,
    emitirEventosSesion: Boolean = true,
    extraer: (T) -> R,
): Resultado<R> {
    return try {
        val respuesta = bloque()
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && cuerpo != null -> Resultado.Exito(extraer(cuerpo))
            respuesta.isSuccessful -> Resultado.ErrorApi(respuesta.code(), MensajesApi.SIN_CONTENIDO)
            else -> traducirError(respuesta.code(), respuesta.errorBody()?.string()).also {
                if (emitirEventosSesion) avisarEventos(it)
            }
        }
    } catch (e: CancellationException) {
        throw e // no tragarse la cancelación de la corrutina (p. ej. al salir de la pantalla)
    } catch (_: SocketTimeoutException) {
        Resultado.ErrorRed(MensajesApi.TIEMPO_AGOTADO)
    } catch (_: UnknownHostException) {
        Resultado.ErrorRed(MensajesApi.SIN_INTERNET)
    } catch (_: IOException) {
        Resultado.ErrorRed(MensajesApi.SIN_CONEXION)
    } catch (e: Exception) {
        Log.e("LlamadaApi", "Fallo inesperado al consultar la API", e)
        Resultado.ErrorApi(0, MensajesApi.INESPERADO)
    }
}

/** Traduce llamadas cuyo endpoint devuelve 204 y por eso no tiene un cuerpo JSON. */
suspend fun llamarApiVacio(bloque: suspend () -> Response<Unit>): Resultado<Unit> {
    return try {
        val respuesta = bloque()
        if (respuesta.isSuccessful) return Resultado.Exito(Unit)
        traducirError(respuesta.code(), respuesta.errorBody()?.string()).also { avisarEventos(it) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: SocketTimeoutException) {
        Resultado.ErrorRed(MensajesApi.TIEMPO_AGOTADO)
    } catch (_: UnknownHostException) {
        Resultado.ErrorRed(MensajesApi.SIN_INTERNET)
    } catch (_: IOException) {
        Resultado.ErrorRed(MensajesApi.SIN_CONEXION)
    } catch (e: Exception) {
        Log.e("LlamadaApi", "Fallo inesperado al consultar la API", e)
        Resultado.ErrorApi(0, MensajesApi.INESPERADO)
    }
}

/** Códigos de error (`codigo`) que manda la API junto al mensaje. */
object CodigosApi {
    const val CUENTA_PENDIENTE = "CUENTA_PENDIENTE"
    const val CUENTA_RECHAZADA = "CUENTA_RECHAZADA"
    const val CUENTA_SUSPENDIDA = "CUENTA_SUSPENDIDA"
    const val CORREO_NO_ENVIADO = "CORREO_NO_ENVIADO"
    const val CORREO_VENCIDO = "CORREO_VENCIDO"
}

/** Convierte una respuesta de error (código HTTP y cuerpo) en el [Resultado] que corresponde. Sin efectos. */
fun traducirError(codigoHttp: Int, cuerpo: String?): Resultado<Nothing> {
    if (codigoHttp == 401) return Resultado.NoAutorizado
    val error = leerError(cuerpo)
    val mensaje = error?.message?.takeIf { it.isNotBlank() } ?: MensajesApi.porCodigo(codigoHttp)
    return when {
        codigoHttp == 422 -> Resultado.ErrorValidacion(mensaje, error?.errors ?: emptyMap())
        codigoHttp == 403 && error?.codigo in setOf(CodigosApi.CUENTA_PENDIENTE, CodigosApi.CUENTA_RECHAZADA) ->
            Resultado.ErrorApi(codigoHttp, mensaje, cuentaEnRevision = true, codigoApi = error?.codigo)
        else -> Resultado.ErrorApi(codigoHttp, mensaje, codigoApi = error?.codigo)
    }
}

/** Avisa a la pantalla activa de los errores que sacan al usuario de lo que hacía. */
private fun avisarEventos(resultado: Resultado<*>) {
    val error = resultado as? Resultado.ErrorApi ?: return
    when {
        error.cuentaEnRevision -> EventosSesion.cuentaEnRevision()
        error.codigo == 403 && error.codigoApi == CodigosApi.CUENTA_SUSPENDIDA -> {
            com.example.tutoriamovil2.red.SesionStore.borrar()
            EventosSesion.suspender(error.mensaje)
        }
        error.codigo == 403 && error.codigoApi == CodigosApi.CORREO_VENCIDO -> EventosSesion.correoVencido()
    }
}

/** Mensaje listo para mostrar de cualquier resultado con error. */
fun Resultado<*>.mensajeError(): String = when (this) {
    is Resultado.ErrorApi -> mensaje
    is Resultado.ErrorRed -> mensaje
    is Resultado.ErrorValidacion -> mensaje
    Resultado.NoAutorizado -> MensajesApi.SESION_VENCIDA
    is Resultado.Exito -> ""
}

fun leerError(cuerpo: String?): ErrorValidacionDto? {
    if (cuerpo.isNullOrBlank()) return null
    return try {
        gson.fromJson(cuerpo, ErrorValidacionDto::class.java)
    } catch (_: Exception) {
        null
    }
}

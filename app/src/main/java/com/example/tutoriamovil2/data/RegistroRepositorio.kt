package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.RegistroApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CampusRespuesta
import com.example.tutoriamovil2.red.dto.CarrerasRespuesta
import com.example.tutoriamovil2.red.dto.CompletarRegistroPeticion
import com.example.tutoriamovil2.red.dto.CompletarRegistroRespuesta
import com.example.tutoriamovil2.red.dto.EnviarCodigoPeticion
import com.example.tutoriamovil2.red.dto.EnviarCodigoRespuesta
import com.example.tutoriamovil2.red.dto.ErrorValidacionDto
import com.example.tutoriamovil2.red.dto.VerificarCodigoPeticion
import com.example.tutoriamovil2.red.dto.VerificarCodigoRespuesta
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException

/** Envuelve el registro por código y traduce las respuestas a [Resultado]. */
class RegistroRepositorio(private val api: RegistroApi) {

    private val gson = Gson()

    suspend fun enviarCodigo(correo: String): Resultado<EnviarCodigoRespuesta> =
        ejecutar { api.enviarCodigo(EnviarCodigoPeticion(correo)) }

    suspend fun verificarCodigo(correo: String, codigo: String): Resultado<VerificarCodigoRespuesta> =
        ejecutar { api.verificarCodigo(VerificarCodigoPeticion(correo, codigo)) }

    /** Crea la cuenta: datos + foto en un solo `multipart/form-data`. */
    suspend fun completar(
        peticion: CompletarRegistroPeticion,
        foto: FotoElegida,
    ): Resultado<CompletarRegistroRespuesta> {
        val campos = mapOf(
            "registro_token" to peticion.registroToken,
            "name" to peticion.name,
            "carrera_id" to peticion.carreraId.toString(),
            "campus_id" to peticion.campusId.toString(),
            "numero_cuenta" to peticion.numeroCuenta,
            "telefono" to peticion.telefono,
            "password" to peticion.password,
            "password_confirmation" to peticion.passwordConfirmation,
            "device_name" to peticion.deviceName,
        ).mapValues { parteTexto(it.value) }
        return ejecutar { api.completar(campos, parteFoto(foto)) }
    }

    suspend fun carreras(): Resultado<CarrerasRespuesta> =
        ejecutar { api.carreras() }

    suspend fun campus(): Resultado<CampusRespuesta> =
        ejecutar { api.campus() }

    private suspend fun <T> ejecutar(bloque: suspend () -> Response<T>): Resultado<T> {
        return try {
            val respuesta = bloque()
            if (respuesta.isSuccessful) {
                val cuerpo = respuesta.body()
                if (cuerpo != null) {
                    Resultado.Exito(cuerpo)
                } else {
                    Resultado.ErrorApi(respuesta.code(), "El servidor respondió sin contenido.")
                }
            } else {
                mapearError(respuesta.code(), respuesta.errorBody()?.string())
            }
        } catch (_: IOException) {
            Resultado.ErrorRed("No se pudo conectar con el servidor.")
        } catch (_: Exception) {
            Resultado.ErrorApi(0, "Ocurrió un error inesperado.")
        }
    }

    private fun mapearError(codigo: Int, cuerpo: String?): Resultado<Nothing> {
        return when (codigo) {
            401 -> Resultado.NoAutorizado
            422 -> {
                val error = parsear(cuerpo)
                Resultado.ErrorValidacion(
                    mensaje = error?.message ?: "Revise los datos ingresados.",
                    errores = error?.errors ?: emptyMap(),
                )
            }
            else -> Resultado.ErrorApi(
                codigo,
                parsear(cuerpo)?.message ?: "Error del servidor ($codigo).",
                codigoApi = parsear(cuerpo)?.codigo,
            )
        }
    }

    private fun parsear(cuerpo: String?): ErrorValidacionDto? {
        if (cuerpo.isNullOrBlank()) return null
        return try {
            gson.fromJson(cuerpo, ErrorValidacionDto::class.java)
        } catch (_: Exception) {
            null
        }
    }
}

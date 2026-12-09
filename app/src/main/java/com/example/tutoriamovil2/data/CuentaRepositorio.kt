package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.VerificarCorreoPeticion
import com.example.tutoriamovil2.red.dto.VerificarCorreoRespuesta
import com.example.tutoriamovil2.red.CuentaApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.UsuarioRespuesta

/** Cuenta en revisión: reenvío de los datos corregidos cuando Bienestar la rechazó. */
class CuentaRepositorio(private val api: CuentaApi) {
    suspend fun enviarCodigoCorreo(): Resultado<MensajeRespuesta> =
        llamarApi({ api.enviarCodigoCorreo() }) { it }

    suspend fun verificarCorreo(codigo: String): Resultado<VerificarCorreoRespuesta> =
        llamarApi({ api.verificarCorreo(VerificarCorreoPeticion(codigo)) }) { it }


    suspend fun reenviarRevision(
        campusId: Long,
        numeroCuenta: String,
        foto: FotoElegida?,
    ): Resultado<UsuarioRespuesta> {
        val campos = mapOf(
            "campus_id" to parteTexto(campusId.toString()),
            "numero_cuenta" to parteTexto(numeroCuenta),
        )
        return llamarApi({ api.reenviarRevision(campos, foto?.let { parteFoto(it) }) }) { it }
    }
}

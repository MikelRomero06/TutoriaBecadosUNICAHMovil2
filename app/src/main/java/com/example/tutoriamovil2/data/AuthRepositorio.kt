package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.dto.VersionAppDto
import com.example.tutoriamovil2.red.AuthApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.LoginPeticion
import com.example.tutoriamovil2.red.dto.LoginRespuesta
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.UsuarioRespuesta

/** Envuelve las llamadas de autenticación y traduce las respuestas a [Resultado]. */
class AuthRepositorio(private val api: AuthApi) {


    suspend fun login(email: String, password: String, dispositivo: String): Resultado<LoginRespuesta> =
        llamarApi({ api.login(LoginPeticion(email, password, dispositivo)) }, emitirEventosSesion = false) { it }

    suspend fun yo(): Resultado<UsuarioRespuesta> =
        llamarApi({ api.yo() }) { it }

    suspend fun versionApp(): Resultado<VersionAppDto> =
        llamarApi({ api.versionApp() }, emitirEventosSesion = false) { it }

    suspend fun logout(): Resultado<MensajeRespuesta> =
        llamarApi({ api.logout() }) { it }

}

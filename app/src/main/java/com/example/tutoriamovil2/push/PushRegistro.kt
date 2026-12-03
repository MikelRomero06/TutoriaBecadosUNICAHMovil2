package com.example.tutoriamovil2.push

import android.content.Context
import com.example.tutoriamovil2.data.InicioRepositorio
import com.example.tutoriamovil2.red.ApiCliente
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Registra el token de FCM en el servidor tras el login y lo da de baja al cerrar sesión. */
object PushRegistro {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** `FirebaseApp` solo existe si `app/google-services.json` estaba presente al compilar. */
    private fun firebaseListo(context: Context) = FirebaseApp.getApps(context).isNotEmpty()

    /** Pide el token actual y lo registra. No hace nada si Firebase no está configurado o no hay sesión. */
    fun registrar(context: Context) {
        val app = context.applicationContext
        if (!firebaseListo(app)) return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token -> enviar(app, token) }
    }

    /** FCM entregó un token nuevo (el servicio lo recibe aunque la app esté cerrada). */
    fun alNuevoToken(context: Context, token: String) = enviar(context.applicationContext, token)

    private fun enviar(app: Context, token: String) {
        SesionStore.cargar(app)
        if (!SesionStore.hayToken() || SesionStore.destino() !in setOf("estudiante", "tutor")) return
        alcance.launch {
            val res = InicioRepositorio(ApiCliente.notificaciones(app)).registrarDispositivo(token)
            if (res is Resultado.Exito) SesionStore.guardarTokenPush(token)
        }
    }

    /** Se llama ANTES de `auth/logout`: después, el token de sesión ya no sirve para borrar el dispositivo. */
    suspend fun desregistrar(context: Context) {
        val app = context.applicationContext
        SesionStore.cargar(app)
        if (SesionStore.destino() !in setOf("estudiante", "tutor")) return
        val token = SesionStore.tokenPush() ?: return
        InicioRepositorio(ApiCliente.notificaciones(app)).eliminarDispositivo(token)
        SesionStore.borrarTokenPush()
    }
}

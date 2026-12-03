package com.example.tutoriamovil2.push

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import com.example.tutoriamovil2.Login.Login
import com.example.tutoriamovil2.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Recibe el token (`onNewToken`) y los mensajes (`onMessageReceived`).
 * Con la app cerrada o en segundo plano y un mensaje con `notification`, FCM la muestra solo y su
 * toque abre `PantallaPresentacion` (ver `PushNavegacion`); aquí se arma la notificación cuando
 * la app está abierta o el mensaje trae solo `data`.
 */
class NotificacionesPushService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        PushRegistro.alNuevoToken(this, token)
    }

    override fun onMessageReceived(mensaje: RemoteMessage) {
        EventosPush.avisar()

        val datos = mensaje.data
        val titulo = mensaje.notification?.title ?: datos["titulo"] ?: getString(R.string.app_name)
        val cuerpo = mensaje.notification?.body ?: datos["mensaje"] ?: datos["cuerpo"].orEmpty()
        mostrar(titulo, cuerpo, datos)
    }

    private fun mostrar(titulo: String, cuerpo: String, datos: Map<String, String>) {
        val sinPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (sinPermiso) return

        crearCanalAvisos(this)
        val extras = bundleOf(*datos.map { it.key to it.value }.toTypedArray())
        val intent = PushNavegacion.intentPara(this, extras) ?: Intent(this, Login::class.java)

        val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        val pendiente = PendingIntent.getActivity(
            this, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacion = NotificationCompat.Builder(this, CANAL_AVISOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(ContextCompat.getColor(this, R.color.primary))
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setAutoCancel(true)
            .setContentIntent(pendiente)
            .build()
        getSystemService(NotificationManager::class.java).notify(id, notificacion)
    }
}

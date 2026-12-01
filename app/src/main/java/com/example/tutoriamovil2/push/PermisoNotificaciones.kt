package com.example.tutoriamovil2.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.red.SesionStore

/** Debe coincidir con `default_notification_channel_id` del manifiesto. */
const val CANAL_AVISOS = "avisos"

fun crearCanalAvisos(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val canal = NotificationChannel(
        CANAL_AVISOS,
        context.getString(R.string.push_canal_nombre),
        NotificationManager.IMPORTANCE_HIGH,
    ).apply { description = context.getString(R.string.push_canal_descripcion) }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
}

/**
 * Se llama en `onCreate` de cada Activity de rol: guarda el destino del rol, crea el canal,
 * registra el token de FCM y pide el permiso POST_NOTIFICATIONS (Android 13+).
 */
fun AppCompatActivity.prepararNotificaciones(destino: String) {
    SesionStore.cargar(this)
    SesionStore.guardarDestino(destino)
    crearCanalAvisos(this)
    PushRegistro.registrar(this)

    val sinPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    if (sinPermiso) {
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
            .launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

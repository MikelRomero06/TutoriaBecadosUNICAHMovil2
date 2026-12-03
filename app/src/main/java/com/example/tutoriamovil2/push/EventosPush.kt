package com.example.tutoriamovil2.push

import android.os.Handler
import android.os.Looper

/** Avisa a la pantalla visible que llegó un push (mismo patrón que `EventosSesion`). */
object EventosPush {

    @Volatile
    var alLlegar: (() -> Unit)? = null

    /** FCM entrega los mensajes en un hilo de fondo: se pasa al hilo principal. */
    fun avisar() {
        Handler(Looper.getMainLooper()).post { alLlegar?.invoke() }
    }
}

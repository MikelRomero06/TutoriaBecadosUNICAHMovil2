package com.example.tutoriamovil2.red

/**
 * Punto único para avisar que la sesión caducó (un 401 del servidor). La Activity
 * que corresponda registra su reacción (volver al login) en [alCaducar].
 *
 * También avisa cuando el servidor rechaza una llamada porque la cuenta sigue en revisión
 * (403 con `estado_cuenta`): la Activity la lleva a la pantalla de estado de la cuenta.
 */
object EventosSesion {
    @Volatile
    var alCaducar: (() -> Unit)? = null

    @Volatile
    var alCuentaEnRevision: (() -> Unit)? = null

    fun caducar() {
        alCaducar?.invoke()
    }

    fun cuentaEnRevision() {
        alCuentaEnRevision?.invoke()
    }
}

package com.example.tutoriamovil2.red

/**
 * Punto único para avisar que la sesión caducó (un 401 del servidor). La Activity
 * que corresponda registra su reacción (volver al login) en [alCaducar].
 *
 * También avisa cuando el servidor rechaza una llamada porque la cuenta sigue en revisión
 * (403 con `codigo`): la Activity la lleva a la pantalla de estado de la cuenta.
 */
object EventosSesion {
    @Volatile
    var alCaducar: (() -> Unit)? = null

    @Volatile
    var alCuentaEnRevision: (() -> Unit)? = null

    /** Pasó la vigencia anual del correo (403 CORREO_VENCIDO): la Activity lleva a "Confirme su correo". */
    @Volatile
    var alCorreoVencido: (() -> Unit)? = null

    @Volatile
    var mensajeSalida: String? = null
        private set

    fun suspender(mensaje: String) {
        mensajeSalida = mensaje
        caducar()
    }

    fun consumirMensaje(): String? = mensajeSalida.also { mensajeSalida = null }

    fun caducar() {
        alCaducar?.invoke()
    }

    fun correoVencido() {
        alCorreoVencido?.invoke()
    }

    fun cuentaEnRevision() {
        alCuentaEnRevision?.invoke()
    }
}

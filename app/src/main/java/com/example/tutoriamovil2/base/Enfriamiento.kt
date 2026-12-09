package com.example.tutoriamovil2.base

/** Espera entre dos envíos del código por correo. */
object Enfriamiento {
    const val SEGUNDOS_REENVIO = 60

    /** Segundos que faltan para poder reenviar; 0 si ya se puede (o si nunca se envió). */
    fun segundosRestantes(ultimoEnvioMs: Long, ahoraMs: Long, total: Int = SEGUNDOS_REENVIO): Int {
        if (ultimoEnvioMs <= 0L) return 0
        val transcurridos = ((ahoraMs - ultimoEnvioMs).coerceAtLeast(0L) / 1000L).toInt()
        return (total - transcurridos).coerceIn(0, total)
    }
}

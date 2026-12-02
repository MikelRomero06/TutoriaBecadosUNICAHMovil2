package com.example.tutoriamovil2.Login

/** Reglas del número de cuenta que comparten el registro y el reenvío a revisión. */
object ReglasCuenta {

    const val DIGITOS_NUMERO_CUENTA = 13

    /** Deja solo los dígitos (quita espacios o guiones que se hayan pegado). */
    fun soloDigitos(texto: String): String = texto.filter { it.isDigit() }

    fun numeroCuentaValido(texto: String): Boolean =
        soloDigitos(texto).length == DIGITOS_NUMERO_CUENTA
}

package com.example.tutoriamovil2.graficas

/** Colores de las gráficas: los mismos que usa la web para estados y categorías. */
object Paleta {
    private const val GRIS = 0xFF64748B.toInt()

    private val porEstado = mapOf(
        "COMPLETADA" to 0xFF168A65.toInt(),
        "CONFIRMADA" to 0xFF0879B9.toInt(),
        "SIN_CONFIRMAR" to 0xFFB66A08.toInt(),
        "CANCELADA_TUTOR" to 0xFFBD3F62.toInt(),
        "CANCELADA_ESTUDIANTE" to 0xFFE07A93.toInt(),
        "NO_ASISTIO_TUTOR" to 0xFF6755B6.toInt(),
        "NO_ASISTIO_ESTUDIANTE" to GRIS,
    )

    private val etiquetas = mapOf(
        "COMPLETADA" to "Completada",
        "CONFIRMADA" to "Confirmada",
        "SIN_CONFIRMAR" to "Sin confirmar",
        "CANCELADA_TUTOR" to "Cancelada por el tutor",
        "CANCELADA_ESTUDIANTE" to "Cancelada por el estudiante",
        "NO_ASISTIO_TUTOR" to "No asistió el tutor",
        "NO_ASISTIO_ESTUDIANTE" to "No asistió el estudiante",
    )

    /** Categorías (carreras, materias, meses), en orden. Si hay más, se repiten. */
    val categorias: IntArray = intArrayOf(
        0xFF0879B9.toInt(), 0xFF168A65.toInt(), 0xFFB66A08.toInt(), 0xFF6755B6.toInt(),
        0xFFBD3F62.toInt(), 0xFF335DA8.toInt(), 0xFF517A31.toInt(), 0xFF0E9AA7.toInt(),
        0xFFC2410C.toInt(), 0xFF7C3AED.toInt(),
    )

    fun colorEstado(estado: String?): Int = porEstado[estado?.trim()?.uppercase()] ?: GRIS

    fun colorCategoria(indice: Int): Int = categorias[Math.floorMod(indice, categorias.size)]

    /** "NO_ASISTIO_TUTOR" -> "No asistió el tutor"; un valor desconocido se deja legible. */
    fun etiquetaEstado(estado: String?): String {
        val clave = estado?.trim()?.uppercase().orEmpty()
        return etiquetas[clave]
            ?: clave.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Sin dato" }
    }
}

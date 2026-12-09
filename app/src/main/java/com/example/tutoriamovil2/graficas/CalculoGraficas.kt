package com.example.tutoriamovil2.graficas

/** Un valor de una gráfica: nombre, cantidad y color ya resuelto. */
data class PuntoGrafica(val nombre: String, val valor: Double, val color: Int) {
    constructor(nombre: String, valor: Int, color: Int) : this(nombre, valor.toDouble(), color)
}

/** Tramo de una dona: dónde empieza y cuántos grados abarca. */
data class ArcoDona(val inicio: Float, val barrido: Float, val porcentaje: Float)

/** Cuentas de las gráficas, sin tocar nada de Android para poder probarlas. */
object CalculoGraficas {
    /** Los valores negativos o vacíos no cuentan. */
    fun total(puntos: List<PuntoGrafica>): Double = puntos.sumOf { it.valor.coerceAtLeast(0.0) }

    /**
     * Arcos de una dona. Empieza arriba (-90 grados) y avanza en sentido horario.
     * Si hay un solo valor, el anillo se cierra completo (360 grados).
     */
    fun arcos(puntos: List<PuntoGrafica>, inicio: Float = -90f): List<ArcoDona> {
        val suma = total(puntos)
        if (suma <= 0.0) return puntos.map { ArcoDona(inicio, 0f, 0f) }
        var actual = inicio
        return puntos.map { punto ->
            val fraccion = (punto.valor.coerceAtLeast(0.0) / suma).toFloat()
            val barrido = fraccion * 360f
            ArcoDona(actual, barrido, fraccion * 100f).also { actual += barrido }
        }
    }

    /** Porcentaje entero para mostrar en la leyenda ("42 %"). */
    fun porcentajeEntero(valor: Double, total: Double): Int =
        if (total <= 0.0) 0 else Math.round(valor.coerceAtLeast(0.0) / total * 100.0).toInt()

    /** Largo de una barra entre 0 y 1 respecto al máximo. */
    fun fraccionBarra(valor: Double, maximo: Double): Float =
        if (maximo <= 0.0) 0f else (valor.coerceAtLeast(0.0) / maximo).toFloat().coerceIn(0f, 1f)

    /** Valor sin decimales cuando es entero ("12"), con uno si no lo es ("2,5"). */
    fun valorTexto(valor: Double): String =
        if (valor == Math.floor(valor)) valor.toLong().toString()
        else String.format(java.util.Locale("es"), "%.1f", valor)

    /** "2026-07" -> "Jul"; si no se entiende, se devuelve igual. */
    fun mesCorto(mes: String): String {
        val partes = mes.split("-")
        val numero = partes.getOrNull(1)?.toIntOrNull() ?: return mes
        val nombres = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
        return nombres.getOrNull(numero - 1) ?: mes
    }

    /** Texto para lectores de pantalla: "Título: A, 5 (50 %); B, 5 (50 %)." */
    fun descripcion(titulo: String, puntos: List<PuntoGrafica>, conPorcentaje: Boolean, vacio: String): String {
        if (puntos.isEmpty() || total(puntos) <= 0.0) return "$titulo: $vacio"
        val suma = total(puntos)
        val partes = puntos.joinToString("; ") { p ->
            val base = "${p.nombre}, ${valorTexto(p.valor)}"
            if (conPorcentaje) "$base (${porcentajeEntero(p.valor, suma)} %)" else base
        }
        return "$titulo: $partes."
    }
}

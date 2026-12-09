package com.example.tutoriamovil2.base

/** Orden por fecha que entiende la API (`orden=desc|asc`). */
enum class Orden(val valor: String) {
    RECIENTES("desc"),
    ANTIGUOS("asc"),
}

/** Búsqueda y orden de un listado. Al cambiar cualquiera se recarga desde la primera página. */
data class FiltroListado(
    val buscar: String = "",
    val orden: Orden = Orden.RECIENTES,
    val desde: String? = null,
    val hasta: String? = null,
) {
    fun fechas(): Map<String, String> {
        fun valida(fecha: String?): String? = fecha?.takeIf {
            it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && runCatching {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { isLenient = false }.parse(it)
            }.getOrNull() != null
        }
        val inicio = valida(desde)
        val fin = valida(hasta)
        if (inicio != null && fin != null && inicio > fin) return emptyMap()
        return buildMap {
            inicio?.let { put("desde", it) }
            fin?.let { put("hasta", it) }
        }
    }

    /** Texto limpio para `buscar`, o null si está vacío (así no viaja en la petición). */
    val buscarParam: String? get() = buscar.trim().takeIf { it.isNotEmpty() }

    val ordenParam: String get() = orden.valor

    /** Parámetros para armar una URL de reporte con los mismos filtros del listado. */
    fun comoMapa(): Map<String, String> = buildMap {
        buscarParam?.let { put("buscar", it) }
        put("orden", ordenParam)
        putAll(fechas())
    }
}

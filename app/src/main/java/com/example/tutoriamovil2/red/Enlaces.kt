package com.example.tutoriamovil2.red

import java.util.Locale

/** Direcciones que se arman a partir de la URL de la API (`.../api/v1/`). Sin Android, para poder probarlas. */
object Enlaces {
    private val colaApi = Regex("/api(/v\\d+)?/?$", RegexOption.IGNORE_CASE)

    /** Base del servidor sin la parte de la API: `https://sitio.com/api/v1/` pasa a `https://sitio.com`. */
    fun baseServidor(apiUrl: String): String = apiUrl.trim().replace(colaApi, "").trimEnd('/')

    /** Página de ayuda y manuales de la web. */
    fun ayuda(apiUrl: String): String = baseServidor(apiUrl) + "/ayuda"

    /** Tipos de reporte que acepta `admin/reportes/{tipo}`. */
    object Reporte {
        const val RESUMEN = "resumen"
        const val PROGRAMA = "programa"
        const val NO_REALIZADAS = "no-realizadas"
        const val BITACORA = "bitacora"
        const val EVALUACIONES = "evaluaciones"
        const val TUTOR = "tutor"
        private val validos = setOf(RESUMEN, PROGRAMA, NO_REALIZADAS, BITACORA, EVALUACIONES, TUTOR)
        fun esValido(tipo: String) = tipo in validos
    }

    /** `csv` o `pdf`; cualquier otra cosa se toma como csv. */
    fun formatoReporte(formato: String): String = if (formato.equals("pdf", ignoreCase = true)) "pdf" else "csv"

    /** Parámetros de la petición: los filtros del listado más `formato`. */
    fun parametrosReporte(formato: String, filtros: Map<String, String> = emptyMap()): Map<String, String> =
        filtros.filterValues { it.isNotBlank() } + ("formato" to formatoReporte(formato))

    /** Ruta completa del reporte, útil para verificar la URL que sale hacia el servidor. */
    fun urlReporte(apiUrl: String, tipo: String, formato: String, filtros: Map<String, String> = emptyMap()): String {
        val base = apiUrl.trim().trimEnd('/')
        val consulta = parametrosReporte(formato, filtros).entries.sortedBy { it.key }
            .joinToString("&") { "${java.net.URLEncoder.encode(it.key, "UTF-8")}=${java.net.URLEncoder.encode(it.value, "UTF-8")}" }
        return "$base/admin/reportes/$tipo?$consulta"
    }

    /** "reporte-bitacora-20261208-1530.csv" o el nombre que mande el servidor en `Content-Disposition`. */
    fun nombreArchivo(tipo: String, formato: String, marcaTiempo: String, contentDisposition: String?): String {
        val delServidor = contentDisposition?.let {
            Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1)?.trim()
        }?.replace(Regex("[\\\\/:*?\"<>|]"), "_")?.takeIf { it.isNotBlank() }
        return delServidor ?: "reporte-$tipo-$marcaTiempo.${formatoReporte(formato)}".lowercase(Locale.ROOT)
    }

    fun tipoMime(formato: String): String = if (formatoReporte(formato) == "pdf") "application/pdf" else "text/csv"

    /** Compara versiones tipo "1.1.0". Devuelve true si [remota] es mayor que [local]. */
    fun hayVersionNueva(local: String, remota: String?): Boolean {
        if (remota.isNullOrBlank()) return false
        fun partes(v: String) = v.trim().split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val a = partes(local)
        val b = partes(remota)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (y != x) return y > x
        }
        return false
    }
}

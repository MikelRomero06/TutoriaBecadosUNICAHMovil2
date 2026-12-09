package com.example.tutoriamovil2.red

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnlacesTest {
    @Test
    fun baseDelServidorSinLaApi() {
        assertEquals("https://sitio.com", Enlaces.baseServidor("https://sitio.com/api/v1/"))
        assertEquals("http://10.0.2.2:8001", Enlaces.baseServidor("http://10.0.2.2:8001/api/v1"))
        assertEquals("https://sitio.com/sub", Enlaces.baseServidor("https://sitio.com/sub/api/v1/"))
    }

    @Test
    fun urlDeAyuda() {
        assertEquals("https://sitio.com/ayuda", Enlaces.ayuda("https://sitio.com/api/v1/"))
    }

    @Test
    fun urlDeReporteLlevaFormatoYFiltros() {
        val url = Enlaces.urlReporte(
            "https://sitio.com/api/v1/", Enlaces.Reporte.TUTOR, "PDF",
            mapOf("usuario_id" to "7", "buscar" to "ana lópez", "vacio" to " "),
        )
        assertEquals("https://sitio.com/api/v1/admin/reportes/tutor?buscar=ana+l%C3%B3pez&formato=pdf&usuario_id=7", url)
    }

    @Test
    fun formatoDesconocidoEsCsv() {
        assertEquals("csv", Enlaces.formatoReporte("xlsx"))
        assertEquals("text/csv", Enlaces.tipoMime("csv"))
        assertEquals("application/pdf", Enlaces.tipoMime("pdf"))
    }

    @Test
    fun tiposDeReporteValidos() {
        assertTrue(Enlaces.Reporte.esValido("no-realizadas"))
        assertFalse(Enlaces.Reporte.esValido("otro"))
    }

    @Test
    fun nombreDeArchivo() {
        assertEquals("reporte-bitacora-20261208-1530.csv", Enlaces.nombreArchivo("bitacora", "csv", "20261208-1530", null))
        assertEquals("datos.pdf", Enlaces.nombreArchivo("resumen", "pdf", "x", "attachment; filename=\"datos.pdf\""))
    }

    @Test
    fun versionNueva() {
        assertTrue(Enlaces.hayVersionNueva("1.1.0", "1.2.0"))
        assertTrue(Enlaces.hayVersionNueva("1.1.0", "1.1.1"))
        assertFalse(Enlaces.hayVersionNueva("1.1.0", "1.1.0"))
        assertFalse(Enlaces.hayVersionNueva("1.1.0", "1.0.9"))
        assertFalse(Enlaces.hayVersionNueva("1.1.0", null))
    }
}

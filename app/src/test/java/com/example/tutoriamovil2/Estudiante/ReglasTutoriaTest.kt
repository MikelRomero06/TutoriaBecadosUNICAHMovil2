package com.example.tutoriamovil2.Estudiante

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Reglas que la app muestra al usuario y deben coincidir con las del servidor.
class ReglasTutoriaTest {

    @Test
    fun `solo una tutoria confirmada ofrece cancelar`() {
        assertTrue(puedeCancelar("CONFIRMADA"))
    }

    // El API responde 409 a cualquier estado que no sea CONFIRMADA.
    @Test
    fun `una tutoria cerrada no ofrece cancelar`() {
        listOf(
            "COMPLETADA", "SIN_CONFIRMAR", "NO_ASISTIO_TUTOR", "NO_ASISTIO_ESTUDIANTE",
            "CANCELADA_TUTOR", "CANCELADA_ESTUDIANTE", null,
        ).forEach { estado ->
            assertFalse("No debería poder cancelarse en estado $estado", puedeCancelar(estado))
        }
    }

    @Test
    fun `formatea horas y rangos`() {
        assertEquals("07:00", horaTexto(7))
        assertEquals("14:00 – 15:00", rangoHoras(14, 15))
        assertEquals("09:00 – 10:00", horario(9, null))
        assertEquals("", horario(null, null))
    }

    @Test
    fun `la fecha larga queda en espanol`() {
        assertEquals("Martes 24 nov", fechaLarga("2026-11-24"))
    }

    @Test
    fun `una fecha invalida no rompe la tarjeta`() {
        assertEquals("no-es-fecha", fechaCorta("no-es-fecha"))
        assertEquals("", fechaCorta(null))
    }

    @Test
    fun `dos bloques se distinguen por fecha y hora`() {
        val bloque = BloqueUi("2026-11-24", 14, 15, "VIRTUAL", null)
        assertEquals("2026-11-24#14", bloque.clave)
        assertFalse(bloque.clave == bloque.copy(horaInicio = 15).clave)
    }

    @Test
    fun `confirmar abre al inicio y cierra 24 horas despues de terminar`() {
        val tutoria = com.google.gson.Gson().fromJson("""{"id":7,"fecha":"2026-12-02","hora_inicio":10,"hora_fin":11,"estado":"CONFIRMADA"}""", com.example.tutoriamovil2.red.dto.TutoriaDto::class.java)
        val inicio = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("America/Tegucigalpa")
        }.parse("2026-12-02 10:00")!!.time
        assertFalse(puedeConfirmarAsistencia(tutoria, inicio - 1))
        assertTrue(puedeConfirmarAsistencia(tutoria, inicio))
        assertTrue(puedeConfirmarAsistencia(tutoria, inicio + 25 * 3600000L))
        assertFalse(puedeConfirmarAsistencia(tutoria, inicio + 25 * 3600000L + 1))
        assertFalse(puedeConfirmarAsistencia(tutoria.copy(estado = "COMPLETADA"), inicio))
        assertFalse(puedeConfirmarAsistencia(tutoria.copy(fecha = null), inicio))
    }
    @Test
    fun `proxima queda por confirmar solo despues de terminar en hora de Honduras`() {
        val tutoria = com.google.gson.Gson().fromJson("""{"id":7,"fecha":"2026-12-02","hora_inicio":10,"hora_fin":12,"estado":"CONFIRMADA"}""", com.example.tutoriamovil2.red.dto.TutoriaDto::class.java)
        val fin = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("America/Tegucigalpa")
        }.parse("2026-12-02 12:00")!!.time
        assertFalse(esperaConfirmacion(tutoria, fin - 1))
        assertFalse(esperaConfirmacion(tutoria, fin))
        assertTrue(esperaConfirmacion(tutoria, fin + 1))
        assertFalse(esperaConfirmacion(tutoria.copy(estado = "COMPLETADA"), fin + 1))
        assertFalse(esperaConfirmacion(tutoria.copy(fecha = null), fin + 1))
    }
}

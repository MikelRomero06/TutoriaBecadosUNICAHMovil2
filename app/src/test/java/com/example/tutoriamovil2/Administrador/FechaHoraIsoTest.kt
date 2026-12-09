package com.example.tutoriamovil2.Administrador

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class FechaHoraIsoTest {

    private lateinit var zonaOriginal: TimeZone

    @Before
    fun fijarZona() {
        zonaOriginal = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Tegucigalpa"))
    }

    @After
    fun restaurarZona() = TimeZone.setDefault(zonaOriginal)

    @Test
    fun fechaConZonaDeHondurasNoSeCorre() {
        // El buzón manda la hora con -06:00; antes salía 6 horas antes.
        assertEquals("08/12 19:46", fechaHoraIso("2026-12-08T19:46:00-06:00"))
    }

    @Test
    fun fechaEnUtcSePasaAHoraLocal() {
        assertEquals("08/12 19:46", fechaHoraIso("2026-12-09T01:46:00.000000Z"))
    }

    @Test
    fun valorRaroSeDevuelveTalCual() {
        assertEquals("ayer", fechaHoraIso("ayer"))
        assertEquals("", fechaHoraIso(null))
    }
}

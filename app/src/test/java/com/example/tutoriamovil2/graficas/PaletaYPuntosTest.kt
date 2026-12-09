package com.example.tutoriamovil2.graficas

import com.example.tutoriamovil2.red.dto.PuntoNombreDto
import com.example.tutoriamovil2.red.dto.PuntoSemanaDto
import com.example.tutoriamovil2.red.dto.TutorMesDto
import org.junit.Assert.assertEquals
import org.junit.Test

class PaletaYPuntosTest {
    @Test
    fun coloresPorEstadoComoEnLaWeb() {
        assertEquals(0xFF168A65.toInt(), Paleta.colorEstado("COMPLETADA"))
        assertEquals(0xFFBD3F62.toInt(), Paleta.colorEstado("cancelada_tutor"))
        assertEquals(0xFF64748B.toInt(), Paleta.colorEstado("NO_ASISTIO_ESTUDIANTE"))
        assertEquals(0xFF64748B.toInt(), Paleta.colorEstado("DESCONOCIDO"))
    }

    @Test
    fun categoriasDanLaVueltaAlTerminar() {
        assertEquals(0xFF0879B9.toInt(), Paleta.colorCategoria(0))
        assertEquals(0xFF7C3AED.toInt(), Paleta.colorCategoria(9))
        assertEquals(Paleta.colorCategoria(0), Paleta.colorCategoria(10))
    }

    @Test
    fun etiquetasLegibles() {
        assertEquals("No asistió el tutor", Paleta.etiquetaEstado("NO_ASISTIO_TUTOR"))
        assertEquals("Otro estado", Paleta.etiquetaEstado("OTRO_ESTADO"))
    }

    @Test
    fun dtoAPuntos() {
        val estados = listOf(PuntoNombreDto("COMPLETADA", 5), PuntoNombreDto("SIN_CONFIRMAR", 2)).comoEstados()
        assertEquals("Completada", estados[0].nombre)
        assertEquals(2.0, estados[1].valor, 0.0)
        val carreras = listOf(PuntoNombreDto("Sistemas", 3), PuntoNombreDto(null, 1)).comoCategorias("Sin carrera")
        assertEquals("Sin carrera", carreras[1].nombre)
        assertEquals(Paleta.colorCategoria(1), carreras[1].color)
        assertEquals("05/10", listOf(PuntoSemanaDto("05/10", 4)).comoSemanas()[0].nombre)
        assertEquals("Jun", listOf(TutorMesDto("2026-06", 0)).comoMeses()[0].nombre)
    }
}

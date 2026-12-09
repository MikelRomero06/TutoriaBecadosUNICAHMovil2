package com.example.tutoriamovil2.base

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnfriamientoYFiltroTest {
    @Test
    fun esperaDeSesentaSegundos() {
        assertEquals(60, Enfriamiento.segundosRestantes(1_000, 1_000))
        assertEquals(40, Enfriamiento.segundosRestantes(1_000, 21_000))
        assertEquals(0, Enfriamiento.segundosRestantes(1_000, 61_000))
        assertEquals(0, Enfriamiento.segundosRestantes(0, 5_000))
        assertEquals(60, Enfriamiento.segundosRestantes(10_000, 5_000))
    }

    @Test
    fun filtroLimpiaLaBusqueda() {
        assertNull(FiltroListado(buscar = "   ").buscarParam)
        assertEquals("ana", FiltroListado(buscar = " ana ").buscarParam)
    }

    @Test
    fun ordenViajaComoDescOAsc() {
        assertEquals("desc", FiltroListado().ordenParam)
        assertEquals("asc", FiltroListado(orden = Orden.ANTIGUOS).ordenParam)
        assertEquals(mapOf("buscar" to "x", "orden" to "asc"), FiltroListado("x", Orden.ANTIGUOS).comoMapa())
        assertEquals(mapOf("orden" to "desc"), FiltroListado().comoMapa())
    }
}

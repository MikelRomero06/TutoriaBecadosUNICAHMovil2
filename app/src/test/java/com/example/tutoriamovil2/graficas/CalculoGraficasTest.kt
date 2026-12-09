package com.example.tutoriamovil2.graficas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculoGraficasTest {
    private fun punto(nombre: String, valor: Int) = PuntoGrafica(nombre, valor, 0)

    @Test
    fun losArcosSumanUnaVueltaYEmpiezanArriba() {
        val arcos = CalculoGraficas.arcos(listOf(punto("a", 1), punto("b", 1), punto("c", 2)))
        assertEquals(-90f, arcos[0].inicio, 0.001f)
        assertEquals(90f, arcos[0].barrido, 0.001f)
        assertEquals(0f, arcos[1].inicio, 0.001f)
        assertEquals(180f, arcos[2].barrido, 0.001f)
        assertEquals(360f, arcos.sumOf { it.barrido.toDouble() }.toFloat(), 0.01f)
        assertEquals(50f, arcos[2].porcentaje, 0.001f)
    }

    @Test
    fun unSoloValorCierraElAnillo() {
        val arcos = CalculoGraficas.arcos(listOf(punto("a", 7)))
        assertEquals(360f, arcos.single().barrido, 0.001f)
    }

    @Test
    fun sinDatosNoHayArcos() {
        val arcos = CalculoGraficas.arcos(listOf(punto("a", 0), punto("b", 0)))
        assertTrue(arcos.all { it.barrido == 0f })
        assertTrue(CalculoGraficas.arcos(emptyList()).isEmpty())
    }

    @Test
    fun losNegativosNoCuentan() {
        assertEquals(3.0, CalculoGraficas.total(listOf(punto("a", 3), punto("b", -5))), 0.0)
    }

    @Test
    fun porcentajeEnteroRedondea() {
        assertEquals(33, CalculoGraficas.porcentajeEntero(1.0, 3.0))
        assertEquals(67, CalculoGraficas.porcentajeEntero(2.0, 3.0))
        assertEquals(0, CalculoGraficas.porcentajeEntero(5.0, 0.0))
    }

    @Test
    fun fraccionDeBarraQuedaEntreCeroYUno() {
        assertEquals(0.5f, CalculoGraficas.fraccionBarra(5.0, 10.0), 0.001f)
        assertEquals(1f, CalculoGraficas.fraccionBarra(20.0, 10.0), 0.001f)
        assertEquals(0f, CalculoGraficas.fraccionBarra(5.0, 0.0), 0.001f)
    }

    @Test
    fun valorTextoOmiteDecimalesEnteros() {
        assertEquals("12", CalculoGraficas.valorTexto(12.0))
        assertEquals("2,5", CalculoGraficas.valorTexto(2.5))
    }

    @Test
    fun mesCortoTraduceElNumero() {
        assertEquals("Jul", CalculoGraficas.mesCorto("2026-07"))
        assertEquals("Dic", CalculoGraficas.mesCorto("2026-12"))
        assertEquals("raro", CalculoGraficas.mesCorto("raro"))
    }

    @Test
    fun laDescripcionIncluyePorcentajeOAvisaQueEstaVacia() {
        val texto = CalculoGraficas.descripcion("Estados", listOf(punto("A", 1), punto("B", 1)), true, "Sin datos")
        assertEquals("Estados: A, 1 (50 %); B, 1 (50 %).", texto)
        assertEquals("Estados: Sin datos", CalculoGraficas.descripcion("Estados", emptyList(), true, "Sin datos"))
        assertEquals("Estados: A, 4.", CalculoGraficas.descripcion("Estados", listOf(punto("A", 4)), false, "x"))
    }
}

package com.example.tutoriamovil2.Administrador

import com.example.tutoriamovil2.red.dto.AdminContadoresDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminContadoresRegistradosTest {
    @Test
    fun `lee contadores registrados del contrato`() {
        val dto = Gson().fromJson(
            """{"estudiantes_registrados":42,"tutores_registrados":9}""",
            AdminContadoresDto::class.java,
        )
        assertEquals(42, dto.estudiantesRegistrados)
        assertEquals(9, dto.tutoresRegistrados)
    }

    @Test
    fun `contadores registrados ausentes valen cero`() {
        val dto = Gson().fromJson("{}", AdminContadoresDto::class.java)
        assertEquals(0, dto.estudiantesRegistrados)
        assertEquals(0, dto.tutoresRegistrados)
    }

    @Test
    fun `subtitulo usa campus para administrador principal y de campus`() {
        assertEquals("Campus Uno", AdminInicioViewModel.subtitulo(true, "Campus Uno", "Todo el programa"))
        assertEquals("Campus Uno", AdminInicioViewModel.subtitulo(false, "Campus Uno", "Todo el programa"))
        assertEquals("Todo el programa", AdminInicioViewModel.subtitulo(true, null, "Todo el programa"))
    }
}

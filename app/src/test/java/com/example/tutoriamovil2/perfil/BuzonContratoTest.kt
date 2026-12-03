package com.example.tutoriamovil2.perfil

import com.example.tutoriamovil2.Administrador.otraParte
import com.example.tutoriamovil2.red.dto.ListaSugerenciasRespuesta
import com.example.tutoriamovil2.red.dto.SugerenciaDto
import com.example.tutoriamovil2.red.dto.SugerenciaPeticion
import com.example.tutoriamovil2.red.dto.SugerenciaRespuesta
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Los JSON siguen el formato de SugerenciaResource de Laravel.
class BuzonContratoTest {

    private val gson = Gson()

    private val envioJson = """
        {"id":4,"tipo":"QUEJA","categoria":"SOBRE_TUTOR","asunto":"Llegó tarde","descripcion":"Llegó tarde a la tutoría",
         "estado":"CERRADA","respuesta":"Gracias por avisar","atendida_at":"2026-12-02T15:00:00+00:00",
         "created_at":"2026-12-01T10:30:00+00:00",
         "tutoria":{"id":9,"materia":"Cálculo","fecha":"2026-11-30","hora_inicio":14,
                    "tutor":{"id":2,"name":"Ana"},"estudiante":{"id":5,"name":"Luis"}},
         "autor":{"id":5,"name":"Luis","email":"luis@example.com","foto_url":null,"numero_cuenta":"20201000123",
                  "es_tutor":true,"campus":{"id":1,"nombre":"Tegucigalpa"},"carrera":{"id":3,"nombre":"Ingeniería"}},
         "atendida_por":{"id":1,"name":"Admin"}}
    """.trimIndent()

    @Test
    fun `lee un envio con tutoria y autor`() {
        val envio = gson.fromJson("""{"data":$envioJson}""", SugerenciaRespuesta::class.java).data
        assertEquals("QUEJA", envio.tipo)
        assertEquals("Gracias por avisar", envio.respuesta)
        assertEquals(14, envio.tutoria?.horaInicio)
        assertEquals("Ana", envio.tutoria?.tutor?.name)
        assertTrue(envio.autor?.esTutor == true)
        assertEquals("Tegucigalpa", envio.autor?.campus?.nombre)
        assertEquals("Admin", envio.atendidaPor?.name)
    }

    @Test
    fun `lee un envio propio sin autor ni tutoria`() {
        val json = """{"id":1,"tipo":"SUGERENCIA","categoria":"OTRO","asunto":"Más horarios","descripcion":"Más horarios por la tarde",
            "estado":"ABIERTA","respuesta":null,"atendida_at":null,"created_at":"2026-12-01T10:30:00+00:00"}"""
        val envio = gson.fromJson(json, SugerenciaDto::class.java)
        assertNull(envio.autor)
        assertNull(envio.tutoria)
        assertNull(envio.respuesta)
    }

    @Test
    fun `lee la pagina con meta`() {
        val pagina = gson.fromJson(
            """{"data":[$envioJson],"links":{},"meta":{"current_page":1,"last_page":3,"total":40}}""",
            ListaSugerenciasRespuesta::class.java,
        )
        assertEquals(1, pagina.data.size)
        assertEquals(3, pagina.meta?.ultimaPagina)
    }

    @Test
    fun `la peticion usa los nombres de la API`() {
        val json = gson.toJson(SugerenciaPeticion("QUEJA", "OTRO", "Asunto", "Descripción larga", 9))
        assertTrue(json.contains("\"tutoria_id\":9"))
        assertTrue(json.contains("\"categoria\":\"OTRO\""))
    }

    @Test
    fun `la otra parte es quien no escribio el envio`() {
        val envio = gson.fromJson(envioJson, SugerenciaDto::class.java)
        assertEquals("Ana", envio.otraParte()?.name)
        val deTutor = envio.copy(autor = envio.autor?.copy(id = 2))
        assertEquals("Luis", deTutor.otraParte()?.name)
        assertNull(envio.copy(tutoria = null).otraParte())
    }
}

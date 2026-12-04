package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.data.UsuarioAdminRepositorio
import com.example.tutoriamovil2.red.dto.*
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class UsuarioAdminContratoTest {
    @Test fun `lista acepta carrera vacia materias y tutorias completadas`() {
        val lista = Gson().fromJson(
            """{"data":[{"id":5,"name":"Ana Martínez","email":"ana@example.test","foto_url":null,"carrera":null,"materias":[],"tutorias_completadas":12}],"meta":{"current_page":1,"last_page":2,"total":6,"per_page":5}}""",
            ListaUsuariosAdminRespuesta::class.java,
        )
        assertNull(lista.data.single().carrera)
        assertTrue(lista.data.single().materias.isEmpty())
        assertEquals(12, lista.data.single().tutoriasCompletadas)
        assertEquals(2, lista.meta?.ultimaPagina)
    }

    @Test fun `detalle vacio acepta ultima null y por clase vacio`() {
        val detalle = Gson().fromJson(
            """{"data":{"tutor_id":5,"completadas":0,"horas":0,"ultima_completada":null,"por_clase":[]}}""",
            UsuarioCompletadasRespuesta::class.java,
        ).data
        assertNull(detalle.ultimaCompletada)
        assertTrue(detalle.porClase.isEmpty())
        assertEquals(0, detalle.horas)
    }

    @Test fun `consulta envia tipo busqueda y pagina normalizada`() {
        assertEquals(mapOf("tipo" to "tutores", "buscar" to "Ana", "page" to "2"), UsuarioAdminRepositorio.consulta("tutores", " Ana ", 2))
        assertEquals(mapOf("tipo" to "estudiantes", "page" to "1"), UsuarioAdminRepositorio.consulta("estudiantes", "  ", 0))
    }
}

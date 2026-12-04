package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.data.llamarApi
import com.example.tutoriamovil2.data.CatalogoRepositorio
import com.example.tutoriamovil2.data.llamarApiVacio
import com.example.tutoriamovil2.red.dto.*
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response

class CatalogoContratoTest {
    private val gson = Gson()

    @Test fun `carrera y clase leen nulos permitidos`() {
        val carrera = gson.fromJson("""{"data":{"id":1,"codigo":null,"nombre":"Ciencias Sociales","materias_count":3,"en_uso":false}}""", CarreraCatalogoRespuesta::class.java).data
        assertNull(carrera.codigo)
        val clase = gson.fromJson("""{"data":{"id":7,"codigo":null,"nombre":"Español","carrera":{"id":2,"codigo":"DER","nombre":"Derecho"},"en_uso":false}}""", ClaseCatalogoRespuesta::class.java).data
        assertNull(clase.codigo)
        assertEquals("DER", clase.carrera?.codigo)
        assertEquals("Derecho", clase.carrera?.nombre)
        assertFalse(clase.enUso)
    }

    @Test fun `busqueda recorta texto y pagina`() {
        val query = CatalogoRepositorio.peticionBusqueda("  Español  ", 3).query()
        assertEquals(mapOf("buscar" to "Español", "page" to "3"), query)
        assertEquals(mapOf("page" to "1"), CatalogoRepositorio.peticionBusqueda("  ", 0).query())
    }

    @Test fun `clase no envia facultad y errores de carrera conservan mensaje`() = runBlocking {
        val cuerpo = gson.toJson(ClaseCatalogoPeticion("MAT1", "Matemáticas", 2))
        assertTrue(cuerpo.contains("\"carrera_id\":2"))
        assertFalse(cuerpo.contains("facultad_id"))
        assertTrue(llamarApiVacio { Response.success(204, Unit) } is Resultado.Exito)
        val conflicto = llamarApi({
            Response.error<MensajeRespuesta>(409, """{"message":"No se puede eliminar: la carrera tiene clases o estudiantes."}""".toResponseBody("application/json".toMediaType()))
        }) { it }
        assertTrue(conflicto is Resultado.ErrorApi && conflicto.codigo == 409)
        assertEquals("No se puede eliminar: la carrera tiene clases o estudiantes.", (conflicto as Resultado.ErrorApi).mensaje)

        val validacion = llamarApi({
            Response.error<MensajeRespuesta>(422, """{"message":"Revise los datos.","errors":{"codigo":["Ya existe una carrera con ese código."]}}""".toResponseBody("application/json".toMediaType()))
        }) { it }
        assertTrue(validacion is Resultado.ErrorValidacion)
        assertEquals("Ya existe una carrera con ese código.", (validacion as Resultado.ErrorValidacion).errores["codigo"]?.single())
    }
}

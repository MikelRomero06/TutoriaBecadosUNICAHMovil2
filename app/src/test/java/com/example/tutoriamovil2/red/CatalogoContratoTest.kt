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

    @Test fun `facultad y clase leen nulos permitidos`() {
        val facultad = gson.fromJson("""{"data":{"id":1,"codigo":"FCS-482","nombre":"Ciencias Sociales","materias_count":3}}""", FacultadCatalogoRespuesta::class.java).data
        assertEquals("FCS-482", facultad.codigo)
        assertEquals(3, facultad.materiasCount)
        val clase = gson.fromJson("""{"data":{"id":7,"codigo":null,"nombre":"Español","carrera":{"id":2,"nombre":"Derecho"},"facultad":null,"en_uso":false}}""", ClaseCatalogoRespuesta::class.java).data
        assertNull(clase.codigo)
        assertNull(clase.facultad)
        assertEquals("Derecho", clase.carrera?.nombre)
    }

    @Test fun `busqueda recorta texto y pagina`() {
        val query = CatalogoRepositorio.peticionBusqueda("  Español  ", 3).query()
        assertEquals(mapOf("buscar" to "Español", "page" to "3"), query)
        assertEquals(mapOf("page" to "1"), CatalogoRepositorio.peticionBusqueda("  ", 0).query())
    }

    @Test fun `errores del catalogo conservan mensaje 409 y campos 422`() = runBlocking {
        assertTrue(llamarApiVacio { Response.success(204, Unit) } is Resultado.Exito)
        val conflicto = llamarApi({
            Response.error<MensajeRespuesta>(409, """{"message":"No se puede eliminar: la facultad tiene clases."}""".toResponseBody("application/json".toMediaType()))
        }) { it }
        assertTrue(conflicto is Resultado.ErrorApi && conflicto.codigo == 409)
        assertEquals("No se puede eliminar: la facultad tiene clases.", (conflicto as Resultado.ErrorApi).mensaje)

        val validacion = llamarApi({
            Response.error<MensajeRespuesta>(422, """{"message":"Revise los datos.","errors":{"codigo":["Ya existe una facultad con ese código."]}}""".toResponseBody("application/json".toMediaType()))
        }) { it }
        assertTrue(validacion is Resultado.ErrorValidacion)
        assertEquals("Ya existe una facultad con ese código.", (validacion as Resultado.ErrorValidacion).errores["codigo"]?.single())
    }
}

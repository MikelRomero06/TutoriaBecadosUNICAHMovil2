package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.EventosSesion
import com.example.tutoriamovil2.red.Resultado
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ErroresConCodigoTest {
    private fun cuerpo(texto: String) = texto.toResponseBody("application/json".toMediaType())

    @Test
    fun correoNoEnviadoTraeElMensajeDelServidor() {
        val r = traducirError(503, """{"message":"No se pudo enviar el correo. Intente de nuevo en unos minutos.","codigo":"CORREO_NO_ENVIADO"}""")
        r as Resultado.ErrorApi
        assertEquals(503, r.codigo)
        assertTrue(r.correoNoEnviado)
        assertEquals("No se pudo enviar el correo. Intente de nuevo en unos minutos.", r.mensaje)
    }

    @Test
    fun correoVencidoEs403ConCodigo() {
        val r = traducirError(403, """{"message":"Debe confirmar su correo, como cada año.","codigo":"CORREO_VENCIDO"}""") as Resultado.ErrorApi
        assertTrue(r.correoVencido)
        assertEquals("Debe confirmar su correo, como cada año.", r.mensaje)
    }

    @Test
    fun sinCodigoSeUsaElMensajePorDefecto() {
        val r = traducirError(503, "") as Resultado.ErrorApi
        assertNull(r.codigoApi)
        assertEquals(MensajesApi.SERVIDOR, r.mensaje)
        assertTrue(!r.correoNoEnviado)
    }

    @Test
    fun cuentaPendienteMarcaRevision() {
        val r = traducirError(403, """{"message":"En revisión","codigo":"CUENTA_PENDIENTE"}""") as Resultado.ErrorApi
        assertTrue(r.cuentaEnRevision)
    }

    @Test
    fun validacionYSesion() {
        val v = traducirError(422, """{"message":"Revise","errors":{"nombre":["Obligatorio"]}}""") as Resultado.ErrorValidacion
        assertEquals("Obligatorio", v.errores["nombre"]?.first())
        assertTrue(traducirError(401, null) is Resultado.NoAutorizado)
    }

    @Test
    fun cuerpoQueNoEsJsonNoRompe() {
        assertNull(leerError("<html>502</html>"))
        assertNull(leerError(null))
    }

    @Test
    fun correoVencidoAvisaALaPantallaActiva() {
        var avisos = 0
        EventosSesion.alCorreoVencido = { avisos++ }
        val r = runBlocking {
            llamarApi({ Response.error<String>(403, cuerpo("""{"message":"x","codigo":"CORREO_VENCIDO"}""")) }) { it }
        }
        EventosSesion.alCorreoVencido = null
        assertEquals(1, avisos)
        assertTrue((r as Resultado.ErrorApi).correoVencido)
    }
}

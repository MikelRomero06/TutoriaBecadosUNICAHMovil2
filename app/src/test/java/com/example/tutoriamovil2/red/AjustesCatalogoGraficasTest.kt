package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.base.FiltroListado
import com.example.tutoriamovil2.base.Orden
import com.example.tutoriamovil2.graficas.comoResultados
import com.example.tutoriamovil2.red.dto.*
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AjustesCatalogoGraficasTest {
    @Test fun `fechas validas viajan con busqueda y orden`() {
        val filtro = FiltroListado(" Ana ", Orden.ANTIGUOS, "2026-12-08", "2026-12-08")
        assertEquals(mapOf("buscar" to "Ana", "orden" to "asc", "desde" to "2026-12-08", "hasta" to "2026-12-08"), filtro.comoMapa())
    }

    @Test fun `fechas invalidas y rango invertido se ignoran`() {
        assertTrue(FiltroListado(desde = "2026-12-09", hasta = "2026-12-08").fechas().isEmpty())
        listOf("2026-02-30", "2026-2-03", "no-fecha", "2026-13-01").forEach {
            assertTrue(FiltroListado(desde = it).fechas().isEmpty())
        }
        assertEquals(mapOf("hasta" to "2026-12-08"), FiltroListado(desde = "inválida", hasta = "2026-12-08").fechas())
    }

    @Test fun `clase general conserva carrera nula y su etiqueta`() {
        val clase = Gson().fromJson("""{"id":9,"codigo":"ESP","nombre":"Español","carrera_id":null,"carrera":null}""", ClaseCatalogoDto::class.java)
        assertNull(clase.carreraId)
        assertNull(clase.carrera)
        assertEquals("General", clase.nombreCarrera)
        val json = GsonBuilder().serializeNulls().create().toJson(ClaseCatalogoPeticion("ESP", "Español", null))
        assertTrue(json.contains("\"carrera_id\":null"))
    }

    @Test fun `resultado del tutor conserva tres totales y colores fijos`() {
        val dto = Gson().fromJson("""{"tutor_id":1,"completadas":3,"horas":3,"por_resultado":[{"nombre":"Realizadas","total":3},{"nombre":"Canceladas","total":0},{"nombre":"Rechazadas","total":2}]}""", TutorCompletadasDto::class.java)
        val puntos = dto.porResultado.comoResultados()
        assertEquals(listOf("Realizadas", "Canceladas", "Rechazadas"), puntos.map { it.nombre })
        assertEquals(listOf(3.0, 0.0, 2.0), puntos.map { it.valor })
        assertEquals(listOf(0xFF168A65.toInt(), 0xFFB66A08.toInt(), 0xFFBD3F62.toInt()), puntos.map { it.color })
    }

    @Test fun `facultad y fechas se codifican en peticiones reales`() = runBlocking {
        val urls = mutableListOf<okhttp3.HttpUrl>()
        val cliente = OkHttpClient.Builder().addInterceptor { cadena ->
            val peticion = cadena.request()
            urls += peticion.url
            val cuerpo = if (peticion.url.encodedPath.endsWith("/resumen")) """{"data":{"graficas":{"facultades":["Ingeniería","Salud"]}}}"""
                else if (peticion.url.encodedPath.endsWith("/programa")) """{"data":{"totales":{"estudiantes":0,"tutores":0},"becados_por_campus":[]}}"""
                else """{"data":[]}"""
            okhttp3.Response.Builder().request(peticion).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(cuerpo.toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://example.test/api/v1/")
            .client(cliente).addConverterFactory(GsonConverterFactory.create()).build().create(AdminApi::class.java)
        assertEquals(listOf("Ingeniería", "Salud"), api.resumen("Ingeniería").body()?.data?.graficas?.facultades)
        api.programa("Ciencias de la Salud")
        api.cuentas(fechas = FiltroListado(desde = "2026-12-08", hasta = "2026-12-08").fechas())
        assertEquals("Ingeniería", urls[0].queryParameter("facultad"))
        assertEquals("Ciencias de la Salud", urls[1].queryParameter("facultad"))
        assertEquals("2026-12-08", urls[2].queryParameter("desde"))
        assertEquals("2026-12-08", urls[2].queryParameter("hasta"))
        assertTrue(Enlaces.urlReporte("https://example.test/api/v1/", "programa", "pdf", mapOf("facultad" to "Ingeniería")).contains("facultad=Ingenier%C3%ADa"))
    }

    @Test fun `envio de codigo conserva direccion exacta`() {
        assertEquals("ana@unicah.edu", Gson().fromJson("""{"message":"Enviado","correo":"ana@unicah.edu"}""", MensajeRespuesta::class.java).correo)
        assertEquals("ana@unicah.edu", Gson().fromJson("""{"message":"Enviado","correo":"ana@unicah.edu","expira_en_minutos":10,"reenviar_en_segundos":60}""", EnviarCodigoRespuesta::class.java).correo)
    }
}

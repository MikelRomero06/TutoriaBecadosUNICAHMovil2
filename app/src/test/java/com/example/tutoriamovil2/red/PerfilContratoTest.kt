package com.example.tutoriamovil2.red

import com.google.gson.Gson
import com.example.tutoriamovil2.red.dto.ProgramaContadoresRespuesta
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PerfilContratoTest {
    @Test fun `desactivar envia DELETE con la clave y conserva el mensaje del servidor`() = runBlocking {
        val cliente = OkHttpClient.Builder().addInterceptor { cadena ->
            val peticion = cadena.request()
            assertEquals("DELETE", peticion.method)
            assertEquals("/api/v1/perfil", peticion.url.encodedPath)
            val buffer = Buffer()
            peticion.body!!.writeTo(buffer)
            val datos = Gson().fromJson(buffer.readUtf8(), Map::class.java)
            assertEquals(mapOf("password" to "clave-local"), datos)
            okhttp3.Response.Builder().request(peticion).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK")
                .body("""{"message":"Su cuenta quedó inactiva. Sus datos se conservan."}""".toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://example.test/api/v1/")
            .client(cliente).addConverterFactory(GsonConverterFactory.create()).build().create(PerfilApi::class.java)

        val respuesta = api.desactivar(DesactivarCuentaPeticion("clave-local"))

        assertTrue(respuesta.isSuccessful)
        assertEquals("Su cuenta quedó inactiva. Sus datos se conservan.", respuesta.body()?.message)
    }

    @Test fun `Programa conserva los contadores globales y por campus`() {
        val respuesta = Gson().fromJson(
            """{"data":{"totales":{"estudiantes":5,"tutores":3},"becados_por_campus":[{"id":1,"nombre":"San Isidro","estudiantes":2,"tutores":1},{"id":2,"nombre":"San Pedro y San Pablo","estudiantes":3,"tutores":2}]}}""",
            ProgramaContadoresRespuesta::class.java,
        )
        assertEquals(5, respuesta.data.totales.estudiantes)
        assertEquals(3, respuesta.data.totales.tutores)
        assertEquals("San Pedro y San Pablo", respuesta.data.porCampus[1].nombre)
        assertEquals(2, respuesta.data.porCampus[1].tutores)
    }
}

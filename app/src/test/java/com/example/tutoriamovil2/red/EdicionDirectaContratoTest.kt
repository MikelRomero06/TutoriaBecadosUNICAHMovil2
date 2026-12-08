package com.example.tutoriamovil2.red

import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// PUT perfil (teléfono y, para el admin, nombre) y POST admin/no-realizadas/{id}/revisar.
class EdicionDirectaContratoTest {

    private var peticion: Request? = null

    private fun <T> api(clase: Class<T>, respuesta: String): T {
        val cliente = OkHttpClient.Builder().addInterceptor { cadena ->
            peticion = cadena.request()
            okhttp3.Response.Builder().request(cadena.request()).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK")
                .body(respuesta.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        return Retrofit.Builder().baseUrl("https://example.test/api/v1/")
            .client(cliente).addConverterFactory(GsonConverterFactory.create()).build().create(clase)
    }

    private fun cuerpo(): Map<*, *> {
        val buffer = Buffer()
        peticion!!.body!!.writeTo(buffer)
        return Gson().fromJson(buffer.readUtf8(), Map::class.java)
    }

    private val usuarioJson = """{"id":5,"name":"Luis","email":"luis@demo.test","rol":"ESTUDIANTE","carrera_id":3,
        "carrera":{"id":3,"nombre":"Ingeniería"},"telefono":"99887766","foto_url":null,"activo":true,"es_tutor_aprobado":true}"""

    @Test fun `el estudiante manda nombre y carrera actuales junto al telefono`() = runBlocking {
        val perfil = api(PerfilApi::class.java, """{"message":"Perfil actualizado.","usuario":$usuarioJson}""")

        val respuesta = perfil.actualizar(com.example.tutoriamovil2.red.dto.ActualizarPerfilPeticion("Luis", "99887766", 3))

        assertEquals("PUT", peticion!!.method)
        assertEquals("/api/v1/perfil", peticion!!.url.encodedPath)
        assertEquals(mapOf("name" to "Luis", "telefono" to "99887766", "carrera_id" to 3.0), cuerpo())
        assertEquals("99887766", respuesta.body()?.usuario?.telefono)
    }

    @Test fun `el admin no manda carrera`() = runBlocking {
        val perfil = api(PerfilApi::class.java, """{"message":"Perfil actualizado.","usuario":$usuarioJson}""")

        perfil.actualizar(com.example.tutoriamovil2.red.dto.ActualizarPerfilPeticion("Ana Admin", "22334455"))

        val datos = cuerpo()
        assertEquals("Ana Admin", datos["name"])
        assertFalse(datos.containsKey("carrera_id"))
    }

    @Test fun `marcar revisada devuelve el caso actualizado`() = runBlocking {
        val admin = api(AdminApi::class.java, """{"data":{"id":7,"tipo":"SIN_CONFIRMAR","categoria_motivo":null,
            "motivo_para_admin":null,"motivo_para_contraparte":null,"reportado_por":null,"revisado":true,
            "revisado_at":"2026-12-08T10:00:00-06:00","tutoria":null,"created_at":"2026-12-07T10:00:00-06:00"}}""")

        val respuesta = admin.revisarNoRealizada(7)

        assertEquals("POST", peticion!!.method)
        assertEquals("/api/v1/admin/no-realizadas/7/revisar", peticion!!.url.encodedPath)
        assertTrue(respuesta.body()!!.data.revisado)
    }
}

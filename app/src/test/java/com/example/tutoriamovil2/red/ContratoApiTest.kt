package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.Login.actividadDeInicio
import com.example.tutoriamovil2.Login.destinoSesion
import com.example.tutoriamovil2.red.dto.CampusRespuesta
import com.example.tutoriamovil2.red.dto.CancelacionPeticion
import com.example.tutoriamovil2.red.dto.EstadoCuenta
import com.example.tutoriamovil2.red.dto.ListaBloquesRespuesta
import com.example.tutoriamovil2.red.dto.ListaTutoriasRespuesta
import com.example.tutoriamovil2.red.dto.SolicitudPeticion
import com.example.tutoriamovil2.red.dto.TutoriaRespuesta
import com.example.tutoriamovil2.red.dto.UsuarioRespuesta
import com.example.tutoriamovil2.red.dto.cuentaEnRevision
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Los JSON siguen el formato de TutoriaResource y BloqueResource de Laravel.
// Si el API cambia un nombre de campo, estas pruebas avisan antes de llegar a la pantalla.
class ContratoApiTest {

    private val gson = Gson()

    private val tutoriaJson = """
        {"id":7,"tema":"Integrales","descripcion":"Repaso","fecha":"2026-11-24","hora_inicio":14,"hora_fin":15,
         "modalidad":"VIRTUAL","lugar_o_enlace":"https://example.com/sala","estado":"CONFIRMADA",
         "asistencia_confirmada":false,"materia":{"id":3,"nombre":"Cálculo"},
         "tutor":{"id":2,"name":"Tutor Prueba","foto_url":null,"telefono":"9999-9999"},
         "estudiante":{"id":5,"name":"Estudiante Prueba","foto_url":null,"telefono":"8888-8888"},
         "calificada":false}
    """.trimIndent()

    @Test
    fun `lee una tutoria completa`() {
        val tutoria = gson.fromJson("""{"data":$tutoriaJson}""", TutoriaRespuesta::class.java).data
        assertEquals(7L, tutoria.id)
        assertEquals(14, tutoria.horaInicio)
        assertEquals(15, tutoria.horaFin)
        assertEquals("https://example.com/sala", tutoria.lugarOEnlace)
        assertEquals(false, tutoria.asistenciaConfirmada)
        assertEquals("Cálculo", tutoria.materia?.nombre)
        assertEquals("Tutor Prueba", tutoria.tutor?.name)
        assertEquals("Estudiante Prueba", tutoria.estudiante?.name)
    }

    @Test
    fun `lee la agenda paginada aunque no venga el tutor`() {
        val sinTutor = tutoriaJson.replace(""""tutor":{"id":2,"name":"Tutor Prueba","foto_url":null,"telefono":"9999-9999"},""", "")
        val json = """{"data":[$sinTutor],"meta":{"current_page":1,"last_page":3,"total":31}}"""
        val lista = gson.fromJson(json, ListaTutoriasRespuesta::class.java)
        assertEquals(1, lista.data.size)
        assertNull(lista.data.first().tutor)
        assertEquals(3, lista.meta?.ultimaPagina)
        assertEquals(31, lista.meta?.total)
    }

    @Test
    fun `lee bloques libres y ocupados`() {
        val json = """{"data":[
            {"hora_inicio":14,"hora_fin":15,"modalidad":"PRESENCIAL","lugar_o_enlace":"Aula 3","estado":"libre","disponible":true,"motivo":null},
            {"hora_inicio":15,"hora_fin":16,"modalidad":"VIRTUAL","lugar_o_enlace":null,"estado":"ocupado","disponible":false,"motivo":"bloque_reservado"}
        ]}"""
        val bloques = gson.fromJson(json, ListaBloquesRespuesta::class.java).data
        assertTrue(bloques[0].disponible)
        assertEquals("Aula 3", bloques[0].lugarOEnlace)
        assertFalse(bloques[1].disponible)
        assertEquals("bloque_reservado", bloques[1].motivo)
    }

    @Test
    fun `la reserva envia solo los campos que acepta el API`() {
        val peticion = SolicitudPeticion(2, "2026-11-24", 14, 3, "Integrales", "Repaso para el parcial")
        val json = JsonParser.parseString(gson.toJson(peticion)).asJsonObject
        assertEquals(setOf("tutor_id", "fecha", "hora_inicio", "materia_id", "tema", "descripcion"), json.keySet())
        assertEquals(14, json["hora_inicio"].asInt)
    }

    @Test
    fun `la cancelacion envia el motivo`() {
        val json = JsonParser.parseString(gson.toJson(CancelacionPeticion("Me enfermé"))).asJsonObject
        assertEquals("Me enfermé", json["motivo"].asString)
    }

    @Test
    fun `lee el estado de la cuenta de auth yo`() {
        val json = """{"usuario":{"id":9,"name":"Ana","email":"ana@unicah.edu","rol":"ESTUDIANTE","carrera_id":1,
            "carrera":null,"telefono":null,"foto_url":null,"activo":true,"es_tutor_aprobado":false,
            "estado_cuenta":"RECHAZADA","motivo_rechazo":"La foto no se ve bien."}}"""
        val usuario = gson.fromJson(json, UsuarioRespuesta::class.java).usuario
        assertEquals("RECHAZADA", usuario.estadoCuenta)
        assertEquals("La foto no se ve bien.", usuario.motivoRechazo)
        assertTrue(usuario.cuentaEnRevision)
    }

    @Test
    fun `un usuario sin estado de cuenta no esta en revision`() {
        val json = """{"usuario":{"id":9,"name":"Ana","email":"ana@unicah.edu","rol":"ESTUDIANTE","carrera_id":1,
            "carrera":null,"telefono":null,"foto_url":null,"activo":true,"es_tutor_aprobado":false}}"""
        val usuario = gson.fromJson(json, UsuarioRespuesta::class.java).usuario
        assertFalse(usuario.cuentaEnRevision)
        assertFalse(EstadoCuenta.enRevision("APROBADA"))
    }

    @Test
    fun `lee la lista de campus`() {
        val json = """{"data":[{"id":1,"nombre":"Tegucigalpa"},{"id":2,"nombre":"San Pedro Sula"}]}"""
        val campus = gson.fromJson(json, CampusRespuesta::class.java).data
        assertEquals(2, campus.size)
        assertEquals("San Pedro Sula", campus[1].nombre)
    }

    @Test
    fun `usuario incluye campus cuenta y permisos de validacion`() {
        val json = """{"usuario":{"id":8,"name":"Ana","email":"ana@unicah.edu","rol":"VALIDADOR",
            "activo":true,"estado_cuenta":"APROBADA","categoria_motivo":"CAMPUS",
            "campus":{"id":2,"nombre":"San Pedro Sula"},"numero_cuenta":"1234567890123",
            "es_validador":true,"es_admin_principal":false}}"""
        val u = gson.fromJson(json, UsuarioRespuesta::class.java).usuario
        assertEquals(2L, u.campus?.id)
        assertEquals("1234567890123", u.numeroCuenta)
        assertEquals("CAMPUS", u.categoriaMotivo)
        assertTrue(u.esValidador)
        assertFalse(u.esAdminPrincipal)
    }

    @Test
    fun `reenviar revision lee usuario sin message`() {
        val res = gson.fromJson("""{"usuario":{"id":9,"estado_cuenta":"PENDIENTE","numero_cuenta":"1234567890123"}}""", UsuarioRespuesta::class.java)
        assertEquals("PENDIENTE", res.usuario.estadoCuenta)
        assertTrue(res.usuario.cuentaEnRevision)
    }

    @Test
    fun `rechazar cuenta envia categoria y motivo`() {
        val datos = com.example.tutoriamovil2.red.dto.RechazoCuentaPeticion("FOTO", "La foto está borrosa.")
        val json = JsonParser.parseString(gson.toJson(datos)).asJsonObject
        assertEquals(setOf("categoria_motivo", "motivo"), json.keySet())
        assertEquals("FOTO", json["categoria_motivo"].asString)
    }

    @Test
    fun `asistencia envia puntuacion y comentario sin identificadores ajenos`() {
        val json = JsonParser.parseString(gson.toJson(com.example.tutoriamovil2.red.dto.CalificacionPeticion(5, "Muy clara."))).asJsonObject
        assertEquals(setOf("puntuacion", "comentario"), json.keySet())
        assertEquals(5, json["puntuacion"].asInt)
    }

    @Test
    fun `materias del tutor lee seleccion y envia ids`() {
        val res = gson.fromJson("""{"materias":[{"id":3,"nombre":"Cálculo","seleccionada":true}],"seleccionadas":[3]}""", com.example.tutoriamovil2.red.dto.MateriasTutorRespuesta::class.java)
        assertTrue(res.materias.single().seleccionada)
        assertEquals(listOf(3L), res.seleccionadas)
        assertEquals("{\"materias\":[3]}", gson.toJson(com.example.tutoriamovil2.red.dto.MateriasTutorPeticion(listOf(3))))
    }

    @Test
    fun `crear personal omite campus en admin de campus y agrega rol solo para admin`() {
        val validador = com.example.tutoriamovil2.red.dto.CrearPersonalPeticion("Ana", "ana@unicah.edu", "12345678", "12345678")
        val json = JsonParser.parseString(gson.toJson(validador)).asJsonObject
        assertEquals(setOf("name", "email", "password", "password_confirmation"), json.keySet())
        val admin = JsonParser.parseString(gson.toJson(validador.copy(campusId = 2, rol = "ADMIN"))).asJsonObject
        assertEquals(2, admin["campus_id"].asInt)
        assertEquals("ADMIN", admin["rol"].asString)
    }

    @Test
    fun `restablecer clave manda password y confirmacion`() {
        val json = JsonParser.parseString(gson.toJson(com.example.tutoriamovil2.red.dto.RestablecerClavePeticion("12345678", "12345678"))).asJsonObject
        assertEquals(setOf("password", "password_confirmation"), json.keySet())
        val admin = JsonParser.parseString(gson.toJson(com.example.tutoriamovil2.red.dto.CrearPersonalPeticion("Ana", "a@unicah.edu", "12345678", "12345678", 2, "ADMIN", true))).asJsonObject
        assertEquals(true, admin["es_admin_principal"].asBoolean)
    }

    @Test
    fun `cuentas y personal leen paginacion`() {
        val json = """{"data":[{"id":8,"name":"Ana","campus":{"id":2,"nombre":"San Pedro Sula"}}],"meta":{"current_page":2,"last_page":3,"total":40}}"""
        val res = gson.fromJson(json, com.example.tutoriamovil2.red.dto.ListaUsuariosRespuesta::class.java)
        assertEquals(2, res.meta?.paginaActual)
        assertEquals(3, res.meta?.ultimaPagina)
        assertEquals(8L, res.data.single().id)
    }

    @Test
    fun `rutas de asistencia detalle y materias coinciden con Laravel`() {
        val metodos = TutoriasApi::class.java.declaredMethods.associateBy { it.name }
        assertEquals("tutorias/{id}", metodos.getValue("tutoria").getAnnotation(retrofit2.http.GET::class.java)?.value)
        assertEquals("tutorias/{id}/asistencia", metodos.getValue("confirmarAsistencia").getAnnotation(retrofit2.http.POST::class.java)?.value)
        assertEquals("tutor/materias", metodos.getValue("guardarMaterias").getAnnotation(retrofit2.http.PUT::class.java)?.value)
    }

    @Test
    fun `foto anterior viene dentro de usuario`() {
        val json = """{"data":[{"id":4,"foto_nueva_url":"/storage/nueva.jpg","usuario":{"id":8,"name":"Ana","foto_actual_url":"/storage/actual.jpg"}}],"meta":{"current_page":1,"last_page":2,"total":16}}"""
        val res = gson.fromJson(json, com.example.tutoriamovil2.red.dto.ListaCambiosFotoRespuesta::class.java)
        assertEquals("/storage/actual.jpg", res.data.single().fotoAnteriorUrl)
        assertEquals("/storage/nueva.jpg", res.data.single().fotoNuevaUrl)
        assertEquals(2, res.meta?.ultimaPagina)
    }

    @Test
    fun `cada rol tiene actividad y destino de sesion`() {
        val casos = listOf(
            Triple("ADMIN", false, "admin" to "Administrador"),
            Triple("VALIDADOR", false, "validador" to "Validador"),
            Triple("ESTUDIANTE", true, "tutor" to "Tutor"),
            Triple("ESTUDIANTE", false, "estudiante" to "Estudiante"),
        )
        for ((rol, tutor, esperado) in casos) {
            val u = gson.fromJson("""{"id":8,"rol":"$rol","es_tutor_aprobado":$tutor}""", com.example.tutoriamovil2.red.dto.UsuarioDto::class.java)
            assertEquals(esperado.first, u.destinoSesion())
            assertEquals(esperado.second, u.actividadDeInicio().simpleName)
        }
    }
}

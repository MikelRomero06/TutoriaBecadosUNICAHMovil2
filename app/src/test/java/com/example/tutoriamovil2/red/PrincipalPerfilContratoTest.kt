package com.example.tutoriamovil2.red

import com.example.tutoriamovil2.Administrador.PersonalViewModel
import com.example.tutoriamovil2.red.dto.ActualizarPerfilPeticion
import com.example.tutoriamovil2.red.dto.PrincipalPeticion
import com.example.tutoriamovil2.red.dto.UsuarioDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrincipalPerfilContratoTest {
    private val gson = Gson()

    private fun admin(activo: Boolean = true, principal: Boolean = false) = UsuarioDto(
        id = 7, name = "Ana", email = "ana@example.test", rol = "ADMIN", carreraId = null, carrera = null,
        telefono = null, fotoUrl = null, activo = activo, esTutorAprobado = false, esAdminPrincipal = principal,
    )

    @Test fun `el cuerpo de principal usa es_admin_principal`() {
        assertEquals("""{"es_admin_principal":true}""", gson.toJson(PrincipalPeticion(true)))
        assertEquals("""{"es_admin_principal":false}""", gson.toJson(PrincipalPeticion(false)))
    }

    @Test fun `el perfil del admin manda campus_id`() {
        val json = gson.toJson(ActualizarPerfilPeticion("Ana", "88887777", campusId = 3))
        assertEquals(3.0, (gson.fromJson(json, Map::class.java))["campus_id"])
    }

    @Test fun `el perfil de otros roles no manda campus_id`() {
        val json = gson.toJson(ActualizarPerfilPeticion("Ana", "88887777", carreraId = 2))
        assertFalse(json.contains("campus_id"))
    }

    @Test fun `la respuesta del perfil trae campus_id y campus`() {
        val u = gson.fromJson(
            """{"id":1,"name":"Ana","email":"a@x.t","rol":"ADMIN","activo":true,"es_tutor_aprobado":false,"campus_id":3,"campus":{"id":3,"nombre":"San Isidro"}}""",
            UsuarioDto::class.java,
        )
        assertEquals(3L, u.campusId)
        assertEquals(3L, u.campus?.id)
        assertEquals("San Isidro", u.campus?.nombre)
    }

    @Test fun `la accion de principal solo la ve un principal sobre un admin activo`() {
        assertTrue(PersonalViewModel.puedeCambiarPrincipal(true, true, admin()))
        assertTrue(PersonalViewModel.puedeCambiarPrincipal(true, true, admin(principal = true)))
        assertFalse(PersonalViewModel.puedeCambiarPrincipal(true, false, admin()))
        assertFalse(PersonalViewModel.puedeCambiarPrincipal(true, true, admin(activo = false)))
        assertFalse(PersonalViewModel.puedeCambiarPrincipal(false, true, admin()))
    }
}

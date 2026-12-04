package com.example.tutoriamovil2.Administrador

import com.example.tutoriamovil2.red.dto.CrearPersonalPeticion
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalPermisosTest {
    @Test
    fun `peticion del admin de campus no manda campus ni permiso principal`() {
        val peticion = CrearPersonalPeticion.paraAdminCampus(
            "Ana Pérez", "ana@unicah.edu", "ClaveSegura1", "ClaveSegura1",
        )
        val json = JsonParser.parseString(Gson().toJson(peticion)).asJsonObject

        assertEquals(
            setOf("name", "email", "password", "password_confirmation", "rol"),
            json.keySet(),
        )
        assertEquals("ADMIN", json["rol"].asString)
        assertFalse(json.has("campus_id"))
        assertFalse(json.has("es_admin_principal"))
    }

    @Test
    fun `la entrada de administradores se muestra a todo admin y no al validador`() {
        assertTrue(PersonalViewModel.puedeVerAdministradores("ADMIN"))
        assertFalse(PersonalViewModel.puedeVerAdministradores("VALIDADOR"))
        assertFalse(PersonalViewModel.puedeVerAdministradores("ESTUDIANTE"))
    }

    @Test
    fun `solo el principal puede cambiar estado de admins`() {
        assertTrue(PersonalViewModel.puedeCambiarEstadoPersonal(admins = true, esAdminPrincipal = true))
        assertFalse(PersonalViewModel.puedeCambiarEstadoPersonal(admins = true, esAdminPrincipal = false))
        assertTrue(PersonalViewModel.puedeCambiarEstadoPersonal(admins = false, esAdminPrincipal = false))
    }
}

package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.AdminApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CampusAdminDto
import com.example.tutoriamovil2.red.dto.CampusPeticion

/** Gestión de campus del administrador principal. Los campus no se borran: se desactivan. */
class CampusRepositorio(private val api: AdminApi) {
    suspend fun listar(buscar: String?): Resultado<List<CampusAdminDto>> =
        llamarApi({ api.campusAdmin(buscar) }) { it.data }

    suspend fun crear(datos: CampusPeticion): Resultado<CampusAdminDto> =
        llamarApi({ api.crearCampus(datos) }) { it.data }

    suspend fun actualizar(id: Long, datos: CampusPeticion): Resultado<CampusAdminDto> =
        llamarApi({ api.actualizarCampus(id, datos) }) { it.data }
}

/** Cuerpo para cambiar solo `activo` sin perder los demás datos del campus. */
fun CampusAdminDto.peticion(activo: Boolean = this.activo) = CampusPeticion(
    nombre = nombre,
    ciudad = ciudad.orEmpty(),
    direccion = direccion.orEmpty(),
    telefono = telefono?.takeIf { it.isNotBlank() },
    activo = activo,
)

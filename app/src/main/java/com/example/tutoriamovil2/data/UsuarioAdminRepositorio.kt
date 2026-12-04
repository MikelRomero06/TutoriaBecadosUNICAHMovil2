package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.AdminApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*

class UsuarioAdminRepositorio(private val api: AdminApi) {
    suspend fun listar(tipo: String, buscar: String?, pagina: Int): Resultado<PaginaAdmin<UsuarioAdminDto>> =
        llamarApi({ api.usuarios(tipo, buscar?.trim()?.takeIf(String::isNotEmpty), pagina.coerceAtLeast(1)) }) {
            PaginaAdmin(it.data, it.meta)
        }

    suspend fun tutoriasCompletadas(id: Long): Resultado<TutorCompletadasDto> =
        llamarApi({ api.tutoriasCompletadas(id) }) { it.data }

    companion object {
        fun consulta(tipo: String, buscar: String?, pagina: Int) = ConsultaUsuariosAdmin(tipo, buscar, pagina).query()
    }
}

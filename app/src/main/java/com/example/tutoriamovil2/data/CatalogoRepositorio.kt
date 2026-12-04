package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.CatalogoApi
import com.example.tutoriamovil2.red.RegistroApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*

data class PaginaCatalogo<T>(val data: List<T>, val meta: MetaPaginacion?)

class CatalogoRepositorio(private val api: CatalogoApi, private val registro: RegistroApi) {
    suspend fun facultades(buscar: String?, pagina: Int = 1, todas: Boolean = false) =
        llamarApi({ api.facultades(peticionBusqueda(buscar.orEmpty(), pagina).buscar, if (todas) null else pagina.coerceAtLeast(1), if (todas) 1 else null) }) { PaginaCatalogo(it.data, it.meta) }

    suspend fun clases(buscar: String?, carreraId: Long? = null, facultadId: Long? = null, pagina: Int = 1) =
        llamarApi({ api.clases(peticionBusqueda(buscar.orEmpty(), pagina).buscar, facultadId, carreraId, pagina.coerceAtLeast(1)) }) { PaginaCatalogo(it.data, it.meta) }

    suspend fun carreras() = llamarApi({ registro.carreras() }) { it.data }
    suspend fun crearFacultad(codigo: String, nombre: String) = llamarApi({ api.crearFacultad(FacultadCatalogoPeticion(codigo.trim().uppercase(), nombre.trim())) }) { it.data }
    suspend fun editarFacultad(id: Long, codigo: String, nombre: String) = llamarApi({ api.editarFacultad(id, FacultadCatalogoPeticion(codigo.trim().uppercase(), nombre.trim())) }) { it.data }
    suspend fun eliminarFacultad(id: Long) = llamarApiVacio { api.eliminarFacultad(id) }
    suspend fun crearClase(codigo: String, nombre: String, carrera: Long, facultad: Long) = llamarApi({ api.crearClase(ClaseCatalogoPeticion(codigo.trim().uppercase(), nombre.trim(), carrera, facultad)) }) { it.data }
    suspend fun editarClase(id: Long, codigo: String, nombre: String, carrera: Long, facultad: Long) = llamarApi({ api.editarClase(id, ClaseCatalogoPeticion(codigo.trim().uppercase(), nombre.trim(), carrera, facultad)) }) { it.data }
    suspend fun eliminarClase(id: Long) = llamarApiVacio { api.eliminarClase(id) }

    companion object {
        fun peticionBusqueda(texto: String, pagina: Int): BusquedaCatalogo =
            BusquedaCatalogo(texto.trim().takeIf(String::isNotEmpty), pagina.coerceAtLeast(1))
    }
}

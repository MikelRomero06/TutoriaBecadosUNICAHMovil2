package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.CatalogoApi
import com.example.tutoriamovil2.red.RegistroApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.*

data class PaginaCatalogo<T>(val data: List<T>, val meta: MetaPaginacion?)

class CatalogoRepositorio(private val api: CatalogoApi, private val registro: RegistroApi) {
    suspend fun carrerasAdmin(buscar: String?, pagina: Int = 1, todas: Boolean = false) =
        llamarApi({ api.carreras(peticionBusqueda(buscar.orEmpty(), pagina).buscar, if (todas) null else pagina.coerceAtLeast(1), if (todas) 1 else null) }) { PaginaCatalogo(it.data, it.meta) }

    suspend fun clases(buscar: String?, carreraId: String? = null, pagina: Int = 1) =
        llamarApi({ api.clases(peticionBusqueda(buscar.orEmpty(), pagina).buscar, carreraId, pagina.coerceAtLeast(1)) }) { PaginaCatalogo(it.data, it.meta) }

    suspend fun carreras() = llamarApi({ registro.carreras() }) { it.data }
    suspend fun crearCarrera(codigo: String, nombre: String, facultad: String? = null) = llamarApi({ api.crearCarrera(CarreraCatalogoPeticion(codigo.trim().uppercase(), nombre.trim(), facultad?.trim()?.takeIf(String::isNotEmpty))) }) { it.data }
    suspend fun editarCarrera(id: Long, codigo: String, nombre: String, facultad: String? = null) = llamarApi({ api.editarCarrera(id, CarreraCatalogoPeticion(codigo.trim().uppercase(), nombre.trim(), facultad?.trim()?.takeIf(String::isNotEmpty))) }) { it.data }
    suspend fun eliminarCarrera(id: Long) = llamarApiVacio { api.eliminarCarrera(id) }
    suspend fun crearClase(codigo: String, nombre: String, carrera: Long?) = llamarApi({ api.crearClase(ClaseCatalogoPeticion(codigo.trim().uppercase(), nombre.trim(), carrera)) }) { it.data }
    suspend fun editarClase(id: Long, codigo: String, nombre: String, carrera: Long?) = llamarApi({ api.editarClase(id, ClaseCatalogoPeticion(codigo.trim().uppercase(), nombre.trim(), carrera)) }) { it.data }
    suspend fun eliminarClase(id: Long) = llamarApiVacio { api.eliminarClase(id) }

    companion object {
        fun peticionBusqueda(texto: String, pagina: Int): BusquedaCatalogo =
            BusquedaCatalogo(texto.trim().takeIf(String::isNotEmpty), pagina.coerceAtLeast(1))
    }
}

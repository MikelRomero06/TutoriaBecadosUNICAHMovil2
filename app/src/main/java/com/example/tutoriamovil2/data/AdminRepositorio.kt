package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.AdminApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.AdminResumenDto
import com.example.tutoriamovil2.red.dto.CambioFotoDto
import com.example.tutoriamovil2.red.dto.PostulacionDto
import com.example.tutoriamovil2.red.dto.RechazoPeticion
import com.example.tutoriamovil2.red.dto.BitacoraDto
import com.example.tutoriamovil2.red.dto.CitacionCreadaDto
import com.example.tutoriamovil2.red.dto.CitacionPeticion
import com.example.tutoriamovil2.red.dto.MetaPaginacion
import com.example.tutoriamovil2.red.dto.NoRealizadaDto

/** Página de un listado paginado de Laravel. */
data class PaginaAdmin<T>(val items: List<T>, val meta: MetaPaginacion?) {
    val hayMas: Boolean get() = meta != null && meta.paginaActual < meta.ultimaPagina
}

/** Inicio, aprobaciones y seguimiento del administrador. */
class AdminRepositorio(private val api: AdminApi) {

    suspend fun resumen(): Resultado<AdminResumenDto> =
        llamarApi({ api.resumen() }) { it.data }

    suspend fun postulaciones(): Resultado<List<PostulacionDto>> =
        llamarApi({ api.postulaciones() }) { it.data }

    suspend fun aprobarPostulacion(id: Long): Resultado<Unit> =
        llamarApi({ api.aprobarPostulacion(id) }) { }

    suspend fun rechazarPostulacion(id: Long, motivo: String): Resultado<Unit> =
        llamarApi({ api.rechazarPostulacion(id, RechazoPeticion(motivo)) }) { }

    suspend fun cambiosFoto(): Resultado<List<CambioFotoDto>> =
        llamarApi({ api.cambiosFoto() }) { it.data }

    suspend fun aprobarFoto(id: Long): Resultado<Unit> =
        llamarApi({ api.aprobarFoto(id) }) { }

    suspend fun rechazarFoto(id: Long, motivo: String?): Resultado<Unit> =
        llamarApi({ api.rechazarFoto(id, RechazoPeticion(motivo)) }) { }

    suspend fun noRealizadas(tipo: String?, pagina: Int): Resultado<PaginaAdmin<NoRealizadaDto>> =
        llamarApi({ api.noRealizadas(tipo = tipo, pagina = pagina) }) { PaginaAdmin(it.data, it.meta) }

    suspend fun bitacora(pendientes: Boolean, requiereAtencion: Boolean, pagina: Int): Resultado<PaginaAdmin<BitacoraDto>> =
        llamarApi({
            api.bitacora(
                pendientes = if (pendientes) 1 else null,
                requiereAtencion = if (requiereAtencion) 1 else null,
                pagina = pagina,
            )
        }) { PaginaAdmin(it.data, it.meta) }

    suspend fun citar(peticion: CitacionPeticion): Resultado<CitacionCreadaDto> =
        llamarApi({ api.citar(peticion) }) { it.data }
}

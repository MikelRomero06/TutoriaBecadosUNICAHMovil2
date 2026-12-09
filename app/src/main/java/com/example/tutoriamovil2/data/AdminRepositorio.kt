package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.base.FiltroListado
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
import com.example.tutoriamovil2.red.dto.EdicionAdminDto
import com.example.tutoriamovil2.red.dto.EvaluacionAdminDto
import com.example.tutoriamovil2.red.dto.ResumenTutorDto
import com.example.tutoriamovil2.red.dto.RespuestaSugerenciaPeticion
import com.example.tutoriamovil2.red.dto.SugerenciaDto

/** Página de un listado paginado de Laravel. */
data class PaginaAdmin<T>(val items: List<T>, val meta: MetaPaginacion?) {
    val hayMas: Boolean get() = meta != null && meta.paginaActual < meta.ultimaPagina
}

/** Inicio, aprobaciones y seguimiento del administrador. */
class AdminRepositorio(private val api: AdminApi) {

    suspend fun resumen(facultad: String? = null): Resultado<AdminResumenDto> =
        llamarApi({ api.resumen(facultad) }) { it.data }

    suspend fun postulaciones(pagina: Int = 1, filtro: FiltroListado = FiltroListado()): Resultado<PaginaAdmin<PostulacionDto>> =
        llamarApi({ api.postulaciones(pagina, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) }) { PaginaAdmin(it.data, it.meta) }

    suspend fun aprobarPostulacion(id: Long): Resultado<Unit> =
        llamarApi({ api.aprobarPostulacion(id) }) { }

    suspend fun rechazarPostulacion(id: Long, motivo: String): Resultado<Unit> =
        llamarApi({ api.rechazarPostulacion(id, RechazoPeticion(motivo)) }) { }

    suspend fun cambiosFoto(pagina: Int = 1, filtro: FiltroListado = FiltroListado()): Resultado<PaginaAdmin<CambioFotoDto>> =
        llamarApi({ api.cambiosFoto(pagina, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) }) { PaginaAdmin(it.data, it.meta) }

    suspend fun aprobarFoto(id: Long): Resultado<Unit> =
        llamarApi({ api.aprobarFoto(id) }) { }

    suspend fun rechazarFoto(id: Long, motivo: String?): Resultado<Unit> =
        llamarApi({ api.rechazarFoto(id, RechazoPeticion(motivo)) }) { }

    suspend fun noRealizadas(tipo: String?, pagina: Int, filtro: FiltroListado = FiltroListado()): Resultado<PaginaAdmin<NoRealizadaDto>> =
        llamarApi({ api.noRealizadas(tipo = tipo, pagina = pagina, buscar = filtro.buscarParam, orden = filtro.ordenParam,
                fechas = filtro.fechas()) }) { PaginaAdmin(it.data, it.meta) }

    suspend fun revisarNoRealizada(id: Long): Resultado<NoRealizadaDto> =
        llamarApi({ api.revisarNoRealizada(id) }) { it.data }

    suspend fun bitacora(pendientes: Boolean, requiereAtencion: Boolean, pagina: Int, filtro: FiltroListado = FiltroListado()): Resultado<PaginaAdmin<BitacoraDto>> =
        llamarApi({
            api.bitacora(
                pendientes = if (pendientes) 1 else null,
                requiereAtencion = if (requiereAtencion) 1 else null,
                pagina = pagina,
                buscar = filtro.buscarParam,
                orden = filtro.ordenParam,
                fechas = filtro.fechas(),
            )
        }) { PaginaAdmin(it.data, it.meta) }

    suspend fun citar(peticion: CitacionPeticion): Resultado<CitacionCreadaDto> =
        llamarApi({ api.citar(peticion) }) { it.data }

    suspend fun edicionesPerfil(pagina: Int, filtro: FiltroListado = FiltroListado()): Resultado<PaginaAdmin<EdicionAdminDto>> =
        llamarApi({ api.edicionesPerfil(pagina, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) }) { PaginaAdmin(it.data, it.meta) }

    suspend fun aprobarEdicionPerfil(id: Long): Resultado<Unit> =
        llamarApi({ api.aprobarEdicionPerfil(id) }) { }

    suspend fun rechazarEdicionPerfil(id: Long, motivo: String): Resultado<Unit> =
        llamarApi({ api.rechazarEdicionPerfil(id, RechazoPeticion(motivo)) }) { }

    /** Evaluaciones de una página y el resumen por tutor que viene en la raíz. */
    suspend fun evaluaciones(pagina: Int, filtro: FiltroListado = FiltroListado()): Resultado<Pair<PaginaAdmin<EvaluacionAdminDto>, List<ResumenTutorDto>>> =
        llamarApi({ api.evaluaciones(pagina, filtro.buscarParam, filtro.ordenParam, filtro.fechas()) }) { PaginaAdmin(it.data, it.meta) to it.resumenTutores }

    suspend fun sugerencias(estado: String, tipo: String?, pagina: Int, filtro: FiltroListado = FiltroListado()): Resultado<PaginaAdmin<SugerenciaDto>> =
        llamarApi({ api.sugerencias(estado = estado, tipo = tipo, pagina = pagina, buscar = filtro.buscarParam, orden = filtro.ordenParam,
                fechas = filtro.fechas()) }) { PaginaAdmin(it.data, it.meta) }

    suspend fun tomarSugerencia(id: Long): Resultado<SugerenciaDto> =
        llamarApi({ api.tomarSugerencia(id) }) { it.data }

    suspend fun responderSugerencia(id: Long, respuesta: String): Resultado<SugerenciaDto> =
        llamarApi({ api.responderSugerencia(id, RespuestaSugerenciaPeticion(respuesta)) }) { it.data }
}

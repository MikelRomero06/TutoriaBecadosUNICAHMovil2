package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SugerenciasApi
import com.example.tutoriamovil2.red.dto.MetaPaginacion
import com.example.tutoriamovil2.red.dto.SugerenciaDto
import com.example.tutoriamovil2.red.dto.SugerenciaPeticion

/** Página de envíos propios. */
data class PaginaSugerencias(val items: List<SugerenciaDto>, val meta: MetaPaginacion?) {
    val hayMas: Boolean get() = meta != null && meta.paginaActual < meta.ultimaPagina
}

/** Buzón de sugerencias y quejas del estudiante y del tutor. */
class SugerenciasRepositorio(private val api: SugerenciasApi) {

    suspend fun listar(pagina: Int, filtro: com.example.tutoriamovil2.base.FiltroListado = com.example.tutoriamovil2.base.FiltroListado()): Resultado<PaginaSugerencias> =
        llamarApi({ api.sugerencias(pagina, filtro.comoMapa()) }) { PaginaSugerencias(it.data, it.meta) }

    suspend fun enviar(peticion: SugerenciaPeticion): Resultado<SugerenciaDto> =
        llamarApi({ api.enviar(peticion) }) { it.data }
}

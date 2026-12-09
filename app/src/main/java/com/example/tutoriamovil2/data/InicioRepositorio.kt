package com.example.tutoriamovil2.data

import com.example.tutoriamovil2.red.NotificacionesApi
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CitacionDto
import com.example.tutoriamovil2.red.dto.DispositivoPeticion
import com.example.tutoriamovil2.red.dto.MensajeRespuesta
import com.example.tutoriamovil2.red.dto.NotificacionDto
import com.example.tutoriamovil2.red.dto.ListaNotificacionesRespuesta
import com.example.tutoriamovil2.red.dto.ListaCitacionesRespuesta

/** Citaciones y notificaciones del usuario. */
class InicioRepositorio(private val api: NotificacionesApi) {

    suspend fun notificaciones(pagina: Int = 1, filtro: com.example.tutoriamovil2.base.FiltroListado = com.example.tutoriamovil2.base.FiltroListado()): Resultado<ListaNotificacionesRespuesta> =
        llamarApi({ api.notificaciones(pagina, filtro.comoMapa()) }) { it }

    suspend fun citaciones(pagina: Int = 1, filtro: com.example.tutoriamovil2.base.FiltroListado = com.example.tutoriamovil2.base.FiltroListado()): Resultado<ListaCitacionesRespuesta> =
        llamarApi({ api.citaciones(pagina, filtro.comoMapa()) }) { it }

    /** La pantalla de avisos muestra todo junto; se recorren las páginas hasta un tope. */
    suspend fun todasNotificaciones(filtro: com.example.tutoriamovil2.base.FiltroListado = com.example.tutoriamovil2.base.FiltroListado()): Resultado<List<NotificacionDto>> =
        todasLasPaginas { notificaciones(it, filtro).mapear { r -> r.data to (r.meta?.ultimaPagina ?: 1) } }

    suspend fun todasCitaciones(filtro: com.example.tutoriamovil2.base.FiltroListado = com.example.tutoriamovil2.base.FiltroListado()): Resultado<List<CitacionDto>> =
        todasLasPaginas { citaciones(it, filtro).mapear { r -> r.data to (r.meta?.ultimaPagina ?: 1) } }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> todasLasPaginas(
        pedir: suspend (Int) -> Resultado<Pair<List<T>, Int>>,
    ): Resultado<List<T>> {
        val lista = mutableListOf<T>()
        var pagina = 1
        while (true) {
            when (val res = pedir(pagina)) {
                is Resultado.Exito -> {
                    lista += res.dato.first
                    if (pagina >= res.dato.second || pagina >= TOPE_PAGINAS) return Resultado.Exito(lista)
                    pagina++
                }
                else -> return if (lista.isEmpty()) res as Resultado<List<T>> else Resultado.Exito(lista)
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <A, B> Resultado<A>.mapear(f: (A) -> B): Resultado<B> = when (this) {
        is Resultado.Exito -> Resultado.Exito(f(dato))
        else -> this as Resultado<B>
    }

    suspend fun noLeidas(): Resultado<Int> =
        llamarApi({ api.noLeidas() }) { it.noLeidas }

    suspend fun marcarEnterado(id: Long): Resultado<MensajeRespuesta> =
        llamarApi({ api.marcarEnterado(id) }) { it }

    suspend fun registrarDispositivo(token: String): Resultado<Unit> =
        llamarApi({ api.registrarDispositivo(DispositivoPeticion(token)) }) { }

    suspend fun eliminarDispositivo(token: String): Resultado<Unit> =
        llamarApi({ api.eliminarDispositivo(DispositivoPeticion(token)) }) { }

    suspend fun leerTodas(): Resultado<MensajeRespuesta> =
        llamarApi({ api.leerTodas() }) { it }

    private companion object {
        const val TOPE_PAGINAS = 10
    }
}

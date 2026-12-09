package com.example.tutoriamovil2.Administrador

import androidx.lifecycle.ViewModelStore
import com.example.tutoriamovil2.data.AdminRepositorio
import com.example.tutoriamovil2.red.AdminApi
import com.example.tutoriamovil2.red.dto.ListaBitacoraRespuesta
import com.example.tutoriamovil2.red.dto.ListaNoRealizadasRespuesta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import retrofit2.Response
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
@LooperMode(LooperMode.Mode.PAUSED)
class CargaInicialListadosTest {
    private val llamadas = mutableListOf<Pair<String, List<Any?>>>()
    private val api = Proxy.newProxyInstance(
        AdminApi::class.java.classLoader,
        arrayOf(AdminApi::class.java),
    ) { _, metodo, argumentos ->
        llamadas.add(metodo.name to argumentos!!.dropLast(1))
        when (metodo.name) {
            "bitacora" -> Response.success(ListaBitacoraRespuesta(emptyList(), null))
            "noRealizadas" -> Response.success(ListaNoRealizadasRespuesta(emptyList(), null))
            else -> error("Llamada no prevista: ${metodo.name}")
        }
    } as AdminApi

    @Test
    fun `bitacora carga desde el constructor con el filtro inicial`() {
        val modelo = AdminBitacoraViewModel(RuntimeEnvironment.getApplication(), AdminRepositorio(api))
        val almacen = ViewModelStore().apply { put("bitacora", modelo) }
        try {
            assertEquals(EstadoLista.Vacio, modelo.estado.value)
            assertEquals(listOf("bitacora" to listOf(null, null, 1, null, "desc", emptyMap<String, String>())), llamadas)
        } finally {
            almacen.clear()
        }
    }

    @Test
    fun `no realizadas carga desde el constructor con el filtro inicial`() {
        val modelo = AdminNoRealizadasViewModel(RuntimeEnvironment.getApplication(), AdminRepositorio(api))
        val almacen = ViewModelStore().apply { put("noRealizadas", modelo) }
        try {
            assertEquals(EstadoLista.Vacio, modelo.estado.value)
            assertEquals(listOf("noRealizadas" to listOf(null, null, 1, null, "desc", emptyMap<String, String>())), llamadas)
        } finally {
            almacen.clear()
        }
    }
}

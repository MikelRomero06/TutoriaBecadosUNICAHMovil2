package com.example.tutoriamovil2.red

import android.content.Context
import com.example.tutoriamovil2.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Arma Retrofit una sola vez y expone las APIs. */
object ApiCliente {

    @Volatile
    private var retrofit: Retrofit? = null

    @Volatile
    private var authApi: AuthApi? = null

    @Volatile
    private var registroApi: RegistroApi? = null

    @Volatile
    private var tutoriasApi: TutoriasApi? = null
    private var adminApi: AdminApi? = null

    @Volatile
    private var catalogoApi: CatalogoApi? = null

    @Volatile
    private var notificacionesApi: NotificacionesApi? = null

    @Volatile
    private var disponibilidadApi: DisponibilidadApi? = null

    @Volatile
    private var perfilApi: PerfilApi? = null

    @Volatile
    private var cuentaApi: CuentaApi? = null

    @Volatile
    private var sugerenciasApi: SugerenciasApi? = null

    @Volatile
    private var httpClient: OkHttpClient? = null

    /** Cliente OkHttp compartido (mismos timeouts e interceptores); sirve para descargar imágenes. */
    fun http(context: Context): OkHttpClient {
        return httpClient ?: synchronized(this) {
            httpClient ?: construirCliente(context.applicationContext).also { httpClient = it }
        }
    }

    fun auth(context: Context): AuthApi {
        return authApi ?: synchronized(this) {
            authApi ?: retrofit(context).create(AuthApi::class.java).also { authApi = it }
        }
    }

    fun registro(context: Context): RegistroApi {
        return registroApi ?: synchronized(this) {
            registroApi ?: retrofit(context).create(RegistroApi::class.java).also { registroApi = it }
        }
    }

    private fun retrofit(context: Context): Retrofit {
        return retrofit ?: synchronized(this) {
            retrofit ?: construir(context.applicationContext).also { retrofit = it }
        }
    }

    fun tutorias(context: Context): TutoriasApi {
        return tutoriasApi ?: synchronized(this) {
            tutoriasApi ?: retrofit(context).create(TutoriasApi::class.java).also { tutoriasApi = it }
        }
    }

    fun admin(context: Context): AdminApi {
        return adminApi ?: synchronized(this) {
            adminApi ?: retrofit(context).create(AdminApi::class.java).also { adminApi = it }
        }
    }

    fun catalogo(context: Context): CatalogoApi {
        return catalogoApi ?: synchronized(this) {
            catalogoApi ?: retrofit(context).create(CatalogoApi::class.java).also { catalogoApi = it }
        }
    }

    fun notificaciones(context: Context): NotificacionesApi {
        return notificacionesApi ?: synchronized(this) {
            notificacionesApi ?: retrofit(context).create(NotificacionesApi::class.java).also { notificacionesApi = it }
        }
    }

    fun disponibilidad(context: Context): DisponibilidadApi {
        return disponibilidadApi ?: synchronized(this) {
            disponibilidadApi ?: retrofit(context).create(DisponibilidadApi::class.java).also { disponibilidadApi = it }
        }
    }

    fun perfil(context: Context): PerfilApi {
        return perfilApi ?: synchronized(this) {
            perfilApi ?: retrofit(context).create(PerfilApi::class.java).also { perfilApi = it }
        }
    }

    fun cuenta(context: Context): CuentaApi {
        return cuentaApi ?: synchronized(this) {
            cuentaApi ?: retrofit(context).create(CuentaApi::class.java).also { cuentaApi = it }
        }
    }

    fun sugerencias(context: Context): SugerenciasApi {
        return sugerenciasApi ?: synchronized(this) {
            sugerenciasApi ?: retrofit(context).create(SugerenciasApi::class.java).also { sugerenciasApi = it }
        }
    }

    private fun construir(context: Context): Retrofit {
        return Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(http(context))
            .addConverterFactory(GsonConverterFactory.create(com.google.gson.GsonBuilder().serializeNulls().create()))
            .build()
    }

    private fun construirCliente(context: Context): OkHttpClient {
        // Deja el almacén de token listo antes de que el interceptor lo consulte.
        SesionStore.cargar(context)

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor())
            .addInterceptor(SesionExpiradaInterceptor())
            .addInterceptor(logging)
            .build()
    }
}

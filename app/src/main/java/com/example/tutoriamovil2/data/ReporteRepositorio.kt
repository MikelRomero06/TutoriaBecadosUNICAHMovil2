package com.example.tutoriamovil2.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.tutoriamovil2.red.AdminApi
import com.example.tutoriamovil2.red.Enlaces
import com.example.tutoriamovil2.red.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Archivo de reporte ya guardado en el teléfono. */
data class ArchivoReporte(val uri: Uri, val nombre: String, val mime: String, val enDescargas: Boolean)

/** Descarga `admin/reportes/{tipo}` con el token de la sesión y lo guarda en Descargas. */
class ReporteRepositorio(private val api: AdminApi, private val contexto: Context) {

    suspend fun descargar(
        tipo: String,
        formato: String,
        filtros: Map<String, String> = emptyMap(),
    ): Resultado<ArchivoReporte> = withContext(Dispatchers.IO) {
        val parametros = Enlaces.parametrosReporte(formato, filtros)
        var fallo: String? = null
        val resultado = llamarApi({ api.reporte(tipo, parametros) }) { cuerpo ->
            try {
                guardar(cuerpo, tipo, formato)
            } catch (_: Exception) {
                fallo = "No se pudo guardar el archivo en el teléfono."
                null
            }
        }
        when {
            resultado is Resultado.Exito && resultado.dato != null -> Resultado.Exito(resultado.dato)
            resultado is Resultado.Exito -> Resultado.ErrorApi(0, fallo ?: MensajesApi.INESPERADO)
            else -> resultado as Resultado<ArchivoReporte>
        }
    }

    fun guardarImagen(bitmap: android.graphics.Bitmap, titulo: String): ArchivoReporte {
        val bytes = java.io.ByteArrayOutputStream().use { salida ->
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, salida))
            salida.toByteArray()
        }
        val marca = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val limpio = titulo.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-').take(70).ifBlank { "grafica" }
        val nombre = "$limpio-$marca.png"
        return bytes.toResponseBody("image/png".toMediaType()).use {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) guardarEnDescargas(it, nombre, "image/png")
            else guardarEnCarpetaApp(it, nombre, "image/png")
        }
    }

    private fun guardar(cuerpo: ResponseBody, tipo: String, formato: String): ArchivoReporte {
        val marca = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val nombre = Enlaces.nombreArchivo(tipo, formato, marca, null)
        val mime = Enlaces.tipoMime(formato)
        return cuerpo.use {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) guardarEnDescargas(it, nombre, mime)
            else guardarEnCarpetaApp(it, nombre, mime)
        }
    }

    private fun guardarEnDescargas(cuerpo: ResponseBody, nombre: String, mime: String): ArchivoReporte {
        val resolver = contexto.contentResolver
        val valores = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, nombre)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
            ?: throw java.io.IOException("Sin acceso a Descargas")
        try {
            resolver.openOutputStream(uri)!!.use { salida -> cuerpo.byteStream().copyTo(salida) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return ArchivoReporte(uri, nombre, mime, enDescargas = true)
    }

    /** Antes de Android 10 no se puede escribir en Descargas sin permiso extra: se usa la carpeta de la app. */
    private fun guardarEnCarpetaApp(cuerpo: ResponseBody, nombre: String, mime: String): ArchivoReporte {
        val carpeta = contexto.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: contexto.filesDir
        carpeta.mkdirs()
        val archivo = File(carpeta, nombre)
        archivo.outputStream().use { salida -> cuerpo.byteStream().copyTo(salida) }
        val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo)
        return ArchivoReporte(uri, nombre, mime, enDescargas = false)
    }
}

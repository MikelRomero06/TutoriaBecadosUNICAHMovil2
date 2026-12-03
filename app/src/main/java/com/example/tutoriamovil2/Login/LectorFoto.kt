package com.example.tutoriamovil2.Login

import android.content.Context
import android.net.Uri
import com.example.tutoriamovil2.data.FotoElegida

/** Resultado de leer la imagen que eligió la persona. */
sealed class LecturaFoto {
    class Ok(val foto: FotoElegida) : LecturaFoto()
    class Error(val mensaje: String) : LecturaFoto()
}

/** Lee la foto elegida y valida el peso (máximo 4 MB, como pide el servidor). */
object LectorFoto {

    private const val MAX_BYTES = 4 * 1024 * 1024

    private fun java.io.InputStream.readBytesLimitados(): ByteArray {
        val salida = java.io.ByteArrayOutputStream()
        val bloque = ByteArray(8192)
        while (salida.size() <= MAX_BYTES) {
            val leidos = read(bloque, 0, minOf(bloque.size, MAX_BYTES + 1 - salida.size()))
            if (leidos < 0) break
            salida.write(bloque, 0, leidos)
        }
        return salida.toByteArray()
    }

    fun leer(context: Context, uri: Uri): LecturaFoto {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val bytes = try {
            resolver.openInputStream(uri)?.use { it.readBytesLimitados() }
        } catch (_: Exception) {
            null
        }
        if (bytes == null) return LecturaFoto.Error(context.getString(com.example.tutoriamovil2.R.string.foto_error_lectura))
        if (bytes.size > MAX_BYTES) return LecturaFoto.Error(context.getString(com.example.tutoriamovil2.R.string.foto_error_peso))
        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        return LecturaFoto.Ok(FotoElegida(bytes, "foto_perfil.$extension", mime))
    }
}

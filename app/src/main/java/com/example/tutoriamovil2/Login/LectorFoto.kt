package com.example.tutoriamovil2.Login

import android.content.Context
import android.net.Uri
import com.example.tutoriamovil2.data.FotoElegida

/** Resultado de leer la imagen que eligió la persona. */
sealed class LecturaFoto {
    class Ok(val foto: FotoElegida) : LecturaFoto()
    class Error(val mensaje: String) : LecturaFoto()
}

/** Lee la foto elegida y valida el peso (máximo 5 MB, como pide el servidor). */
object LectorFoto {

    private const val MAX_BYTES = 5 * 1024 * 1024

    fun leer(context: Context, uri: Uri): LecturaFoto {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val bytes = try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
        if (bytes == null) return LecturaFoto.Error("No se pudo leer la imagen. Probá con otra.")
        if (bytes.size > MAX_BYTES) return LecturaFoto.Error("La imagen no puede pesar más de 5 MB.")
        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        return LecturaFoto.Ok(FotoElegida(bytes, "foto_perfil.$extension", mime))
    }
}

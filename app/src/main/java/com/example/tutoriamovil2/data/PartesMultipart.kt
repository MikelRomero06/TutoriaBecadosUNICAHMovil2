package com.example.tutoriamovil2.data

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/** Foto ya leída del teléfono, lista para mandarse en un `multipart/form-data`. */
class FotoElegida(val bytes: ByteArray, val nombre: String, val mime: String)

/** Parte de texto plano para un campo de un formulario multipart. */
fun parteTexto(valor: String): RequestBody = valor.toRequestBody("text/plain".toMediaTypeOrNull())

/** Parte de archivo para el campo `foto`. */
fun parteFoto(foto: FotoElegida): MultipartBody.Part =
    MultipartBody.Part.createFormData("foto", foto.nombre, foto.bytes.toRequestBody(foto.mime.toMediaTypeOrNull()))

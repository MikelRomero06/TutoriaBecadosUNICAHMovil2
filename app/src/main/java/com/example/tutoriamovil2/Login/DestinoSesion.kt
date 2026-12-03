package com.example.tutoriamovil2.Login

import android.app.Activity
import com.example.tutoriamovil2.Administrador.Administrador
import com.example.tutoriamovil2.Estudiante.Estudiante
import com.example.tutoriamovil2.Tutor.Tutor
import com.example.tutoriamovil2.red.dto.UsuarioDto

fun UsuarioDto.actividadDeInicio(): Class<out Activity> = when {
    rol.equals("ADMIN", ignoreCase = true) -> Administrador::class.java
    rol.equals("VALIDADOR", ignoreCase = true) -> com.example.tutoriamovil2.Validador.Validador::class.java
    esTutorAprobado -> Tutor::class.java
    else -> Estudiante::class.java
}

fun UsuarioDto.destinoSesion(): String = when {
    rol.equals("ADMIN", ignoreCase = true) -> "admin"
    rol.equals("VALIDADOR", ignoreCase = true) -> "validador"
    esTutorAprobado -> "tutor"
    else -> "estudiante"
}

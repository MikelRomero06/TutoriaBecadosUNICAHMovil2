package com.example.tutoriamovil2.Login

import android.app.Activity
import com.example.tutoriamovil2.Administrador.Administrador
import com.example.tutoriamovil2.Estudiante.Estudiante
import com.example.tutoriamovil2.Tutor.Tutor
import com.example.tutoriamovil2.red.dto.UsuarioDto

/**
 * Pantalla de inicio según el usuario. En el servidor el rol solo puede ser ESTUDIANTE o ADMIN;
 * ser tutor se guarda aparte: es un estudiante cuya postulación fue aprobada (`es_tutor_aprobado`).
 */
fun UsuarioDto.actividadDeInicio(): Class<out Activity> = when {
    rol.equals("ADMIN", ignoreCase = true) -> Administrador::class.java
    esTutorAprobado -> Tutor::class.java
    else -> Estudiante::class.java
}

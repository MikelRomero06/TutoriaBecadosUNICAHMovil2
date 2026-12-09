package com.example.tutoriamovil2.graficas

import com.example.tutoriamovil2.red.dto.PuntoNombreDto
import com.example.tutoriamovil2.red.dto.PuntoSemanaDto
import com.example.tutoriamovil2.red.dto.TutorMesDto
import com.example.tutoriamovil2.red.dto.TutorPorClaseDto

/** Estados de tutoría: color y nombre por estado, tal como en la web. */
fun List<PuntoNombreDto>.comoEstados(): List<PuntoGrafica> = map {
    PuntoGrafica(Paleta.etiquetaEstado(it.nombre), it.total, Paleta.colorEstado(it.nombre))
}

/** Carreras, materias u otra lista por nombre: un color de la paleta por posición. */
fun List<PuntoNombreDto>.comoCategorias(sinNombre: String = "Sin dato"): List<PuntoGrafica> =
    mapIndexed { i, p -> PuntoGrafica(p.nombre?.takeIf(String::isNotBlank) ?: sinNombre, p.total, Paleta.colorCategoria(i)) }

/** Semanas ("dd/MM"): una sola serie, así que un solo color. */
fun List<PuntoSemanaDto>.comoSemanas(): List<PuntoGrafica> =
    map { PuntoGrafica(it.semana.orEmpty(), it.total, Paleta.colorCategoria(0)) }

/** Meses ("2026-07" pasa a "Jul"). */
fun List<TutorMesDto>.comoMeses(): List<PuntoGrafica> =
    map { PuntoGrafica(CalculoGraficas.mesCorto(it.mes.orEmpty()), it.total, Paleta.colorCategoria(0)) }

/** Completadas por clase: un color por materia. */
fun List<TutorPorClaseDto>.comoClases(): List<PuntoGrafica> =
    mapIndexed { i, c -> PuntoGrafica(c.materia.nombre, c.completadas, Paleta.colorCategoria(i)) }

fun List<PuntoNombreDto>.comoResultados(): List<PuntoGrafica> = map {
    val color = when (it.nombre) {
        "Realizadas" -> 0xFF168A65.toInt()
        "Canceladas" -> 0xFFB66A08.toInt()
        "Rechazadas" -> 0xFFBD3F62.toInt()
        else -> 0xFF64748B.toInt()
    }
    PuntoGrafica(it.nombre.orEmpty(), it.total, color)
}

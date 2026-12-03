package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemEvaluacionAdminBinding
import com.example.tutoriamovil2.databinding.ItemResumenTutorBinding
import com.example.tutoriamovil2.red.dto.EvaluacionAdminDto
import com.example.tutoriamovil2.red.dto.ResumenTutorDto
import java.util.Locale

/** Resumen por tutor arriba y evaluaciones debajo, en una sola lista. */
class EvaluacionAdminAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private sealed class Fila {
        data class Titulo(@StringRes val texto: Int) : Fila()
        data class Resumen(val dato: ResumenTutorDto) : Fila()
        data class Evaluacion(val dato: EvaluacionAdminDto) : Fila()
    }

    private var filas: List<Fila> = emptyList()

    fun entregar(contenido: EvaluacionesContenido) {
        val nuevas = mutableListOf<Fila>()
        if (contenido.resumen.isNotEmpty()) {
            nuevas += Fila.Titulo(R.string.admin_evaluaciones_resumen)
            nuevas += contenido.resumen.map { Fila.Resumen(it) }
        }
        nuevas += Fila.Titulo(R.string.admin_evaluaciones_lista)
        nuevas += contenido.evaluaciones.map { Fila.Evaluacion(it) }
        filas = nuevas
        notifyDataSetChanged()
    }

    override fun getItemCount() = filas.size

    override fun getItemViewType(position: Int) = when (filas[position]) {
        is Fila.Titulo -> TIPO_TITULO
        is Fila.Resumen -> TIPO_RESUMEN
        is Fila.Evaluacion -> TIPO_EVALUACION
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflador = LayoutInflater.from(parent.context)
        return when (viewType) {
            TIPO_TITULO -> object : RecyclerView.ViewHolder(inflador.inflate(R.layout.item_seccion_titulo, parent, false)) {}
            TIPO_RESUMEN -> ResumenVH(ItemResumenTutorBinding.inflate(inflador, parent, false))
            else -> EvaluacionVH(ItemEvaluacionAdminBinding.inflate(inflador, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val ctx = holder.itemView.context
        when (val fila = filas[position]) {
            is Fila.Titulo -> (holder.itemView as TextView).setText(fila.texto)
            is Fila.Resumen -> (holder as ResumenVH).b.apply {
                tvNombre.text = fila.dato.tutor
                tvDetalle.text = ctx.getString(
                    R.string.admin_evaluaciones_detalle_tutor,
                    String.format(Locale.US, "%.1f", fila.dato.promedio),
                    fila.dato.cantidad,
                )
            }
            is Fila.Evaluacion -> (holder as EvaluacionVH).b.apply {
                val e = fila.dato
                tvTitulo.text = e.tutor.name?.ifBlank { null } ?: ctx.getString(R.string.admin_sin_nombre)
                tvPuntuacion.text = ctx.getString(R.string.admin_evaluaciones_puntos, e.puntuacion)
                val partes = listOfNotNull(e.materia.nombre?.ifBlank { null }, fechaHoraIso(e.creadaEn).ifBlank { null })
                tvSubtitulo.text = ctx.getString(
                    R.string.admin_evaluaciones_sub,
                    e.estudiante.name?.ifBlank { null } ?: ctx.getString(R.string.admin_sin_nombre),
                    partes.joinToString(" · "),
                )
                tvComentario.text = e.comentario?.ifBlank { null } ?: ctx.getString(R.string.admin_evaluaciones_sin_comentario)
            }
        }
    }

    private class ResumenVH(val b: ItemResumenTutorBinding) : RecyclerView.ViewHolder(b.root)
    private class EvaluacionVH(val b: ItemEvaluacionAdminBinding) : RecyclerView.ViewHolder(b.root)

    private companion object {
        const val TIPO_TITULO = 0
        const val TIPO_RESUMEN = 1
        const val TIPO_EVALUACION = 2
    }
}

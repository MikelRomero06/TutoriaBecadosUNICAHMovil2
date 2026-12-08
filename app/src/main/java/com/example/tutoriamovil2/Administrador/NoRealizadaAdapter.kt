package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemNoRealizadaBinding
import com.example.tutoriamovil2.red.dto.NoRealizadaDto

/** Tutorías no realizadas: tipo, partes, motivos y los botones para citar y marcar revisado. */
class NoRealizadaAdapter(
    private val onCitar: (NoRealizadaDto) -> Unit,
    private val onRevisar: (NoRealizadaDto) -> Unit,
) : ListAdapter<NoRealizadaDto, NoRealizadaAdapter.VH>(Diferencia) {

    class VH(val b: ItemNoRealizadaBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemNoRealizadaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context
        val b = holder.b
        val tutoria = item.tutoria
        val sinNombre = ctx.getString(R.string.admin_sin_nombre)

        val fecha = fechaHoraTutoria(tutoria).ifBlank { fechaHoraIso(item.creadaEn) }
        val materia = tutoria?.materia?.nombre?.ifBlank { null }
        b.tvFechaMateria.text =
            if (materia == null) fecha else ctx.getString(R.string.admin_nr_fecha_materia, fecha, materia)

        val (textoTipo, esAmbar) = when (item.tipo) {
            "CANCELADA_TUTOR" -> R.string.admin_nr_tipo_cancelada_tutor to false
            "CANCELADA_ESTUDIANTE" -> R.string.admin_nr_tipo_cancelada_estudiante to false
            "NO_ASISTIO_ESTUDIANTE" -> R.string.admin_nr_tipo_no_asistio_estudiante to false
            "NO_ASISTIO_TUTOR" -> R.string.admin_nr_tipo_no_asistio_tutor to false
            else -> R.string.admin_nr_tipo_sin_confirmar to true
        }
        b.tvTipo.setText(textoTipo)
        b.tvTipo.setBackgroundResource(if (esAmbar) R.drawable.bg_badge_amber else R.drawable.bg_badge_red)
        b.tvTipo.setTextColor(ContextCompat.getColor(ctx, if (esAmbar) R.color.warning_text else R.color.error))

        if (item.revisado) {
            b.tvRevision.setText(R.string.admin_nr_revisado)
            b.tvRevision.setBackgroundResource(R.drawable.bg_pill_blue)
            b.tvRevision.setTextColor(ContextCompat.getColor(ctx, R.color.primary))
        } else {
            b.tvRevision.setText(R.string.admin_nr_sin_revisar)
            b.tvRevision.setBackgroundResource(R.drawable.bg_badge_amber)
            b.tvRevision.setTextColor(ContextCompat.getColor(ctx, R.color.warning_text))
        }

        b.tvPartes.text = ctx.getString(
            R.string.admin_nr_partes,
            tutoria?.tutor?.name?.ifBlank { null } ?: sinNombre,
            tutoria?.estudiante?.name?.ifBlank { null } ?: sinNombre,
        )

        val categoria = item.categoriaMotivo?.ifBlank { null }
        b.tvCategoria.isVisible = categoria != null
        b.tvCategoria.text = categoria?.let { ctx.getString(R.string.admin_nr_categoria, it) }

        b.tvMotivoAdmin.text = item.motivoParaAdmin?.ifBlank { null } ?: "—"

        // Sin motivo para la otra persona se oculta la caja entera, con su etiqueta.
        val contraparte = item.motivoParaContraparte?.ifBlank { null }
        (b.tvLblContraparte.parent as View).isVisible = contraparte != null
        b.tvLblContraparte.setText(R.string.admin_nr_motivo_contraparte)
        b.tvMotivoContraparte.text = contraparte

        // La API no tiene historial por caso; "Marcar revisado" sí (como en la web).
        b.btnRevisado.isVisible = !item.revisado
        b.btnRevisado.setOnClickListener { onRevisar(item) }
        b.btnHistorial.isVisible = false
        b.btnCitar.setOnClickListener { onCitar(item) }
    }

    private object Diferencia : DiffUtil.ItemCallback<NoRealizadaDto>() {
        override fun areItemsTheSame(a: NoRealizadaDto, b: NoRealizadaDto) = a.id == b.id
        override fun areContentsTheSame(a: NoRealizadaDto, b: NoRealizadaDto) = a == b
    }
}

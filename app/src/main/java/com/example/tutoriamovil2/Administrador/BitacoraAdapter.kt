package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemBitacoraBinding
import com.example.tutoriamovil2.red.dto.BitacoraDto

/** Eventos de la bitácora: fecha, aviso de atención, detalle con el actor y botón para citar. */
class BitacoraAdapter(
    private val onCitar: (BitacoraDto) -> Unit,
) : ListAdapter<BitacoraDto, BitacoraAdapter.VH>(Diferencia) {

    class VH(val b: ItemBitacoraBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemBitacoraBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context
        val b = holder.b

        b.tvEvento.text = nombreEvento(ctx, item.tipoEvento)
        b.tvFecha.text = fechaHoraIso(item.creadaEn)
        b.tvAtencion.isVisible = item.requiereAtencion && !item.revisado

        val actor = item.actor?.name?.ifBlank { null }
        // Algunos eventos guardan el mismo código como detalle; no se repite bajo el título.
        val detalle = item.detalle?.ifBlank { null }
            ?.takeUnless { it.equals(item.tipoEvento, ignoreCase = true) }
            .orEmpty()
        b.tvDetalle.text =
            if (actor == null) detalle
            else if (detalle.isEmpty()) actor
            else ctx.getString(R.string.admin_bitacora_detalle, detalle, actor)

        // La API todavía no tiene endpoint para marcar revisado. Citar solo si hay una persona.
        b.btnRevisado.isVisible = false
        b.btnCitar.isVisible = item.actor != null
        b.btnCitar.setOnClickListener { onCitar(item) }
    }

    private object Diferencia : DiffUtil.ItemCallback<BitacoraDto>() {
        override fun areItemsTheSame(a: BitacoraDto, b: BitacoraDto) = a.id == b.id
        override fun areContentsTheSame(a: BitacoraDto, b: BitacoraDto) = a == b
    }
}

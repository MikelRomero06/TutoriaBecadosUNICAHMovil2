package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemAprobacionPostulacionBinding
import com.example.tutoriamovil2.red.dto.PostulacionDto

/** Postulaciones a tutor pendientes. Rechazar exige escribir el motivo. */
class PostulacionAprobacionAdapter(
    private val onAprobar: (PostulacionDto) -> Unit,
    private val onRechazar: (PostulacionDto, String) -> Unit,
    private val mostrarFoto: (ImageView, String?) -> Unit,
) : ListAdapter<PostulacionDto, PostulacionAprobacionAdapter.VH>(Diferencia) {

    /** Mientras se envía una acción se bloquean los botones de todas las tarjetas. */
    var bloqueado = false
        set(valor) {
            field = valor
            notifyItemRangeChanged(0, itemCount, PAYLOAD_BLOQUEO)
        }

    class VH(val b: ItemAprobacionPostulacionBinding) : RecyclerView.ViewHolder(b.root) {
        /** Para borrar el motivo escrito si la vista se reutiliza con otra postulación. */
        var idMostrado: Long = -1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val holder = VH(ItemAprobacionPostulacionBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        holder.b.etMotivo.doAfterTextChanged { holder.b.tilMotivo.error = null }
        return holder
    }

    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(PAYLOAD_BLOQUEO)) {
            actualizarBotones(holder)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val postulacion = getItem(position)
        val ctx = holder.itemView.context
        val usuario = postulacion.postulante

        if (holder.idMostrado != postulacion.id) {
            holder.b.etMotivo.setText("")
            holder.b.tilMotivo.error = null
            holder.idMostrado = postulacion.id
        }

        val nombre = usuario?.name?.ifBlank { null } ?: ctx.getString(R.string.admin_sin_nombre)
        val carrera = usuario?.nombreCarrera?.ifBlank { null }
        holder.b.tvTitulo.setText(R.string.admin_postulacion_titulo)
        holder.b.tvSubtitulo.text =
            if (carrera == null) nombre else ctx.getString(R.string.admin_postulacion_subtitulo, nombre, carrera)

        val materias = postulacion.materias.orEmpty().mapNotNull { it.nombre?.ifBlank { null } }
        holder.b.tvMaterias.text =
            if (materias.isEmpty()) ctx.getString(R.string.admin_postulacion_sin_materias)
            else ctx.getString(R.string.admin_postulacion_materias, materias.joinToString(", "))

        mostrarFoto(holder.b.ivFoto, usuario?.fotoUrl)

        holder.b.btnAprobar.setOnClickListener { onAprobar(postulacion) }
        holder.b.btnRechazar.setOnClickListener {
            val motivo = holder.b.etMotivo.text?.toString().orEmpty().trim()
            if (motivo.length !in 10..500) {
                holder.b.tilMotivo.error = ctx.getString(R.string.rechazo_longitud)
            } else {
                // Un solo diálogo a la vez: dos toques rápidos no deben rechazar dos veces.
                val boton = holder.b.btnRechazar
                if (boton.getTag(R.id.confirmacion_pendiente) != null) return@setOnClickListener
                val dialogo = com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx)
                    .setTitle(R.string.admin_rechazo_confirmar)
                    .setMessage(R.string.admin_rechazo_mensaje)
                    .setNegativeButton(R.string.volver, null)
                    .setPositiveButton(R.string.admin_rechazar) { _, _ -> if (!bloqueado) onRechazar(postulacion, motivo) }
                    .create()
                boton.setTag(R.id.confirmacion_pendiente, dialogo)
                dialogo.setOnDismissListener { boton.setTag(R.id.confirmacion_pendiente, null) }
                dialogo.show()
            }
        }
        holder.b.etMotivo.setOnEditorActionListener { _, accion, _ ->
            if (accion == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                if (holder.b.btnRechazar.isEnabled) holder.b.btnRechazar.performClick()
                true
            } else false
        }
        actualizarBotones(holder)
    }

    private fun actualizarBotones(holder: VH) {
        holder.b.btnAprobar.isEnabled = !bloqueado
        holder.b.btnRechazar.isEnabled = !bloqueado
    }

    private object Diferencia : DiffUtil.ItemCallback<PostulacionDto>() {
        override fun areItemsTheSame(a: PostulacionDto, b: PostulacionDto) = a.id == b.id
        override fun areContentsTheSame(a: PostulacionDto, b: PostulacionDto) = a == b
    }

    private companion object {
        const val PAYLOAD_BLOQUEO = "bloqueo"
    }
}

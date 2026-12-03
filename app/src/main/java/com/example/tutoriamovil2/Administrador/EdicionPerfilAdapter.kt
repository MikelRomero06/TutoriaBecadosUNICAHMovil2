package com.example.tutoriamovil2.Administrador

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemEdicionPerfilBinding
import com.example.tutoriamovil2.red.dto.EdicionAdminDto

/** Solicitudes de edición de perfil. Rechazar exige escribir el motivo. */
class EdicionPerfilAdapter(
    private val onAprobar: (EdicionAdminDto) -> Unit,
    private val onRechazar: (EdicionAdminDto, String) -> Unit,
    private val mostrarFoto: (ImageView, String?) -> Unit,
) : ListAdapter<EdicionAdminDto, EdicionPerfilAdapter.VH>(Diferencia) {

    var bloqueado = false
        set(valor) {
            field = valor
            notifyItemRangeChanged(0, itemCount, PAYLOAD_BLOQUEO)
        }

    class VH(val b: ItemEdicionPerfilBinding) : RecyclerView.ViewHolder(b.root) {
        var idMostrado: Long = -1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val holder = VH(ItemEdicionPerfilBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        holder.b.etMotivo.doAfterTextChanged { holder.b.tilMotivo.error = null }
        return holder
    }

    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(PAYLOAD_BLOQUEO)) actualizarBotones(holder) else super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val solicitud = getItem(position)
        val ctx = holder.itemView.context
        val usuario = solicitud.usuario
        if (holder.idMostrado != solicitud.id) {
            holder.b.etMotivo.setText("")
            holder.b.tilMotivo.error = null
            holder.idMostrado = solicitud.id
        }
        holder.b.tvTitulo.text = usuario?.name?.ifBlank { null } ?: ctx.getString(R.string.admin_sin_nombre)
        val partes = listOfNotNull(
            usuario?.numeroCuenta?.ifBlank { null },
            usuario?.carrera?.nombre?.ifBlank { null },
            fechaHoraIso(solicitud.creadaEn).ifBlank { null },
        )
        holder.b.tvSubtitulo.text = partes.joinToString(" · ")
        holder.b.tvCambios.text = solicitud.cambios.orEmpty().entries.joinToString("\n") { (campo, cambio) ->
            ctx.getString(R.string.admin_ediciones_cambio, nombreCampo(ctx, campo), valor(ctx, cambio.antes), valor(ctx, cambio.despues))
        }
        holder.b.tvMotivoPedido.text = ctx.getString(R.string.admin_ediciones_motivo, solicitud.motivo.orEmpty())
        mostrarFoto(holder.b.ivFoto, usuario?.fotoUrl)
        holder.b.btnAprobar.setOnClickListener { onAprobar(solicitud) }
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
                    .setPositiveButton(R.string.admin_rechazar) { _, _ -> if (!bloqueado) onRechazar(solicitud, motivo) }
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

    private fun nombreCampo(ctx: Context, campo: String): String = when (campo) {
        "name" -> ctx.getString(R.string.admin_campo_name)
        "numero_cuenta" -> ctx.getString(R.string.admin_campo_numero_cuenta)
        "carrera_id" -> ctx.getString(R.string.admin_campo_carrera_id)
        "campus_id" -> ctx.getString(R.string.admin_campo_campus_id)
        else -> campo
    }

    /** Gson lee los ids como Double; se muestran sin decimales. */
    private fun valor(ctx: Context, v: Any?): String = when (v) {
        null -> ctx.getString(R.string.admin_valor_vacio)
        is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        else -> v.toString().ifBlank { ctx.getString(R.string.admin_valor_vacio) }
    }

    private fun actualizarBotones(holder: VH) {
        holder.b.btnAprobar.isEnabled = !bloqueado
        holder.b.btnRechazar.isEnabled = !bloqueado
    }

    private object Diferencia : DiffUtil.ItemCallback<EdicionAdminDto>() {
        override fun areItemsTheSame(a: EdicionAdminDto, b: EdicionAdminDto) = a.id == b.id
        override fun areContentsTheSame(a: EdicionAdminDto, b: EdicionAdminDto) = a == b
    }

    private companion object {
        const val PAYLOAD_BLOQUEO = "bloqueo"
    }
}

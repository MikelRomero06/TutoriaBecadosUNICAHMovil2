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

/** Eventos de la bitacora: fecha, aviso de atenciÃ³n, detalle con el actor y boton para citar. */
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

        b.tvEvento.text = nombreEvento(ctx, item.tipoEvento).ifBlank { "Actividad registrada" }
        b.tvFecha.text = fechaHoraIso(item.creadaEn)
        b.tvAtencion.isVisible = item.requiereAtencion && !item.revisado

        val actor = item.actor?.name?.ifBlank { null }
        // Algunos eventos guardan el mismo cÃ³digo como detalle; no se repite bajo el tÃ­tulo.
        val detalle = item.detalle?.ifBlank { null }
            ?.takeUnless { it.equals(item.tipoEvento, ignoreCase = true) }
            .orEmpty()
        b.tvDetalle.text = detalle
        b.tvDetalle.isVisible = detalle.isNotEmpty()
        b.tvActor.text = actor ?: "Sin usuario identificado"
        val tipo = item.tipoEvento.orEmpty().uppercase(java.util.Locale.ROOT)
        val (etiqueta, color, icono) = when (tipo) {
            "CITACION_CREADA" -> Triple("CITACIÓN", "#1240B5", R.drawable.ic_nr_calendar)
            "TUTORIA_RESERVADA" -> Triple("RESERVA", "#946800", R.drawable.ic_nr_calendar)
            "NO_REALIZADA_REVISADA", "ASISTENCIA_CONFIRMADA", "TUTORIA_CALIFICADA" ->
                Triple("REVISIÓN", "#16834D", R.drawable.ic_nr_check)
            "CUENTA_APROBADA", "EDICION_PERFIL_APROBADA", "FOTO_APROBADA", "TUTOR_APROBADO" ->
                Triple("APROBACIÓN", "#16834D", R.drawable.ic_nr_check)
            "INASISTENCIA_REPORTADA", "TUTORIA_CANCELADA", "TUTORIA_SIN_CONFIRMAR",
            "CUENTA_RECHAZADA", "CUENTA_DESACTIVADA", "EDICION_PERFIL_RECHAZADA",
            "FOTO_RECHAZADA", "TUTOR_RECHAZADO", "USUARIO_SUSPENDIDO" ->
                Triple("INCIDENCIA", "#B91C1C", R.drawable.ic_nr_absence)
            "CUENTA_SOLICITADA", "USUARIO_REGISTRADO", "USUARIO_REACTIVADO",
            "USUARIO_ROL_CAMBIADO", "EDICION_PERFIL_SOLICITADA", "TUTOR_POSTULADO" ->
                Triple("CUENTAS Y USUARIOS", "#1240B5", R.drawable.ic_nr_person)
            "ADMIN_ACTIVADO", "ADMIN_CREADO", "ADMIN_DESACTIVADO", "PARAMETRO_ACTUALIZADO",
            "TUTOR_MATERIAS_ACTUALIZADAS", "VALIDADOR_ACTIVADO", "VALIDADOR_CLAVE_RESTABLECIDA",
            "VALIDADOR_CREADO", "VALIDADOR_DESACTIVADO" ->
                Triple("CONFIGURACIÓN", "#64748B", R.drawable.ic_nr_grid)
            else -> Triple("ACTIVIDAD", "#1240B5", R.drawable.ic_nr_grid)
        }
        val tono = android.graphics.Color.parseColor(color)
        b.tvCategoria.text = etiqueta
        b.tvCategoria.setTextColor(tono)
        b.lineaEvento.setBackgroundColor(tono)
        b.ivEvento.setImageResource(icono)
        b.ivEvento.setColorFilter(tono)
        val fondo = when (color) {
            "#16834D" -> "#E6F5EC"
            "#946800" -> "#FFF3D5"
            "#B91C1C" -> "#FEECEC"
            "#64748B" -> "#F0F3F9"
            else -> "#EDF2FF"
        }
        b.ivEvento.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor(fondo)
        )

        // La API no tiene endpoint para marcar revisado. Citar solo si hay una persona.
        b.btnRevisado.isVisible = false
        b.btnCitar.isVisible = item.actor != null
        b.btnCitar.setOnClickListener { onCitar(item) }
    }

    private object Diferencia : DiffUtil.ItemCallback<BitacoraDto>() {
        override fun areItemsTheSame(a: BitacoraDto, b: BitacoraDto) = a.id == b.id
        override fun areContentsTheSame(a: BitacoraDto, b: BitacoraDto) = a == b
    }
}



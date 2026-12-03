package com.example.tutoriamovil2.perfil

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.Administrador.fechaHoraIso
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemSugerenciaBinding
import com.example.tutoriamovil2.red.dto.SugerenciaDto

/** "Mis envíos": tipo, asunto, estado y, si ya hay, la respuesta de Bienestar. */
class SugerenciaAdapter : ListAdapter<SugerenciaDto, SugerenciaAdapter.VH>(Diferencia) {

    class VH(val b: ItemSugerenciaBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSugerenciaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val envio = getItem(position)
        val ctx = holder.itemView.context
        val b = holder.b
        b.tvTipoCategoria.text = ctx.getString(
            R.string.buzon_tipo_categoria,
            textoTipo(ctx, envio.tipo),
            textoCategoria(ctx, envio.categoria),
        )
        b.tvEstado.mostrarEstadoBuzon(envio.estado)
        b.tvAsunto.text = envio.asunto.orEmpty()
        b.tvFecha.text = fechaHoraIso(envio.creadaEn)
        b.tvDescripcion.text = envio.descripcion.orEmpty()
        val tutoria = envio.tutoria
        b.tvTutoria.isVisible = tutoria != null
        if (tutoria != null) {
            val detalle = listOfNotNull(tutoria.materia?.ifBlank { null }, fechaHoraSugerenciaTutoria(tutoria).ifBlank { null })
            b.tvTutoria.text = ctx.getString(R.string.buzon_tutoria_linea, detalle.joinToString(" · "))
        }
        val respuesta = envio.respuesta?.ifBlank { null }
        b.bloqueRespuesta.isVisible = respuesta != null
        b.tvRespuesta.text = respuesta.orEmpty()
    }

    private object Diferencia : DiffUtil.ItemCallback<SugerenciaDto>() {
        override fun areItemsTheSame(a: SugerenciaDto, b: SugerenciaDto) = a.id == b.id
        override fun areContentsTheSame(a: SugerenciaDto, b: SugerenciaDto) = a == b
    }
}

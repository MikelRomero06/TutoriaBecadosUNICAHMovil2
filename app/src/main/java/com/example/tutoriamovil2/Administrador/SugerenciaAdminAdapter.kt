package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.ItemSugerenciaAdminBinding
import com.example.tutoriamovil2.perfil.fechaHoraSugerenciaTutoria
import com.example.tutoriamovil2.perfil.mostrarEstadoBuzon
import com.example.tutoriamovil2.perfil.textoCategoria
import com.example.tutoriamovil2.perfil.textoTipo
import com.example.tutoriamovil2.red.dto.SugerenciaDto
import com.example.tutoriamovil2.red.dto.SugerenciaPersonaDto

/** Persona de la tutoría que no escribió el envío; null si no hay tutoría o el autor no participó. */
fun SugerenciaDto.otraParte(): SugerenciaPersonaDto? {
    val autorId = autor?.id ?: return null
    val t = tutoria ?: return null
    return when (autorId) {
        t.tutor?.id -> t.estudiante
        t.estudiante?.id -> t.tutor
        else -> null
    }
}

/** Bandeja del buzón: tomar en revisión, responder y citar al autor o a la otra parte. */
class SugerenciaAdminAdapter(
    private val onTomar: (SugerenciaDto) -> Unit,
    private val onResponder: (SugerenciaDto) -> Unit,
    private val onCitarAutor: (SugerenciaDto) -> Unit,
    private val onCitarOtro: (SugerenciaDto) -> Unit,
    private val mostrarFoto: (ImageView, String?) -> Unit,
) : ListAdapter<SugerenciaDto, SugerenciaAdminAdapter.VH>(Diferencia) {

    var bloqueado = false
        set(valor) {
            field = valor
            notifyItemRangeChanged(0, itemCount, PAYLOAD_BLOQUEO)
        }

    class VH(val b: ItemSugerenciaAdminBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSugerenciaAdminBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(PAYLOAD_BLOQUEO)) actualizarBotones(holder) else super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val envio = getItem(position)
        val ctx = holder.itemView.context
        val b = holder.b
        val autor = envio.autor

        b.tvAutorNombre.text = autor?.name?.ifBlank { null } ?: ctx.getString(R.string.admin_sin_nombre)
        b.tvTagTutor.isVisible = autor?.esTutor == true
        b.tvAutorDatos.text = listOfNotNull(
            autor?.numeroCuenta?.ifBlank { null },
            autor?.campus?.nombre?.ifBlank { null },
            autor?.carrera?.nombre?.ifBlank { null },
        ).joinToString(" · ")
        mostrarFoto(b.ivFotoAutor, autor?.fotoUrl)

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
        b.bloqueTutoria.isVisible = tutoria != null
        if (tutoria != null) {
            val detalle = listOfNotNull(tutoria.materia?.ifBlank { null }, fechaHoraSugerenciaTutoria(tutoria).ifBlank { null })
            b.tvTutoria.text = ctx.getString(R.string.buzon_tutoria_linea, detalle.joinToString(" · "))
            val sinNombre = ctx.getString(R.string.admin_sin_nombre)
            b.tvTutoriaPartes.text = ctx.getString(
                R.string.buzon_admin_tutoria_partes,
                tutoria.tutor?.name?.ifBlank { null } ?: sinNombre,
                tutoria.estudiante?.name?.ifBlank { null } ?: sinNombre,
            )
        }

        val respuesta = envio.respuesta?.ifBlank { null }
        b.bloqueRespuesta.isVisible = respuesta != null
        b.tvRespuesta.text = respuesta.orEmpty()
        val atendida = envio.atendidaPor?.name?.ifBlank { null }
        b.tvAtendidaPor.isVisible = atendida != null
        if (atendida != null) {
            b.tvAtendidaPor.text = ctx.getString(R.string.buzon_admin_atendida_por, atendida, fechaHoraIso(envio.atendidaEn))
        }

        val abierta = envio.estado == "ABIERTA"
        val cerrada = envio.estado == "CERRADA"
        b.btnTomar.isVisible = abierta
        b.btnResponder.isVisible = !cerrada
        b.filaAcciones.isVisible = !cerrada
        b.btnCitarAutor.isVisible = autor != null
        val otra = envio.otraParte()
        b.btnCitarOtro.isVisible = otra != null
        if (otra != null) {
            b.btnCitarOtro.text = ctx.getString(R.string.buzon_admin_citar_a, otra.name?.ifBlank { null } ?: ctx.getString(R.string.admin_sin_nombre))
        }

        b.btnTomar.setOnClickListener { if (!bloqueado) onTomar(envio) }
        b.btnResponder.setOnClickListener { if (!bloqueado) onResponder(envio) }
        b.btnCitarAutor.setOnClickListener { onCitarAutor(envio) }
        b.btnCitarOtro.setOnClickListener { onCitarOtro(envio) }
        actualizarBotones(holder)
    }

    private fun actualizarBotones(holder: VH) {
        holder.b.btnTomar.isEnabled = !bloqueado
        holder.b.btnResponder.isEnabled = !bloqueado
    }

    private object Diferencia : DiffUtil.ItemCallback<SugerenciaDto>() {
        override fun areItemsTheSame(a: SugerenciaDto, b: SugerenciaDto) = a.id == b.id
        override fun areContentsTheSame(a: SugerenciaDto, b: SugerenciaDto) = a == b
    }

    private companion object {
        const val PAYLOAD_BLOQUEO = "bloqueo"
    }
}

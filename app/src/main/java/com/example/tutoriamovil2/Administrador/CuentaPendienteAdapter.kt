package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.avatarIniciales
import com.example.tutoriamovil2.databinding.ItemCuentaPendienteBinding
import com.example.tutoriamovil2.red.dto.UsuarioDto

class CuentaPendienteAdapter(
    private val aprobar: (UsuarioDto) -> Unit,
    private val rechazar: (UsuarioDto) -> Unit,
    private val foto: (ImageView, String?) -> Unit,
) : ListAdapter<UsuarioDto, CuentaPendienteAdapter.VH>(object : DiffUtil.ItemCallback<UsuarioDto>() {
    override fun areItemsTheSame(a: UsuarioDto, b: UsuarioDto) = a.id == b.id
    override fun areContentsTheSame(a: UsuarioDto, b: UsuarioDto) = a == b
}) {
    var bloqueado = false
        set(value) { field = value; notifyItemRangeChanged(0, itemCount) }
    class VH(val b: ItemCuentaPendienteBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(ItemCuentaPendienteBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun onBindViewHolder(holder: VH, position: Int) {
        val u = getItem(position)
        with(holder.b) {
            tvNombre.text = u.name
            tvCorreo.text = u.email
            tvCampus.text = u.campus?.nombre.orEmpty()
            tvCarrera.text = u.carrera?.nombre.orEmpty()
            tvNumero.text = u.numeroCuenta.orEmpty()
            tvFecha.text = fechaSolicitud(u.revisionSolicitadaEn) ?: root.context.getString(R.string.cuenta_fecha_desconocida)
            if (u.fotoUrl.isNullOrBlank()) {
                ivFoto.tag = null
                ivFoto.setImageDrawable(avatarIniciales(root.context, u.name))
            }
            else foto(ivFoto, u.fotoUrl)
            btnAprobar.isEnabled = !bloqueado
            btnRechazar.isEnabled = !bloqueado
            btnAprobar.setOnClickListener { aprobar(u) }
            btnRechazar.setOnClickListener { rechazar(u) }
        }
    }
}

// El API manda "2026-11-29T21:33:57-06:00"; aquí basta con el día.
private fun fechaSolicitud(iso: String?): String? {
    val (anio, mes, dia) = iso?.take(10)?.split("-")?.takeIf { it.size == 3 } ?: return null
    return "$dia/$mes/$anio"
}

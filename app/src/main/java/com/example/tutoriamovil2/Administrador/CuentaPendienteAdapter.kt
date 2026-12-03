package com.example.tutoriamovil2.Administrador

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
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
            tvDatos.text = root.context.getString(R.string.cuenta_datos, u.email, u.campus?.nombre.orEmpty(), u.carrera?.nombre.orEmpty(), u.numeroCuenta.orEmpty())
            foto(ivFoto, u.fotoUrl)
            btnAprobar.isEnabled = !bloqueado
            btnRechazar.isEnabled = !bloqueado
            btnAprobar.setOnClickListener { aprobar(u) }
            btnRechazar.setOnClickListener { rechazar(u) }
        }
    }
}

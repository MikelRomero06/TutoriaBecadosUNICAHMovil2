package com.example.tutoriamovil2.Administrador

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.avatarIniciales
import com.example.tutoriamovil2.databinding.ItemPersonalBinding
import com.example.tutoriamovil2.red.dto.UsuarioDto

class PersonalAdapter(
    private val alCambiarEstado: (UsuarioDto) -> Unit,
    private val alRestablecer: (UsuarioDto) -> Unit,
    private val conRestablecer: Boolean = true,
    private var puedeCambiarEstado: Boolean = true,
    // Solo en la lista de administradores: muestra el rol y la acción de principal.
    private val esListaAdmins: Boolean = false,
    private val alCambiarPrincipal: (UsuarioDto) -> Unit = {},
) : RecyclerView.Adapter<PersonalAdapter.Fila>() {
    private var usuarios = emptyList<UsuarioDto>()
    private var bloqueado = false
    private var soyPrincipal = false

    fun mostrar(items: List<UsuarioDto>) {
        usuarios = items
        notifyDataSetChanged()
    }

    fun bloquear(valor: Boolean) {
        bloqueado = valor
        notifyDataSetChanged()
    }

    fun permitirCambioEstado(valor: Boolean) {
        puedeCambiarEstado = valor
        notifyDataSetChanged()
    }

    fun definirPrincipal(valor: Boolean) {
        soyPrincipal = valor
        notifyDataSetChanged()
    }

    class Fila(val binding: ItemPersonalBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Fila(ItemPersonalBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun getItemCount() = usuarios.size
    override fun onBindViewHolder(holder: Fila, position: Int) = with(holder.binding) {
        val u = usuarios[position]
        ivAvatar.setImageDrawable(avatarIniciales(root.context, u.name))
        tvNombre.text = u.name
        tvCorreo.text = u.email
        tvCampus.text = u.campus?.nombre ?: root.context.getString(R.string.cuenta_sin_dato)
        tvEstado.setText(if (u.activo) R.string.gestion_activo else R.string.gestion_inactivo)
        tvEstado.setTextColor(ContextCompat.getColor(root.context, if (u.activo) R.color.success else R.color.grey))
        tvEstado.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(root.context, if (u.activo) R.color.success_container else R.color.line))
        tvRol.isVisible = esListaAdmins
        tvRol.setText(if (u.esAdminPrincipal) R.string.personal_rol_principal else R.string.personal_rol_admin_campus)
        val puedePrincipal = PersonalViewModel.puedeCambiarPrincipal(esListaAdmins, soyPrincipal, u)
        btnPrincipal.isVisible = puedePrincipal
        btnPrincipal.setText(if (u.esAdminPrincipal) R.string.personal_quitar_principal else R.string.personal_hacer_principal)
        btnPrincipal.isEnabled = !bloqueado
        btnPrincipal.setOnClickListener { if (!bloqueado) alCambiarPrincipal(u) }
        btnRestablecer.isVisible = conRestablecer
        btnDesactivar.isVisible = puedeCambiarEstado && !u.esAdminPrincipal && u.activo
        btnActivar.isVisible = puedeCambiarEstado && !u.esAdminPrincipal && !u.activo
        btnRestablecer.isEnabled = !bloqueado
        btnDesactivar.isEnabled = !bloqueado
        btnActivar.isEnabled = !bloqueado
        btnRestablecer.setOnClickListener { if (!bloqueado) alRestablecer(u) }
        btnDesactivar.setOnClickListener { if (!bloqueado) alCambiarEstado(u) }
        btnActivar.setOnClickListener { if (!bloqueado) alCambiarEstado(u) }
    }
}

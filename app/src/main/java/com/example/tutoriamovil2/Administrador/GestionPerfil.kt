package com.example.tutoriamovil2.Administrador

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.Login.Login
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.avatarIniciales
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.confirmarCerrarSesion
import com.example.tutoriamovil2.databinding.FragmentAdminMasBinding
import com.example.tutoriamovil2.databinding.FragmentCuentaPerfilBinding

class GestionPerfil : BaseFragment<FragmentCuentaPerfilBinding>(FragmentCuentaPerfilBinding::inflate) {
    private val modelo: GestionPerfilViewModel by viewModels()
    private var cajaDesactivar: com.google.android.material.textfield.TextInputLayout? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val esAdmin = findNavController().graph.id == R.id.nav_administrador
        configurarEncabezado(binding.encabezado, R.string.gestion_mi_perfil, volver = esAdmin)
        // El fondo lo pone el contenedor que también envuelve el avatar.
        binding.encabezado.root.background = null
        binding.btnDesactivarCuenta.setOnClickListener {
            val caja = com.google.android.material.textfield.TextInputLayout(requireContext()).apply {
                hint = getString(R.string.cuenta_desactivar_clave)
                endIconMode = com.google.android.material.textfield.TextInputLayout.END_ICON_PASSWORD_TOGGLE
            }
            val clave = com.google.android.material.textfield.TextInputEditText(caja.context).apply {
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            caja.addView(clave)
            val margen = (20 * resources.displayMetrics.density).toInt()
            val contenedor = android.widget.FrameLayout(requireContext()).apply {
                setPadding(margen, margen / 2, margen, 0)
                addView(caja)
            }
            modelo.errorDesactivar.value = null
            cajaDesactivar = caja
            // El diálogo se queda abierto hasta que el servidor confirme; si la clave falla, el error sale en el campo.
            val dialogo = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cuenta_desactivar)
                .setMessage(R.string.cuenta_desactivar_aviso)
                .setView(contenedor)
                .setNegativeButton(R.string.gestion_cancelar, null)
                .setPositiveButton(R.string.cuenta_desactivar, null)
                .setOnDismissListener { cajaDesactivar = null }
                .show()
            dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                caja.error = null
                modelo.desactivar(clave.text.toString())
            }
        }
        modelo.errorDesactivar.observe(viewLifecycleOwner) { cajaDesactivar?.error = it }
        binding.btnCambiarClave.setOnClickListener { findNavController().navigate(R.id.cambiarPassword) }
        binding.btnCerrarSesion.setOnClickListener { confirmarCerrarSesion(this) { modelo.cerrar() } }
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar() }
        modelo.cargando.observe(viewLifecycleOwner) { binding.progress.isVisible = it }
        modelo.error.observe(viewLifecycleOwner) {
            binding.estadoVacio.root.isVisible = it != null
            binding.estadoVacio.btnReintentar.isVisible = it != null
            binding.estadoVacio.tvMensaje.text = it
        }
        modelo.usuario.observe(viewLifecycleOwner) { u ->
            if (u == null) return@observe
            binding.ivAvatar.setImageDrawable(avatarIniciales(requireContext(), u.name))
            binding.tvNombre.text = u.name
            binding.tvCorreo.text = u.email
            binding.tvCampus.text = u.campus?.nombre ?: getString(R.string.cuenta_sin_dato)
            binding.tvTelefono.text = u.telefono?.takeIf { it.isNotBlank() } ?: getString(R.string.cuenta_sin_dato)
            binding.tvRol.setText(when {
                u.esAdminPrincipal -> R.string.gestion_admin_principal
                esAdmin -> R.string.cuenta_rol_admin
                else -> R.string.cuenta_rol_validador
            })
        }
        modelo.saliendo.observe(viewLifecycleOwner) {
            binding.btnCerrarSesion.isEnabled = !it
            binding.btnDesactivarCuenta.isEnabled = !it
        }
        modelo.cerrada.observe(viewLifecycleOwner) { if (it) abrirLogin() }
        modelo.cargar()
    }

    private fun abrirLogin() {
        startActivity(Intent(requireContext(), Login::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        requireActivity().finish()
    }
}

class AdminMas : BaseFragment<FragmentAdminMasBinding>(FragmentAdminMasBinding::inflate) {
    private val modelo: GestionPerfilViewModel by viewModels()
    private val buzon: BuzonContadorViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.gestion_mas, R.string.mas_subtitulo)
        binding.filaValidadores.setOnClickListener { findNavController().navigate(R.id.gestionPersonal) }
        binding.filaAdministradores.setOnClickListener {
            findNavController().navigate(R.id.gestionPersonal, Bundle().apply { putBoolean("admins", true) })
        }
        binding.filaCatalogo.setOnClickListener { findNavController().navigate(R.id.adminCatalogo) }
        binding.filaUsuarios.setOnClickListener { findNavController().navigate(R.id.adminUsuarios) }
        binding.filaAdministradores.isVisible = false
        binding.filaEdiciones.setOnClickListener { findNavController().navigate(R.id.adminEdiciones) }
        binding.filaEvaluaciones.setOnClickListener { findNavController().navigate(R.id.adminEvaluaciones) }
        binding.filaBuzon.setOnClickListener { findNavController().navigate(R.id.adminBuzon) }
        buzon.sinResponder.observe(viewLifecycleOwner) { total ->
            binding.tvBuzonPendientes.isVisible = total > 0
            binding.tvBuzonPendientes.text = total.toString()
        }
        binding.filaPerfil.setOnClickListener { findNavController().navigate(R.id.gestionPerfil) }
        binding.btnCerrarSesion.setOnClickListener { confirmarCerrarSesion(this) { modelo.cerrar() } }
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar() }
        modelo.cargando.observe(viewLifecycleOwner) { binding.progress.isVisible = it }
        modelo.error.observe(viewLifecycleOwner) {
            binding.estadoVacio.root.isVisible = it != null
            binding.estadoVacio.btnReintentar.isVisible = it != null
            binding.estadoVacio.tvMensaje.text = it
        }
        modelo.usuario.observe(viewLifecycleOwner) { u ->
            if (u == null) return@observe
            binding.ivAvatar.setImageDrawable(avatarIniciales(requireContext(), u.name))
            binding.tvNombre.text = u.name
            binding.tvCorreo.text = u.email
            binding.tvCampus.text = u.campus?.nombre ?: getString(R.string.cuenta_sin_dato)
            binding.filaAdministradores.isVisible = PersonalViewModel.puedeVerAdministradores(u.rol)
            binding.filaCatalogo.isVisible = u.esAdminPrincipal
        }
        modelo.saliendo.observe(viewLifecycleOwner) { binding.btnCerrarSesion.isEnabled = !it }
        modelo.cerrada.observe(viewLifecycleOwner) {
            if (it) {
                startActivity(Intent(requireContext(), Login::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                requireActivity().finish()
            }
        }
        modelo.cargar()
    }

    override fun onResume() {
        super.onResume()
        buzon.cargar()
    }
}

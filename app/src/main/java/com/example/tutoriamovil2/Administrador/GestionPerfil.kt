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
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.databinding.FragmentGestionBinding
import com.google.android.material.button.MaterialButton

open class GestionPerfil : BaseFragment<FragmentGestionBinding>(FragmentGestionBinding::inflate) {
    private val modelo: GestionPerfilViewModel by viewModels()
    protected open val esMenu = false
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvTitulo.setText(if (esMenu) R.string.gestion_mas else R.string.gestion_perfil)
        boton(R.string.gestion_cerrar_sesion) { modelo.cerrar() }
        binding.btnReintentar.setOnClickListener { modelo.cargar() }
        modelo.cargando.observe(viewLifecycleOwner) { binding.progress.isVisible = it }
        modelo.error.observe(viewLifecycleOwner) {
            binding.ivEstado.isVisible = it != null
            binding.ivEstado.setImageResource(R.drawable.magnuspensando1)
            binding.btnReintentar.isVisible = it != null
            if (it != null) binding.tvEstado.text = it
        }
        modelo.usuario.observe(viewLifecycleOwner) { u ->
            if (u == null) return@observe
            binding.tvEstado.text = getString(R.string.gestion_datos_perfil, u.name, u.email, u.campus?.nombre.orEmpty())
            binding.contenido.removeAllViews()
            if (esMenu) {
                boton(R.string.gestion_validadores) { findNavController().navigate(R.id.gestionPersonal) }
                if (u.esAdminPrincipal) boton(R.string.gestion_administradores) {
                    findNavController().navigate(R.id.gestionPersonal, Bundle().apply { putBoolean("admins", true) })
                }
                boton(R.string.gestion_ediciones) { findNavController().navigate(R.id.adminEdiciones) }
                boton(R.string.gestion_evaluaciones) { findNavController().navigate(R.id.adminEvaluaciones) }
                boton(R.string.gestion_mi_perfil) { findNavController().navigate(R.id.gestionPerfil) }
            }
            if (!esMenu) {
                val cambiar = MaterialButton(requireContext()).apply {
                    text = "Cambiar contraseña"
                    setOnClickListener { findNavController().navigate(R.id.cambiarPassword) }
                }
                binding.contenido.addView(cambiar)
            }
            boton(R.string.gestion_cerrar_sesion) { modelo.cerrar() }
        }
        modelo.saliendo.observe(viewLifecycleOwner) { saliendo ->
            for (i in 0 until binding.contenido.childCount) binding.contenido.getChildAt(i).isEnabled = !saliendo
        }
        modelo.cerrada.observe(viewLifecycleOwner) {
            if (it) {
                startActivity(Intent(requireContext(), Login::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK })
                requireActivity().finish()
            }
        }
        view.entrarDesdeAbajo()
        modelo.cargar()
    }
    private fun boton(texto: Int, accion: () -> Unit) {
        val boton = MaterialButton(requireContext()).apply { setText(texto); setOnClickListener { accion() } }
        binding.contenido.addView(boton)
    }
}

class AdminMas : GestionPerfil() { override val esMenu = true }

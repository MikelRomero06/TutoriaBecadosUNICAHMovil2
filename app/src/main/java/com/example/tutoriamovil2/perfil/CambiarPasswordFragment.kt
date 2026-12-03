package com.example.tutoriamovil2.perfil

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentCambiarPasswordBinding
import com.example.tutoriamovil2.red.Resultado

class CambiarPasswordFragment : Fragment(R.layout.fragment_cambiar_password) {
    private val modelo: PasswordViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentCambiarPasswordBinding.bind(view)
        val nueva = view.findViewById<EditText>(R.id.etPasswordNueva)
        val confirmacion = view.findViewById<EditText>(R.id.etPasswordConfirmacion)
        val campos = mapOf("current_password" to b.etPasswordActual, "password" to nueva, "password_confirmation" to confirmacion)
        b.btnVolver.setOnClickListener { findNavController().navigateUp() }
        b.btnEnviarFormulario.setOnClickListener {
            campos.values.forEach { it.error = null }
            b.tvErrorFormulario.isVisible = false
            when {
                b.etPasswordActual.text.isNullOrEmpty() -> b.etPasswordActual.error = "Ingresá tu contraseña actual."
                nueva.text.isEmpty() -> nueva.error = "Ingresá la nueva contraseña."
                nueva.text.toString() != confirmacion.text.toString() -> confirmacion.error = "Las contraseñas no coinciden."
                else -> modelo.guardar(b.etPasswordActual.text.toString(), nueva.text.toString(), confirmacion.text.toString())
            }
        }
        modelo.cargando.observe(viewLifecycleOwner) { b.progresoFormulario.isVisible = it; b.btnEnviarFormulario.isEnabled = !it }
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            if (res is Resultado.Exito) {
                campos.values.forEach { it.text.clear() }
                Toast.makeText(requireContext(), "Contraseña actualizada.", Toast.LENGTH_LONG).show()
                findNavController().navigateUp()
            } else {
                b.tvErrorFormulario.text = res.mensajeError()
                b.tvErrorFormulario.isVisible = true
                if (res is Resultado.ErrorValidacion) campos.forEach { (nombre, campo) -> campo.error = res.errores[nombre]?.firstOrNull() }
            }
        }
    }
}

package com.example.tutoriamovil2.Login

import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentRecuperarCodigoBinding
import com.example.tutoriamovil2.red.Resultado

class RecuperarCodigoFragment : Fragment(R.layout.fragment_recuperar_codigo) {
    private val modelo: RecuperacionViewModel by activityViewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentRecuperarCodigoBinding.bind(view)
        val password = view.findViewById<EditText>(R.id.etPasswordNueva)
        val confirmacion = view.findViewById<EditText>(R.id.etPasswordConfirmacion)
        val digitos = listOf(b.digito1, b.digito2, b.digito3, b.digito4, b.digito5, b.digito6)
        digitos.forEachIndexed { i, campo ->
            campo.doAfterTextChanged { if (it?.length == 1 && i < 5) digitos[i + 1].requestFocus() }
            campo.setOnKeyListener { _, tecla, evento ->
                if (tecla == KeyEvent.KEYCODE_DEL && evento.action == KeyEvent.ACTION_DOWN && campo.text.isEmpty() && i > 0) digitos[i - 1].requestFocus()
                false
            }
        }
        b.tvEnviadoA.text = "Lo enviamos a ${modelo.correo}."
        b.btnBack2.setOnClickListener { findNavController().navigateUp() }
        b.tvReenviar.isVisible = false
        b.btnAbrirCorreo.isVisible = false
        b.btnVerificar.setOnClickListener {
            val codigo = digitos.joinToString("") { it.text.toString() }
            b.tvIntentos.isVisible = false
            password.error = null
            confirmacion.error = null
            when {
                !codigo.matches(Regex("[0-9]{6}")) -> { b.tvIntentos.text = "Ingrese los 6 dígitos del código."; b.tvIntentos.isVisible = true }
                password.text.isEmpty() -> password.error = "Ingrese la nueva contraseña."
                password.text.toString() != confirmacion.text.toString() -> confirmacion.error = "Las contraseñas no coinciden."
                else -> modelo.restablecer(codigo, password.text.toString(), confirmacion.text.toString())
            }
        }
        modelo.cargando.observe(viewLifecycleOwner) { b.progress.isVisible = it; b.btnVerificar.isEnabled = !it }
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            if (res is Resultado.Exito) {
                Toast.makeText(requireContext(), "Su contraseña fue actualizada. Inicie sesión de nuevo.", Toast.LENGTH_LONG).show()
                findNavController().popBackStack(R.id.loginFragment, false)
            } else {
                b.tvIntentos.text = res.mensajeError()
                b.tvIntentos.isVisible = true
                if (res is Resultado.ErrorValidacion) {
                    password.error = res.errores["password"]?.firstOrNull()
                    confirmacion.error = res.errores["password_confirmation"]?.firstOrNull()
                    b.tvIntentos.text = res.errores["codigo"]?.firstOrNull() ?: res.mensaje
                }
            }
        }
    }
}

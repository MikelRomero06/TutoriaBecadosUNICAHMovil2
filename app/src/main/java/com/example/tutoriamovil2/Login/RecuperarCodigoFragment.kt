package com.example.tutoriamovil2.Login

import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.prepararCampos
import com.example.tutoriamovil2.base.mostrarErrorCampo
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
        prepararCampos(digitos + listOf(password, confirmacion), b.btnVerificar, b.tvIntentos)
        b.tvEnviadoA.text = getString(R.string.auth_codigo_enviado_a, modelo.correo)
        configurarEncabezado(b.encabezado, R.string.auth_titulo_recuperar, volver = true)
        b.encabezado.tvPaso.apply { setText(R.string.auth_paso_dos_dos); visibility = View.VISIBLE }
        b.tvReenviar.isVisible = false
        b.btnAbrirCorreo.isVisible = false
        b.btnVerificar.setOnClickListener {
            if (!b.btnVerificar.isEnabled) return@setOnClickListener
            val codigo = digitos.joinToString("") { it.text.toString() }
            b.tvIntentos.isVisible = false
            password.mostrarErrorCampo(null)
            confirmacion.mostrarErrorCampo(null)
            when {
                !codigo.matches(Regex("[0-9]{6}")) -> { b.tvIntentos.setText(R.string.auth_codigo_incompleto); b.tvIntentos.isVisible = true }
                password.text.isEmpty() -> password.mostrarErrorCampo(getString(R.string.auth_password_nueva))
                password.text.toString() != confirmacion.text.toString() -> confirmacion.mostrarErrorCampo(getString(R.string.auth_password_distintas))
                else -> modelo.restablecer(codigo, password.text.toString(), confirmacion.text.toString())
            }
        }
        modelo.cargando.observe(viewLifecycleOwner) { b.progress.isVisible = it; b.btnVerificar.isEnabled = !it }
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            if (res is Resultado.Exito) {
                Toast.makeText(requireContext(), getString(R.string.auth_password_recuperada), Toast.LENGTH_LONG).show()
                findNavController().popBackStack(R.id.loginFragment, false)
            } else {
                b.tvIntentos.text = res.mensajeError()
                b.tvIntentos.isVisible = true
                if (res is Resultado.ErrorValidacion) {
                    password.mostrarErrorCampo(res.errores["password"]?.firstOrNull())
                    confirmacion.mostrarErrorCampo(res.errores["password_confirmation"]?.firstOrNull())
                    b.tvIntentos.text = res.errores["codigo"]?.firstOrNull() ?: res.mensaje
                    // Sin campos en el error (o con otros que no son la clave), el aviso va arriba.
                    b.tvIntentos.isVisible = res.errores.isEmpty() || res.errores.keys.any { it != "password" && it != "password_confirmation" }
                }
            }
        }
    }

}

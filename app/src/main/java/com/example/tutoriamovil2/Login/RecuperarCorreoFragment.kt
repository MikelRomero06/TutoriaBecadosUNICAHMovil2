package com.example.tutoriamovil2.Login

import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.prepararCampos
import com.example.tutoriamovil2.base.mostrarErrorCampo
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentRecuperarCorreoBinding
import com.example.tutoriamovil2.red.Resultado

class RecuperarCorreoFragment : Fragment(R.layout.fragment_recuperar_correo) {
    private val modelo: RecuperacionViewModel by activityViewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentRecuperarCorreoBinding.bind(view)
        configurarEncabezado(b.encabezado, R.string.auth_titulo_recuperar, volver = true)
        b.encabezado.tvPaso.apply { setText(R.string.auth_paso_uno_dos); visibility = View.VISIBLE }
        prepararCampos(listOf(b.etUsuarioCorreo), b.btnEnviarCodigo, b.tvError)
        b.btnEnviarCodigo.setOnClickListener {
            if (b.btnEnviarCodigo.isEnabled) {
                b.etUsuarioCorreo.mostrarErrorCampo(null)
                if (b.etUsuarioCorreo.text.isNullOrBlank()) {
                    b.etUsuarioCorreo.mostrarErrorCampo(getString(R.string.auth_correo_requerido))
                    return@setOnClickListener
                }
                modelo.enviar(b.etUsuarioCorreo.text.toString())
            }
        }
        modelo.cargando.observe(viewLifecycleOwner) {
            b.progress.isVisible = it
            b.btnEnviarCodigo.isEnabled = !it
        }
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            if (res is Resultado.Exito) findNavController().navigate(R.id.recuperarCodigoFragment)
            else if (res is Resultado.ErrorApi && res.correoNoEnviado) {
                // El correo no salió: mensaje del servidor y el botón pasa a "Reintentar".
                b.tvError.text = res.mensaje
                b.tvError.isVisible = true
                b.btnEnviarCodigo.setText(R.string.auth_reintentar_envio)
            } else {
                b.etUsuarioCorreo.mostrarErrorCampo(if (res is Resultado.ErrorValidacion) res.errores["correo"]?.firstOrNull() ?: res.errores["email"]?.firstOrNull() ?: res.mensaje else res.mensajeError())
            }
        }
    }
}

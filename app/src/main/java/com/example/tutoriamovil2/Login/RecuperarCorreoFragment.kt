package com.example.tutoriamovil2.Login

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
        b.btnBack.setOnClickListener { findNavController().navigateUp() }
        b.btnEnviarCodigo.setOnClickListener { modelo.enviar(b.etUsuarioCorreo.text.toString()) }
        modelo.cargando.observe(viewLifecycleOwner) {
            b.progress.isVisible = it
            b.btnEnviarCodigo.isEnabled = !it
        }
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            if (res is Resultado.Exito) findNavController().navigate(R.id.recuperarCodigoFragment)
            else {
                b.tvError.text = res.mensajeError()
                b.tvError.isVisible = true
                if (res is Resultado.ErrorValidacion) b.etUsuarioCorreo.error = res.errores["correo"]?.firstOrNull()
            }
        }
    }
}

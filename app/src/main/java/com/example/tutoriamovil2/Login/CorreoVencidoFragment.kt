package com.example.tutoriamovil2.Login

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.Enfriamiento
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.mostrarErrorCampo
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentCorreoVencidoBinding
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.SesionStore

/** Pantalla "Confirme su correo" de la validación anual. Al verificar continúa al inicio del rol. */
class CorreoVencidoFragment : Fragment(R.layout.fragment_correo_vencido) {
    private val modelo: CorreoVencidoViewModel by viewModels()
    private var contador: CountDownTimer? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentCorreoVencidoBinding.bind(view)
        configurarEncabezado(b.encabezado, R.string.correo_vencido_encabezado)

        fun espera() {
            contador?.cancel()
            val restante = Enfriamiento.segundosRestantes(modelo.ultimoEnvioMs, System.currentTimeMillis())
            val gris = ContextCompat.getColor(requireContext(), android.R.color.darker_gray)
            if (restante <= 0) {
                b.tvReenviar.isEnabled = true
                b.tvReenviar.setText(R.string.auth_reenviar)
                b.tvReenviar.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
                return
            }
            b.tvReenviar.isEnabled = false
            b.tvReenviar.setTextColor(gris)
            contador = object : CountDownTimer(restante * 1000L, 1000L) {
                override fun onTick(ms: Long) { b.tvReenviar.text = getString(R.string.auth_reenviar_en, (ms / 1000).toInt()) }
                override fun onFinish() { espera() }
            }.start()
        }
        viewLifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) { contador?.cancel() }
        })

        // Si ya se pidió el código (giro de pantalla), se muestra el campo directamente.
        fun mostrarCodigo() {
            modelo.correo?.let { b.tvExplicacion.text = getString(R.string.auth_codigo_enviado_a, it) }
            b.btnEnviarCodigo.isVisible = false
            b.campoCodigo.isVisible = true
            b.btnVerificar.isVisible = true
            b.tvReenviar.isVisible = true
            espera()
        }
        if (modelo.ultimoEnvioMs > 0L) mostrarCodigo()

        b.btnEnviarCodigo.setOnClickListener { b.tvMensaje.isVisible = false; modelo.enviarCodigo() }
        b.tvReenviar.setOnClickListener {
            if (b.tvReenviar.isEnabled) { b.tvMensaje.isVisible = false; modelo.enviarCodigo() }
        }
        b.btnVerificar.setOnClickListener {
            val codigo = b.etCodigo.text?.toString().orEmpty().trim()
            b.etCodigo.mostrarErrorCampo(null)
            b.tvMensaje.isVisible = false
            if (!codigo.matches(Regex("[0-9]{6}"))) b.etCodigo.mostrarErrorCampo(getString(R.string.auth_codigo_incompleto))
            else modelo.verificar(codigo)
        }
        b.btnSalir.setOnClickListener { modelo.salir() }

        modelo.cargando.observe(viewLifecycleOwner) {
            b.progress.isVisible = it
            b.btnEnviarCodigo.isEnabled = !it
            b.btnVerificar.isEnabled = !it
            b.btnSalir.isEnabled = !it
        }
        modelo.envio.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.envio.value = null
            if (res is Resultado.Exito) {
                Toast.makeText(requireContext(), getString(R.string.correo_vencido_enviado), Toast.LENGTH_SHORT).show()
                mostrarCodigo()
            } else {
                // 503 CORREO_NO_ENVIADO u otro fallo: mensaje del servidor y el botón queda para reintentar.
                b.tvMensaje.text = res.mensajeError()
                b.tvMensaje.isVisible = true
                if (res is Resultado.ErrorApi && res.correoNoEnviado) {
                    contador?.cancel()
                    b.btnEnviarCodigo.setText(R.string.auth_reintentar_envio)
                    b.tvReenviar.isEnabled = true
                    b.tvReenviar.setText(R.string.auth_reintentar_envio)
                }
            }
        }
        modelo.verificacion.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.verificacion.value = null
            if (res is Resultado.Exito) {
                val usuario = res.dato
                Toast.makeText(requireContext(), R.string.correo_vencido_listo, Toast.LENGTH_SHORT).show()
                SesionStore.guardarDestino(usuario.destinoSesion())
                startActivity(Intent(requireContext(), usuario.actividadDeInicio()).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                requireActivity().finish()
            } else {
                if (res is Resultado.ErrorValidacion) {
                    b.etCodigo.mostrarErrorCampo(res.errores["codigo"]?.firstOrNull() ?: res.mensaje)
                } else {
                    b.tvMensaje.text = res.mensajeError()
                    b.tvMensaje.isVisible = true
                }
            }
        }
        modelo.salio.observe(viewLifecycleOwner) {
            if (it) findNavController().popBackStack(R.id.loginFragment, false)
        }
    }
}

package com.example.tutoriamovil2.Login

import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.prepararCampos
import com.example.tutoriamovil2.base.mostrarErrorCampo
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.FragmentRegistroCodigoBinding

class RegistroCodigoFragment : Fragment() {

    private var _binding: FragmentRegistroCodigoBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistroViewModel by activityViewModels()

    private lateinit var digitos: List<EditText>
    private var contador: CountDownTimer? = null
    private var reenvioDisponible = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentRegistroCodigoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        digitos = listOf(
            binding.digito1, binding.digito2, binding.digito3,
            binding.digito4, binding.digito5, binding.digito6,
        )
        prepararDigitos()
        prepararCampos(digitos, binding.btnVerificar, binding.tvIntentos)

        val cambiarCorreo = com.google.android.material.button.MaterialButton(requireContext()).apply {
            setText(R.string.auth_cambiar_correo)
            setOnClickListener {
                viewModel.limpiarCorreo()
                viewModel.limpiarCodigo()
                findNavController().popBackStack(R.id.registroCorreoFragment, false)
            }
        }
        (binding.tvEnviadoA.parent as android.view.ViewGroup).let { padre ->
            padre.addView(cambiarCorreo, padre.indexOfChild(binding.tvEnviadoA) + 1)
        }
        binding.tvEnviadoA.text = getString(R.string.auth_codigo_enviado_a, viewModel.correo)

        configurarEncabezado(binding.encabezado, R.string.auth_titulo_codigo, volver = true)
        binding.encabezado.tvPaso.apply { setText(R.string.auth_paso_dos_tres); visibility = View.VISIBLE }

        binding.btnVerificar.setOnClickListener {
            if (!binding.btnVerificar.isEnabled) return@setOnClickListener
            limpiarMensaje()
            viewModel.verificarCodigo(codigoIngresado())
        }

        binding.tvReenviar.setOnClickListener {
            if (binding.tvReenviar.isEnabled) {
                limpiarMensaje()
                viewModel.reenviarCodigo()
            }
        }

        binding.btnAbrirCorreo.setOnClickListener { abrirCorreo() }

        viewModel.codigoEstado.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is PasoRegistro.Inicial -> Unit
                is PasoRegistro.Cargando -> mostrarCargando(true)
                is PasoRegistro.Error -> {
                    mostrarCargando(false)
                    mostrarMensaje(estado.mensaje)
                    if (estado.reintentable) {
                        // Sin espera: el correo nunca salió, se puede intentar de nuevo ya.
                        contador?.cancel()
                        habilitarReenvio()
                        binding.tvReenviar.setText(R.string.auth_reintentar_envio)
                    }
                }
                is PasoRegistro.Reenviado -> {
                    mostrarCargando(false)
                    Toast.makeText(requireContext(), getString(R.string.auth_codigo_reenviado), Toast.LENGTH_SHORT).show()
                    iniciarContador()
                }
                is PasoRegistro.Ok -> {
                    mostrarCargando(false)
                    viewModel.limpiarCodigo()
                    findNavController().navigate(R.id.action_registroCodigo_a_completarPerfil)
                }
            }
        }

        iniciarContador()
    }

    private fun prepararDigitos() {
        digitos.forEachIndexed { indice, campo ->
            campo.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    if ((s?.length ?: 0) == 1 && indice < digitos.lastIndex) {
                        digitos[indice + 1].requestFocus()
                    }
                }
            })
            campo.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN &&
                    keyCode == KeyEvent.KEYCODE_DEL &&
                    campo.text.isEmpty() &&
                    indice > 0
                ) {
                    digitos[indice - 1].apply {
                        requestFocus()
                        setSelection(text.length)
                    }
                }
                false
            }
        }
    }

    private fun codigoIngresado(): String = digitos.joinToString("") { it.text?.toString()?.trim().orEmpty() }

    private fun iniciarContador() {
        contador?.cancel()
        val segundos = viewModel.reenviarEnSegundos
        if (segundos <= 0) {
            habilitarReenvio()
            return
        }
        reenvioDisponible = false
        binding.tvReenviar.isEnabled = false
        binding.tvReenviar.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray))
        contador = object : CountDownTimer(segundos * 1000L, 1000L) {
            override fun onTick(restante: Long) {
                val s = (restante / 1000).toInt()
                binding.tvReenviar.text = getString(R.string.auth_reenviar_en, s)
            }

            override fun onFinish() {
                habilitarReenvio()
            }
        }.start()
    }

    private fun habilitarReenvio() {
        reenvioDisponible = true
        binding.tvReenviar.isEnabled = binding.btnVerificar.isEnabled
        binding.tvReenviar.setText(R.string.auth_reenviar)
        binding.tvReenviar.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
    }

    private fun mostrarMensaje(mensaje: String) {
        binding.tvIntentos.text = mensaje
        binding.tvIntentos.visibility = View.VISIBLE
    }

    private fun limpiarMensaje() {
        binding.tvIntentos.visibility = View.GONE
    }

    private fun mostrarCargando(cargando: Boolean) {
        binding.progress.visibility = if (cargando) View.VISIBLE else View.GONE
        binding.btnVerificar.isEnabled = !cargando
        binding.tvReenviar.isEnabled = reenvioDisponible && !cargando
    }

    private fun abrirCorreo() {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_EMAIL) }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), getString(R.string.auth_correo_no_app), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        contador?.cancel()
        contador = null
        super.onDestroyView()
        _binding = null
    }

}

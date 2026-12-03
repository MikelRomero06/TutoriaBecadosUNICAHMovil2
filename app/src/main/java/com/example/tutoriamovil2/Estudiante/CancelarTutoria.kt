package com.example.tutoriamovil2.Estudiante

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.base.prepararFormulario
import com.example.tutoriamovil2.base.confirmarAccion
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.FragmentCancelarTutoriaBinding

/** Pide el motivo y cancela la tutoría recibida en `ARG_TUTORIA_ID`. */
class CancelarTutoria : Fragment() {

    private var _binding: FragmentCancelarTutoriaBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CancelarTutoriaViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCancelarTutoriaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val tutoriaId = requireArguments().getLong(ARG_TUTORIA_ID)

        binding.btnVolverCancelacion.setOnClickListener { findNavController().popBackStack() }
        prepararFormulario(binding.btnConfirmarCancelacion, binding.etMotivoCancelacion)
        binding.btnConfirmarCancelacion.setOnClickListener {
            val motivo = binding.etMotivoCancelacion.text?.toString().orEmpty().trim()
            if (motivo.isEmpty()) {
                binding.tilMotivoCancelacion.error = getString(R.string.cancelar_err_motivo)
                return@setOnClickListener
            }
            confirmarAccion(this, R.string.confirmar_cancelacion_titulo, R.string.confirmar_cancelacion_mensaje,
                R.string.confirmar_cancelacion_accion) { viewModel.cancelar(tutoriaId, motivo) }
        }

        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            val enviando = estado is EstadoCancelacion.Enviando
            binding.btnConfirmarCancelacion.isEnabled = !enviando
            binding.btnConfirmarCancelacion.setText(if (enviando) R.string.enviando_comun else R.string.cancelar_confirmar)
            binding.btnVolverCancelacion.isEnabled = !enviando
            when (estado) {
                EstadoCancelacion.Exito -> {
                    viewModel.consumir()
                    Toast.makeText(requireContext(), R.string.cancelar_exito, Toast.LENGTH_SHORT).show()
                    val nav = findNavController()
                    if (!nav.popBackStack(R.id.misTutoriasFragment, false)) nav.popBackStack()
                }
                is EstadoCancelacion.Error -> {
                    viewModel.consumir()
                    binding.tilMotivoCancelacion.error = estado.errores["motivo"]?.firstOrNull()
                    if (binding.tilMotivoCancelacion.error == null) Toast.makeText(requireContext(), estado.mensaje, Toast.LENGTH_LONG).show()
                }
                else -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_TUTORIA_ID = "tutoria_id"
    }
}

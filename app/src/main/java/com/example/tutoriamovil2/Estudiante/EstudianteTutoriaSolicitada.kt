package com.example.tutoriamovil2.Estudiante

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.entrarConRebote
import com.example.tutoriamovil2.databinding.FragmentEstudianteTutoriaSolicitadaBinding
import com.example.tutoriamovil2.red.CargadorFotos
import com.example.tutoriamovil2.red.dto.TutoriaDto
import com.google.gson.Gson
import kotlinx.coroutines.launch

/** Detalle de una tutoría del estudiante (recibida como JSON en `ARG_TUTORIA`), con opción de cancelar o reportar. */
class EstudianteTutoriaSolicitada : Fragment() {

    private var _binding: FragmentEstudianteTutoriaSolicitadaBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEstudianteTutoriaSolicitadaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (savedInstanceState == null) binding.iconoExito.entrarConRebote()
        val tutoria = Gson().fromJson(requireArguments().getString(ARG_TUTORIA), TutoriaDto::class.java)
        pintar(tutoria)
        binding.btnVolver.text = getString(R.string.detalle_volver)
        binding.btnVolver.setOnClickListener { findNavController().popBackStack() }
    }

    override fun onResume() {
        super.onResume()
        val tutoria = Gson().fromJson(requireArguments().getString(ARG_TUTORIA), TutoriaDto::class.java)
        viewLifecycleOwner.lifecycleScope.launch {
            val res = com.example.tutoriamovil2.data.TutoriasRepositorio(com.example.tutoriamovil2.red.ApiCliente.tutorias(requireContext())).obtenerTutoria(tutoria.id)
            if (res is com.example.tutoriamovil2.red.Resultado.Exito) pintar(res.dato)
        }
    }

    private fun pintar(tutoria: TutoriaDto) {
        binding.tvTitulo.text = getString(R.string.detalle_titulo)
        binding.tvSubtitulo.text =
            if (esperaConfirmacion(tutoria)) getString(R.string.inicio_por_confirmar_estado)
            else estiloEstado(requireContext(), tutoria.estado).texto
        binding.tvTutor.text = tutoria.tutor?.name?.ifBlank { null } ?: getString(R.string.detalle_tutor)
        binding.tvMateria.text = listOfNotNull(tutoria.materia?.nombre, tutoria.tema?.ifBlank { null })
            .joinToString(" · ")
        binding.tvFecha.text = tutoria.fecha?.let { fechaLarga(it) }.orEmpty()
        binding.tvHoraModalidad.text = listOf(
            horario(tutoria.horaInicio, tutoria.horaFin),
            textoModalidad(requireContext(), tutoria.modalidad),
            tutoria.lugarOEnlace.orEmpty(),
        ).filter { it.isNotBlank() }.joinToString(" · ")
        CargadorFotos.mostrar(viewLifecycleOwner.lifecycleScope, binding.ivFoto, tutoria.tutor?.fotoUrl)

        // El layout viene del flujo de reserva: aquí el botón principal es "Cancelar tutoría" antes de
        // que empiece, y "Reportar inasistencia" una vez empezada (dentro del plazo).
        val nav = findNavController()
        binding.btnVerTutorias.isVisible = true
        binding.btnConfirmarAsistencia.isVisible = puedeConfirmarAsistencia(tutoria)
        binding.btnConfirmarAsistencia.setOnClickListener { nav.irAConfirmar(tutoria) }
        binding.btnQuejaTutoria.setOnClickListener { nav.irAQuejaTutoria(requireContext(), tutoria) }
        when {
            puedeCalificar(tutoria) -> {
                binding.btnVerTutorias.setText(R.string.btn_calificar)
                binding.btnVerTutorias.setOnClickListener { nav.irACalificar(tutoria) }
            }
            puedeCancelar(tutoria.estado) && !yaEmpezo(tutoria) -> {
                binding.btnVerTutorias.isVisible = false
                binding.btnAccionPeligro.isVisible = true
                binding.btnAccionPeligro.text = getString(R.string.cancelar_titulo)
                binding.btnAccionPeligro.setOnClickListener { nav.irACancelar(tutoria.id) }
            }
            puedeReportar(tutoria) -> {
                binding.btnVerTutorias.isVisible = false
                binding.btnAccionPeligro.isVisible = true
                binding.btnAccionPeligro.text = getString(R.string.agenda_reportar)
                binding.btnAccionPeligro.setOnClickListener { nav.irAReportar(tutoria.id, esTutor = false) }
            }
            else -> binding.btnVerTutorias.isVisible = false
        }

        binding.btnVolver.text = getString(R.string.detalle_volver)
        binding.btnVolver.setOnClickListener { findNavController().popBackStack() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

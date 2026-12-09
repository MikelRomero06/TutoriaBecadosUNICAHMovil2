package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.databinding.FragmentAdminNoRealizadasBinding
import com.example.tutoriamovil2.red.dto.NoRealizadaDto

/** Tutorías no realizadas (canceladas o sin asistencia), con filtro por tipo. */
class AdminNoRealizadas : Fragment() {

    private var _binding: FragmentAdminNoRealizadasBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminNoRealizadasViewModel by viewModels()
    private lateinit var adapter: NoRealizadaAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminNoRealizadasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = NoRealizadaAdapter(onCitar = ::citar, onRevisar = { viewModel.revisar(it.id) })
        binding.rvNoRealizadas.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNoRealizadas.adapter = adapter
        binding.rvNoRealizadas.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                val lm = rv.layoutManager as LinearLayoutManager
                if (dy > 0 && lm.findLastVisibleItemPosition() >= adapter.itemCount - 2) viewModel.cargarMas()
            }
        })

        binding.grupoFiltros.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            val group = binding.grupoFiltros
            val width = (v.width - group.paddingLeft - group.paddingRight - group.chipSpacingHorizontal) / 2
            if (width > 0) listOf(binding.btnTodas, binding.btnTutor, binding.btnEstudiante, binding.btnInasistencias).forEach { chip ->
                if (chip.layoutParams.width != width) {
                    chip.layoutParams = chip.layoutParams.apply { this.width = width }
                }
            }
        }
        configurarEncabezado(binding.encabezado, R.string.admin_nr_titulo, R.string.admin_nr_subtitulo)
        binding.estadoVacio.btnReintentar.setOnClickListener { viewModel.recargar() }
        binding.btnTodas.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.TODAS) }
        binding.btnTutor.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.TUTOR) }
        binding.btnEstudiante.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.ESTUDIANTE) }
        binding.btnInasistencias.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.INASISTENCIAS) }

        binding.btnRevisionTodas.setOnClickListener { viewModel.elegirRevision(FiltroRevision.TODAS) }
        binding.btnRevisionPendientes.setOnClickListener { viewModel.elegirRevision(FiltroRevision.PENDIENTES) }
        binding.btnRevisionRevisadas.setOnClickListener { viewModel.elegirRevision(FiltroRevision.REVISADAS) }
        binding.btnLimpiarFiltros.setOnClickListener { viewModel.limpiarFiltros() }
        viewModel.revision.observe(viewLifecycleOwner) { revision ->
            binding.btnRevisionTodas.isChecked = revision == FiltroRevision.TODAS
            binding.btnRevisionPendientes.isChecked = revision == FiltroRevision.PENDIENTES
            binding.btnRevisionRevisadas.isChecked = revision == FiltroRevision.REVISADAS
            actualizarLimpiar()
        }
        viewModel.filtro.observe(viewLifecycleOwner) { filtro ->
            binding.btnTodas.isChecked = filtro == FiltroNoRealizada.TODAS
            binding.btnTutor.isChecked = filtro == FiltroNoRealizada.TUTOR
            binding.btnEstudiante.isChecked = filtro == FiltroNoRealizada.ESTUDIANTE
            binding.btnInasistencias.isChecked = filtro == FiltroNoRealizada.INASISTENCIAS
            actualizarLimpiar()
        }
        viewModel.total.observe(viewLifecycleOwner) {
            binding.tvPeriodTotal.text = it.toString().padStart(2, '0')
        }
        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            binding.progress.isVisible = estado is EstadoLista.Cargando
            binding.rvNoRealizadas.isVisible = estado is EstadoLista.Exito
            binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error
            binding.estadoVacio.btnReintentar.isVisible = estado is EstadoLista.Error
            when (estado) {
                is EstadoLista.Exito -> adapter.submitList(estado.items)
                is EstadoLista.Error -> binding.estadoVacio.tvMensaje.text = estado.mensaje
                EstadoLista.Vacio -> {
                    adapter.submitList(emptyList())
                    if (viewModel.filtro.value == FiltroNoRealizada.TODAS && viewModel.revision.value == FiltroRevision.TODAS) {
                        binding.estadoVacio.tvMensaje.setText(R.string.admin_nr_vacio)
                    } else {
                        binding.estadoVacio.tvMensaje.text = "No hay incidencias con los filtros seleccionados."
                    }
                }
                EstadoLista.Cargando -> Unit
            }
        }
        viewModel.mensaje.observe(viewLifecycleOwner) { texto ->
            if (texto != null) {
                Toast.makeText(requireContext(), texto, Toast.LENGTH_SHORT).show()
                viewModel.consumirMensaje()
            }
        }
    }

    /** Lleva a citar con la tutoría y las dos personas que participaron. */
    private fun citar(item: NoRealizadaDto) {
        val tutoria = item.tutoria
        val materia = tutoria?.materia?.nombre?.ifBlank { null }
        val contexto = listOfNotNull(fechaHoraTutoria(tutoria).ifBlank { null }, materia).joinToString(" · ")
        findNavController().navigate(
            R.id.action_adminNoRealizadas_to_adminCitar,
            bundleOf(
                AdminCitar.ARG_TUTORIA_ID to (tutoria?.id ?: 0L),
                AdminCitar.ARG_CONTEXTO to contexto,
                AdminCitar.ARG_TUTOR_ID to (tutoria?.tutor?.id ?: 0L),
                AdminCitar.ARG_TUTOR_NOMBRE to tutoria?.tutor?.name,
                AdminCitar.ARG_ESTUDIANTE_ID to (tutoria?.estudiante?.id ?: 0L),
                AdminCitar.ARG_ESTUDIANTE_NOMBRE to tutoria?.estudiante?.name,
            ),
        )
    }

    private fun actualizarLimpiar() {
        binding.btnLimpiarFiltros.isVisible = viewModel.filtro.value != FiltroNoRealizada.TODAS ||
                viewModel.revision.value != FiltroRevision.TODAS
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}



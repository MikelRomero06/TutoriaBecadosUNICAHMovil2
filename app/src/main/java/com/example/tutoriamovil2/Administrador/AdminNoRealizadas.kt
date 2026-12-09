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
import com.example.tutoriamovil2.base.BarraListado
import com.example.tutoriamovil2.base.descargarReporte
import com.example.tutoriamovil2.red.Enlaces
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.databinding.FragmentAdminNoRealizadasBinding
import com.example.tutoriamovil2.red.dto.NoRealizadaDto

/** Tutorías no realizadas (canceladas o sin asistencia), con filtro por tipo. */
class AdminNoRealizadas : Fragment() {
    private var barraListado: BarraListado? = null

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

        configurarEncabezado(binding.encabezado, R.string.admin_nr_titulo, R.string.admin_nr_subtitulo)
        barraListado = BarraListado.insertarAntesDe(binding.tvPeriodTotal)
            .alCambiar { viewModel.filtrar(it) }
            .conExportar { formato ->
                descargarReporte(Enlaces.Reporte.NO_REALIZADAS, formato, viewModel.filtroListado.comoMapa()) { enCurso -> barraListado?.exportando(enCurso) }
            }
        binding.estadoVacio.btnReintentar.setOnClickListener { viewModel.recargar() }
        binding.btnTodas.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.TODAS) }
        binding.btnTutor.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.TUTOR) }
        binding.btnEstudiante.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.ESTUDIANTE) }
        binding.btnInasistencias.setOnClickListener { viewModel.elegirFiltro(FiltroNoRealizada.INASISTENCIAS) }

        viewModel.filtro.observe(viewLifecycleOwner) { filtro ->
            binding.btnTodas.isChecked = filtro == FiltroNoRealizada.TODAS
            binding.btnTutor.isChecked = filtro == FiltroNoRealizada.TUTOR
            binding.btnEstudiante.isChecked = filtro == FiltroNoRealizada.ESTUDIANTE
            binding.btnInasistencias.isChecked = filtro == FiltroNoRealizada.INASISTENCIAS
        }
        viewModel.total.observe(viewLifecycleOwner) {
            binding.tvPeriodTotal.text = getString(R.string.admin_nr_total, it)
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
                    binding.estadoVacio.tvMensaje.setText(R.string.admin_nr_vacio)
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

    override fun onDestroyView() {
        super.onDestroyView()
        barraListado = null
        _binding = null
    }
}

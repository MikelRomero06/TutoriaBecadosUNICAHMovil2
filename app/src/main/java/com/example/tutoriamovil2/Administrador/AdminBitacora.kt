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
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.descargarReporte
import com.example.tutoriamovil2.red.Enlaces
import com.example.tutoriamovil2.databinding.FragmentAdminBitacoraBinding
import com.example.tutoriamovil2.red.dto.BitacoraDto

/** Bitácora de eventos de las tutorías, con filtro de los que requieren atención. */
class AdminBitacora : Fragment() {

    private var _binding: FragmentAdminBitacoraBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminBitacoraViewModel by viewModels()
    private lateinit var adapter: BitacoraAdapter
    private var barraListado: BarraListado? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminBitacoraBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = BitacoraAdapter(onCitar = ::citar)
        binding.rvBitacora.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBitacora.adapter = adapter
        binding.rvBitacora.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                val lm = rv.layoutManager as LinearLayoutManager
                if (dy > 0 && lm.findLastVisibleItemPosition() >= adapter.itemCount - 2) viewModel.cargarMas()
            }
        })

        configurarEncabezado(binding.encabezado, R.string.admin_bitacora_titulo, R.string.admin_bitacora_subtitulo)
        barraListado = BarraListado.insertarAntesDe(binding.progress)
            .alCambiar { viewModel.filtrar(it) }
            .conExportar { formato ->
                descargarReporte(Enlaces.Reporte.BITACORA, formato, viewModel.filtro.comoMapa()) { enCurso -> barraListado?.exportando(enCurso) }
            }
        binding.estadoVacio.btnReintentar.setOnClickListener { viewModel.recargar() }
        // "Requiere Atención" es el único filtro que tiene la API; "Fecha" y "Usuario" no se pueden aplicar.
        binding.chipAtencion.setOnClickListener { viewModel.alternarAtencion() }

        viewModel.soloAtencion.observe(viewLifecycleOwner) { binding.chipAtencion.isChecked = it }
        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            binding.progress.isVisible = estado is EstadoLista.Cargando
            binding.rvBitacora.isVisible = estado is EstadoLista.Exito
            binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error
            binding.estadoVacio.btnReintentar.isVisible = estado is EstadoLista.Error
            when (estado) {
                is EstadoLista.Exito -> adapter.submitList(estado.items)
                is EstadoLista.Error -> binding.estadoVacio.tvMensaje.text = estado.mensaje
                EstadoLista.Vacio -> {
                    adapter.submitList(emptyList())
                    binding.estadoVacio.tvMensaje.setText(R.string.admin_bitacora_vacio)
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

    /** Cita a la persona que generó el evento. */
    private fun citar(item: BitacoraDto) {
        val actor = item.actor ?: return
        findNavController().navigate(
            R.id.action_adminBitacora_to_adminCitar,
            bundleOf(
                AdminCitar.ARG_BITACORA_ID to item.id,
                AdminCitar.ARG_CONTEXTO to getString(R.string.admin_citar_contexto_bitacora, fechaHoraIso(item.creadaEn)),
                AdminCitar.ARG_CITADO_ID to actor.id,
                AdminCitar.ARG_CITADO_NOMBRE to actor.name,
            ),
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        barraListado = null
        _binding = null
    }
}

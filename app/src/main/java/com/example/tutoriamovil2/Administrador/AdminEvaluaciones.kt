package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BarraListado
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.descargarReporte
import com.example.tutoriamovil2.red.Enlaces
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.databinding.FragmentAdminListaBinding

/** Evaluaciones de tutorías, solo lectura: resumen por tutor y lista. */
class AdminEvaluaciones : BaseFragment<FragmentAdminListaBinding>(FragmentAdminListaBinding::inflate) {

    private val modelo: AdminEvaluacionesViewModel by viewModels()
    private val adapter = EvaluacionAdminAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.gestion_evaluaciones, R.string.admin_evaluaciones_subtitulo, volver = true)
        val barra = BarraListado.insertarAntesDe(binding.progress)
        barra.alCambiar { modelo.filtrar(it) }
            .conExportar { formato ->
                descargarReporte(Enlaces.Reporte.EVALUACIONES, formato, modelo.filtro.comoMapa()) { barra.exportando(it) }
            }
        binding.rvLista.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLista.adapter = adapter
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar(forzarCarga = true) }
        binding.btnMas.setOnClickListener { modelo.cargar(mas = true) }
        binding.rvLista.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = cargarAlFinal()
        })
        modelo.estado.observe(viewLifecycleOwner) { pintar() }
        modelo.hayMas.observe(viewLifecycleOwner) { pintar() }
        modelo.cargando.observe(viewLifecycleOwner) { binding.btnMas.isEnabled = !it }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                modelo.consumirMensaje()
            }
        }
        view.entrarDesdeAbajo()
    }

    override fun onResume() {
        super.onResume()
        modelo.cargar()
    }

    private fun cargarAlFinal() {
        val lista = view?.findViewById<RecyclerView>(R.id.rvLista) ?: return
        if (modelo.errorMas || !lista.isVisible || lista.height == 0) return
        if (!lista.canScrollVertically(1)) modelo.cargar(mas = true)
    }

    private fun pintar() {
        val estado = modelo.estado.value ?: return
        binding.progress.isVisible = estado is EstadoLista.Cargando
        binding.rvLista.isVisible = estado is EstadoLista.Exito
        binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error
        binding.btnMas.isVisible = modelo.hayMas.value == true && estado is EstadoLista.Exito
        when (estado) {
            EstadoLista.Cargando -> Unit
            is EstadoLista.Exito -> {
                adapter.entregar(estado.items.first())
                view?.post { cargarAlFinal() }
            }
            EstadoLista.Vacio -> {
                binding.estadoVacio.tvMensaje.setText(R.string.admin_evaluaciones_vacio)
                binding.estadoVacio.btnReintentar.isVisible = false
            }
            is EstadoLista.Error -> {
                binding.estadoVacio.tvMensaje.text = estado.mensaje
                binding.estadoVacio.btnReintentar.isVisible = true
            }
        }
    }
}

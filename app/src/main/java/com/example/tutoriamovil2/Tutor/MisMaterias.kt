package com.example.tutoriamovil2.Tutor

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.databinding.FragmentMisMateriasBinding

class MisMaterias : BaseFragment<FragmentMisMateriasBinding>(FragmentMisMateriasBinding::inflate) {
    private val modelo: MisMateriasViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.materias_titulo, R.string.materias_limite, volver = true)
        val adaptador = MateriasAdapter(modelo.seleccionadas) { id, marcada ->
            if (marcada && modelo.seleccionadas.size >= 10) {
                Toast.makeText(requireContext(), R.string.materias_limite, Toast.LENGTH_SHORT).show()
                false
            } else {
                if (marcada) modelo.seleccionadas.add(id) else modelo.seleccionadas.remove(id)
                true
            }
        }
        binding.lista.layoutManager = LinearLayoutManager(requireContext())
        binding.lista.adapter = adaptador
        binding.btnGuardar.setOnClickListener { modelo.guardar() }
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar() }
        modelo.materias.observe(viewLifecycleOwner) {
            adaptador.mostrar(it)
            binding.estadoVacio.root.isVisible = it.isEmpty()
            binding.estadoVacio.tvMensaje.setText(R.string.materias_limite)
        }
        modelo.cargando.observe(viewLifecycleOwner) {
            binding.progress.isVisible = it
            binding.btnGuardar.isEnabled = !it
            binding.btnGuardar.setText(if (it) R.string.enviando_comun else R.string.materias_guardar)
            adaptador.bloquear(it)
        }
        modelo.error.observe(viewLifecycleOwner) {
            binding.estadoVacio.root.isVisible = it != null || modelo.materias.value?.isEmpty() == true
            binding.estadoVacio.btnReintentar.isVisible = it != null
            if (it != null) binding.estadoVacio.tvMensaje.text = it
        }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show(); modelo.mensaje.value = null }
        }
        modelo.guardado.observe(viewLifecycleOwner) {
            if (it) {
                modelo.guardado.value = false
                Toast.makeText(requireContext(), R.string.materias_guardadas, Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
        if (modelo.materias.value == null) modelo.cargar()
    }
}

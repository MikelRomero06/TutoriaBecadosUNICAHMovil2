package com.example.tutoriamovil2.Tutor

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.databinding.FragmentGestionBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MisMaterias : BaseFragment<FragmentGestionBinding>(FragmentGestionBinding::inflate) {
    private val modelo: MisMateriasViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvTitulo.setText(R.string.materias_titulo)
        binding.tvEstado.setText(R.string.materias_limite)
        binding.btnReintentar.setOnClickListener { modelo.cargar() }
        modelo.materias.observe(viewLifecycleOwner) { materias ->
            binding.tvEstado.setText(R.string.materias_limite)
            binding.contenido.removeAllViews()
            binding.ivEstado.isVisible = materias.isEmpty()
            binding.ivEstado.setImageResource(R.drawable.magnuslibros)
            val grupo = ChipGroup(requireContext())
            grupo.isSingleSelection = false
            for (materia in materias) grupo.addView(Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle).apply {
                text = materia.nombre
                isCheckable = true
                isChecked = materia.id in modelo.seleccionadas
                setOnCheckedChangeListener { _, marcado ->
                    if (marcado && modelo.seleccionadas.size >= 10) {
                        isChecked = false
                        Toast.makeText(requireContext(), R.string.materias_limite, Toast.LENGTH_SHORT).show()
                    } else if (marcado) modelo.seleccionadas.add(materia.id) else modelo.seleccionadas.remove(materia.id)
                }
            })
            binding.contenido.addView(grupo)
            binding.contenido.addView(MaterialButton(requireContext()).apply { setText(R.string.materias_guardar); setOnClickListener { modelo.guardar() } })
        }
        modelo.cargando.observe(viewLifecycleOwner) { cargando ->
            binding.progress.isVisible = cargando
            for (i in 0 until binding.contenido.childCount) {
                val hijo = binding.contenido.getChildAt(i)
                hijo.isEnabled = !cargando
                if (hijo is ChipGroup) for (j in 0 until hijo.childCount) hijo.getChildAt(j).isEnabled = !cargando
            }
        }
        modelo.error.observe(viewLifecycleOwner) {
            binding.btnReintentar.isVisible = it != null
            binding.ivEstado.isVisible = it != null || modelo.materias.value?.isEmpty() == true
            if (it != null) { binding.ivEstado.setImageResource(R.drawable.magnuspensando1); binding.tvEstado.text = it }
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
        view.entrarDesdeAbajo()
        if (modelo.materias.value == null) modelo.cargar()
    }
}

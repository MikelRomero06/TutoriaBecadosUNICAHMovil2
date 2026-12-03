package com.example.tutoriamovil2.Tutor

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.databinding.ItemMateriaCheckBinding
import com.example.tutoriamovil2.red.dto.MateriaSeleccionDto

class MateriasAdapter(
    private val seleccionadas: Set<Long>,
    private val alElegir: (Long, Boolean) -> Boolean,
) : RecyclerView.Adapter<MateriasAdapter.Fila>() {
    private var materias = emptyList<MateriaSeleccionDto>()
    private var bloqueado = false
    fun mostrar(items: List<MateriaSeleccionDto>) { materias = items; notifyDataSetChanged() }
    fun bloquear(valor: Boolean) { bloqueado = valor; notifyDataSetChanged() }
    class Fila(val binding: ItemMateriaCheckBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Fila(ItemMateriaCheckBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun getItemCount() = materias.size
    override fun onBindViewHolder(holder: Fila, position: Int) = with(holder.binding) {
        val materia = materias[position]
        tvNombre.text = materia.nombre
        check.isChecked = materia.id in seleccionadas
        root.isChecked = check.isChecked
        root.isEnabled = !bloqueado
        root.setOnClickListener {
            if (!bloqueado && alElegir(materia.id, !check.isChecked)) {
                check.isChecked = materia.id in seleccionadas
                root.isChecked = check.isChecked
            }
        }
    }
}

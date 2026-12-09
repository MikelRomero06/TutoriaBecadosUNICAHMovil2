package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BarraListado
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.confirmarAccion
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.base.mostrarErrorCampo
import com.example.tutoriamovil2.databinding.FragmentAdminListaBinding
import com.example.tutoriamovil2.databinding.ItemCampusBinding
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.CampusAdminDto
import com.example.tutoriamovil2.red.dto.CampusPeticion
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Campus del programa: buscar, crear, editar y activar o desactivar (solo admin principal). */
class AdminCampus : BaseFragment<FragmentAdminListaBinding>(FragmentAdminListaBinding::inflate) {
    private val modelo: AdminCampusViewModel by viewModels()
    private lateinit var adapter: CampusAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.campus_titulo, R.string.campus_subtitulo, volver = true)
        if (parentFragment is AdminCatalogo) binding.encabezado.root.isVisible = false
        adapter = CampusAdapter(onEditar = ::formulario, onEstado = ::confirmarEstado)
        binding.rvLista.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLista.adapter = adapter
        binding.btnMas.isVisible = false

        BarraListado.insertarAntesDe(binding.progress)
            .conOrden(false)
            .conFechas(false)
            .alCambiar { modelo.buscar(it.buscar) }
        val nuevo = MaterialButton(requireContext(), null, 0).apply {
            setText(R.string.campus_nuevo)
            setOnClickListener { formulario(null) }
        }
        val padre = binding.progress.parent as ViewGroup
        val margen = (20 * resources.displayMetrics.density).toInt()
        padre.addView(nuevo, padre.indexOfChild(binding.progress), ViewGroup.MarginLayoutParams(-1, -2).apply {
            setMargins(margen, margen / 2, margen, 0)
        })

        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar() }
        modelo.estado.observe(viewLifecycleOwner) { estado ->
            binding.progress.isVisible = estado is EstadoLista.Cargando
            binding.rvLista.isVisible = estado is EstadoLista.Exito
            binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error
            binding.estadoVacio.btnReintentar.isVisible = estado is EstadoLista.Error
            when (estado) {
                is EstadoLista.Exito -> adapter.submitList(estado.items)
                EstadoLista.Vacio -> binding.estadoVacio.tvMensaje.setText(R.string.campus_vacio)
                is EstadoLista.Error -> binding.estadoVacio.tvMensaje.text = estado.mensaje
                EstadoLista.Cargando -> Unit
            }
        }
        modelo.guardando.observe(viewLifecycleOwner) { nuevo.isEnabled = !it }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                modelo.consumirMensaje()
            }
        }
        view.entrarDesdeAbajo()
    }

    /** Desactivar pide confirmación; activar es directo. */
    private fun confirmarEstado(campus: CampusAdminDto) {
        if (!campus.activo) {
            modelo.cambiarActivo(campus)
            return
        }
        confirmarAccion(this, R.string.campus_desactivar_titulo, R.string.campus_desactivar_mensaje, R.string.campus_desactivar) {
            modelo.cambiarActivo(campus)
        }
    }

    /** Formulario de alta (`campus` nulo) o edición. Los errores 422 salen en cada campo. */
    private fun formulario(campus: CampusAdminDto?) {
        val vista = layoutInflater.inflate(R.layout.dialogo_campus, null)
        val nombre = vista.findViewById<EditText>(R.id.campusNombre)
        val ciudad = vista.findViewById<EditText>(R.id.campusCiudad)
        val direccion = vista.findViewById<EditText>(R.id.campusDireccion)
        val telefono = vista.findViewById<EditText>(R.id.campusTelefono)
        val general = vista.findViewById<TextView>(R.id.campusErrorGeneral)
        campus?.let {
            nombre.setText(it.nombre)
            ciudad.setText(it.ciudad)
            direccion.setText(it.direccion)
            telefono.setText(it.telefono)
        }
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (campus == null) R.string.campus_nuevo else R.string.campus_editar)
            .setView(vista)
            .setNegativeButton(R.string.gestion_cancelar, null)
            .setPositiveButton(R.string.campus_guardar, null)
            .create()
        val campos = mapOf("nombre" to nombre, "ciudad" to ciudad, "direccion" to direccion, "telefono" to telefono)
        dialogo.setOnShowListener {
            val guardar = dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
            guardar.setOnClickListener {
                campos.values.forEach { it.mostrarErrorCampo(null) }
                general.isVisible = false
                when {
                    nombre.text.isBlank() -> nombre.mostrarErrorCampo(getString(R.string.campus_requerido))
                    ciudad.text.isBlank() -> ciudad.mostrarErrorCampo(getString(R.string.campus_requerido))
                    direccion.text.isBlank() -> direccion.mostrarErrorCampo(getString(R.string.campus_requerido))
                    else -> modelo.guardar(
                        campus?.id,
                        CampusPeticion(
                            nombre = nombre.text.toString().trim(),
                            ciudad = ciudad.text.toString().trim(),
                            direccion = direccion.text.toString().trim(),
                            telefono = telefono.text.toString().trim().takeIf { it.isNotEmpty() },
                            activo = campus?.activo ?: true,
                        ),
                    )
                }
            }
            modelo.guardando.observe(viewLifecycleOwner) { guardar.isEnabled = !it }
        }
        modelo.resultadoGuardado.value = null
        modelo.resultadoGuardado.observe(viewLifecycleOwner) { res ->
            if (res == null || !dialogo.isShowing) return@observe
            when (res) {
                is Resultado.Exito -> dialogo.dismiss()
                is Resultado.ErrorValidacion -> {
                    var colocado = false
                    res.errores.forEach { (clave, mensajes) ->
                        campos[clave]?.let { it.mostrarErrorCampo(mensajes.firstOrNull()); colocado = true }
                    }
                    if (!colocado) {
                        general.text = res.mensaje
                        general.isVisible = true
                    }
                }
                else -> {
                    general.text = res.mensajeError()
                    general.isVisible = true
                }
            }
            modelo.resultadoGuardado.value = null
        }
        dialogo.show()
    }
}

private class CampusAdapter(
    private val onEditar: (CampusAdminDto) -> Unit,
    private val onEstado: (CampusAdminDto) -> Unit,
) : ListAdapter<CampusAdminDto, CampusAdapter.Fila>(object : DiffUtil.ItemCallback<CampusAdminDto>() {
    override fun areItemsTheSame(a: CampusAdminDto, b: CampusAdminDto) = a.id == b.id
    override fun areContentsTheSame(a: CampusAdminDto, b: CampusAdminDto) = a == b
}) {
    class Fila(val b: ItemCampusBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(padre: ViewGroup, tipo: Int) =
        Fila(ItemCampusBinding.inflate(LayoutInflater.from(padre.context), padre, false))

    override fun onBindViewHolder(fila: Fila, posicion: Int) {
        val c = getItem(posicion)
        val ctx = fila.b.root.context
        fila.b.tvNombre.text = c.nombre
        fila.b.tvDetalle.text = listOfNotNull(c.ciudad, c.direccion, c.telefono)
            .filter { it.isNotBlank() }.joinToString("\n")
            .let { base ->
                if (c.usuariosActivos != null) base + "\n" + ctx.getString(R.string.campus_usuarios_activos, c.usuariosActivos) else base
            }
        fila.b.tvEstado.setText(if (c.activo) R.string.campus_activo else R.string.campus_inactivo)
        fila.b.tvEstado.setTextColor(ContextCompat.getColor(ctx, if (c.activo) R.color.success else R.color.grey))
        fila.b.btnEstado.setText(if (c.activo) R.string.campus_desactivar else R.string.campus_activar)
        fila.b.btnEditar.setOnClickListener { onEditar(c) }
        fila.b.btnEstado.setOnClickListener { onEstado(c) }
    }
}

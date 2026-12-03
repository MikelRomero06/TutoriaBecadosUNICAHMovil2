package com.example.tutoriamovil2.perfil

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.base.prepararFormulario
import com.example.tutoriamovil2.base.campoContenedor
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentSolicitarEdicionBinding
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.EdicionPerfilPeticion

class SolicitarEdicionFragment : Fragment(R.layout.fragment_solicitar_edicion) {
    private val modelo: EdicionPerfilViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentSolicitarEdicionBinding.bind(view)
        var poblado = false
        prepararFormulario(b.btnEnviarFormulario, b.etNombreEdicion, b.etCuentaEdicion, b.etMotivoEdicion, aviso = b.tvErrorFormulario)
        b.btnVolver.setOnClickListener { findNavController().navigateUp() }
        fun habilitar() {
            b.btnEnviarFormulario.isEnabled = modelo.cargando.value != true && modelo.pendiente.value != true
            b.btnEnviarFormulario.setText(when { modelo.cargando.value == true -> R.string.enviando_comun; modelo.error.value != null -> R.string.reintentar_comun; else -> R.string.edicion_enviar })
        }
        modelo.datos.observe(viewLifecycleOwner) { datos ->
            if (datos == null || poblado) return@observe
            poblado = true
            if (savedInstanceState == null) {
                b.etNombreEdicion.setText(datos.usuario.name)
                b.etCuentaEdicion.setText(datos.usuario.numeroCuenta)
            }
            b.carreraEdicion.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, datos.carreras.map { it.nombre })
            b.campusEdicion.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, datos.campus.map { it.nombre })
            if (savedInstanceState == null) {
                b.carreraEdicion.setSelection(datos.carreras.indexOfFirst { it.id == datos.usuario.carreraId }.coerceAtLeast(0))
                b.campusEdicion.setSelection(datos.campus.indexOfFirst { it.id == datos.usuario.campus?.id }.coerceAtLeast(0))
            }
            habilitar()
        }
        modelo.solicitudes.observe(viewLifecycleOwner) { solicitudes ->
            val pendiente = solicitudes.firstOrNull { it.estado == "PENDIENTE" }
            val rechazada = solicitudes.firstOrNull { it.estado == "RECHAZADA" }
            b.tvEstadoEdicion.text = listOfNotNull(
                pendiente?.let { getString(R.string.edicion_pendiente) },
                rechazada?.let { getString(R.string.edicion_rechazada, it.motivoRechazo.orEmpty()) },
                if (solicitudes.isEmpty()) getString(R.string.edicion_sin_solicitudes) else null,
            ).joinToString("\n\n")
        }
        modelo.pendiente.observe(viewLifecycleOwner) { habilitar() }
        modelo.cargando.observe(viewLifecycleOwner) { b.progresoFormulario.isVisible = it; habilitar() }
        modelo.error.observe(viewLifecycleOwner) {
            b.tvErrorFormulario.text = it
            b.tvErrorFormulario.isVisible = it != null
            habilitar()
        }
        b.btnEnviarFormulario.setOnClickListener {
            if (modelo.error.value != null) { modelo.cargar(); return@setOnClickListener }
            val datos = modelo.datos.value ?: return@setOnClickListener
            val nombre = b.etNombreEdicion.text.toString().trim()
            val cuenta = b.etCuentaEdicion.text.toString().trim()
            val motivo = b.etMotivoEdicion.text.toString().trim()
            val carrera = datos.carreras.getOrNull(b.carreraEdicion.selectedItemPosition)
            val campus = datos.campus.getOrNull(b.campusEdicion.selectedItemPosition)
            b.etNombreEdicion.campoContenedor()?.error = null; b.etCuentaEdicion.campoContenedor()?.error = null; b.etMotivoEdicion.campoContenedor()?.error = null
            b.tvErrorFormulario.isVisible = false
            when {
                nombre.isBlank() -> b.etNombreEdicion.campoContenedor()?.error = getString(R.string.edicion_error_nombre)
                !cuenta.matches(Regex("[0-9]{13}")) -> b.etCuentaEdicion.campoContenedor()?.error = getString(R.string.edicion_error_cuenta)
                motivo.length !in 10..500 -> b.etMotivoEdicion.campoContenedor()?.error = getString(R.string.edicion_error_motivo)
                carrera == null || campus == null -> { b.tvErrorFormulario.text = getString(R.string.edicion_error_catalogo); b.tvErrorFormulario.isVisible = true }
                else -> modelo.enviar(EdicionPerfilPeticion(nombre, cuenta, carrera.id, campus.id, motivo))
            }
        }
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            if (res is Resultado.Exito) Toast.makeText(requireContext(), getString(R.string.edicion_exito), Toast.LENGTH_LONG).show()
            else {
                b.tvErrorFormulario.text = if (res is Resultado.ErrorValidacion) res.errores.values.flatten().joinToString("\n") else res.mensajeError()
                b.tvErrorFormulario.isVisible = true
                if (res is Resultado.ErrorValidacion) {
                    b.etNombreEdicion.campoContenedor()?.error = res.errores["name"]?.firstOrNull()
                    b.etCuentaEdicion.campoContenedor()?.error = res.errores["numero_cuenta"]?.firstOrNull()
                    b.etMotivoEdicion.campoContenedor()?.error = res.errores["motivo"]?.firstOrNull()
                }
            }
        }
        modelo.iniciar()
    }
}

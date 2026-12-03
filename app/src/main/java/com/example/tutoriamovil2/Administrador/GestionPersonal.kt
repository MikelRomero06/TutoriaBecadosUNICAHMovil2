package com.example.tutoriamovil2.Administrador

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.databinding.FragmentGestionBinding
import com.example.tutoriamovil2.red.dto.CrearPersonalPeticion
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class GestionPersonal : BaseFragment<FragmentGestionBinding>(FragmentGestionBinding::inflate) {
    private val modelo: PersonalViewModel by viewModels()
    private var dialogoClave: androidx.appcompat.app.AlertDialog? = null
    private val admins get() = arguments?.getBoolean("admins") == true
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvTitulo.setText(if (admins) R.string.gestion_administradores else R.string.gestion_validadores)
        binding.btnReintentar.setOnClickListener { modelo.iniciar(admins) }
        binding.btnMas.setOnClickListener { modelo.cargar(false) }
        modelo.estado.observe(viewLifecycleOwner) { estado ->
            binding.progress.isVisible = estado is EstadoLista.Cargando
            binding.ivEstado.isVisible = estado is EstadoLista.Error || estado is EstadoLista.Vacio
            binding.ivEstado.setImageResource(if (estado is EstadoLista.Error) R.drawable.magnuspensando1 else R.drawable.magnuslibros)
            binding.btnReintentar.isVisible = estado is EstadoLista.Error
            binding.tvEstado.text = when (estado) {
                is EstadoLista.Error -> estado.mensaje
                EstadoLista.Vacio -> getString(R.string.personal_vacio)
                else -> ""
            }
            binding.contenido.removeAllViews()
            if (estado is EstadoLista.Exito || estado is EstadoLista.Vacio) boton(R.string.gestion_crear) { crear() }
            if (estado is EstadoLista.Exito) for (u in estado.items) {
                binding.contenido.addView(TextView(requireContext()).apply {
                    text = getString(R.string.gestion_persona, u.name, u.email, u.campus?.nombre.orEmpty(), getString(if (u.activo) R.string.gestion_activo else R.string.gestion_inactivo))
                    textSize = 16f
                    setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.primary))
                    setPadding(0, 24, 0, 8)
                })
                if (!admins) {
                    boton(if (u.activo) R.string.gestion_desactivar else R.string.gestion_activar) {
                        MaterialAlertDialogBuilder(requireContext()).setTitle(if (u.activo) R.string.gestion_desactivar else R.string.gestion_activar)
                            .setMessage(u.name).setNegativeButton(R.string.gestion_cancelar, null)
                            .setPositiveButton(R.string.gestion_continuar) { _, _ -> modelo.cambiarActivo(u) }.show()
                    }
                    boton(R.string.gestion_restablecer) {
                        MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.gestion_restablecer)
                            .setMessage(R.string.gestion_restablecer_aviso).setNegativeButton(R.string.gestion_cancelar, null)
                            .setPositiveButton(R.string.gestion_continuar) { _, _ -> modelo.restablecer(u.id) }.show()
                    }
                }
            }
            bloquear()
        }
        modelo.hayMas.observe(viewLifecycleOwner) { binding.btnMas.isVisible = it }
        modelo.cargando.observe(viewLifecycleOwner) { binding.btnMas.isEnabled = !it }
        modelo.procesando.observe(viewLifecycleOwner) { bloquear() }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show(); modelo.mensaje.value = null }
        }
        modelo.clave.observe(viewLifecycleOwner) { clave ->
            if (clave != null) {
                modelo.clave.value = null
                dialogoClave = MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.gestion_clave_nueva)
                    .setMessage(clave).setNegativeButton(R.string.gestion_cerrar, null)
                    .setPositiveButton(R.string.gestion_copiar) { _, _ ->
                        (requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .setPrimaryClip(ClipData.newPlainText(getString(R.string.gestion_clave), clave))
                    }.show()
                dialogoClave?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        view.entrarDesdeAbajo()
        modelo.iniciar(admins)
    }
    private fun bloquear() {
        for (i in 0 until binding.contenido.childCount) binding.contenido.getChildAt(i).isEnabled = modelo.procesando.value != true
    }
    private fun boton(texto: Int, accion: () -> Unit) {
        binding.contenido.addView(MaterialButton(requireContext()).apply { setText(texto); setOnClickListener { accion() } })
    }
    private fun crear() {
        val vista = layoutInflater.inflate(R.layout.dialogo_crear_personal, null)
        val nombre = vista.findViewById<EditText>(R.id.nombre)
        val correo = vista.findViewById<EditText>(R.id.correo)
        val clave = vista.findViewById<EditText>(R.id.clave)
        val confirmacion = vista.findViewById<EditText>(R.id.confirmacion)
        val campus = vista.findViewById<Spinner>(R.id.campus)
        campus.isVisible = modelo.principal.value == true
        val opciones = modelo.campus.value.orEmpty()
        campus.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, opciones.map { it.nombre })
        val dialogo = MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.gestion_crear).setView(vista)
            .setNegativeButton(R.string.gestion_cancelar, null).setPositiveButton(R.string.gestion_crear, null).create()
        dialogo.setOnShowListener {
            dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                when {
                    nombre.text.isBlank() -> nombre.error = getString(R.string.gestion_requerido)
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(correo.text.toString().trim()).matches() -> correo.error = getString(R.string.gestion_correo_invalido)
                    clave.text.length < 8 -> clave.error = getString(R.string.gestion_clave_minima)
                    clave.text.toString() != confirmacion.text.toString() -> confirmacion.error = getString(R.string.gestion_claves_distintas)
                    campus.isVisible && opciones.isEmpty() -> Toast.makeText(requireContext(), R.string.gestion_campus_faltante, Toast.LENGTH_LONG).show()
                    else -> {
                        modelo.crear(CrearPersonalPeticion(nombre.text.toString().trim(), correo.text.toString().trim(), clave.text.toString(), confirmacion.text.toString(),
                            if (campus.isVisible) opciones[campus.selectedItemPosition].id else null, if (admins) "ADMIN" else null))
                        clave.text.clear(); confirmacion.text.clear(); dialogo.dismiss()
                    }
                }
            }
        }
        dialogo.show()
    }
    override fun onDestroyView() {
        dialogoClave?.dismiss()
        dialogoClave = null
        super.onDestroyView()
    }
}

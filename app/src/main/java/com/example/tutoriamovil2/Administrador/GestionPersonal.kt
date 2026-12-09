package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.BarraListado
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.base.mostrarErrorCampo
import com.example.tutoriamovil2.base.protegerContenido
import com.example.tutoriamovil2.databinding.FragmentGestionPersonalBinding
import com.example.tutoriamovil2.red.dto.CrearPersonalPeticion
import com.example.tutoriamovil2.red.dto.UsuarioDto
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class GestionPersonal : BaseFragment<FragmentGestionPersonalBinding>(FragmentGestionPersonalBinding::inflate) {
    private val modelo: PersonalViewModel by viewModels()
    private var dialogoClave: androidx.appcompat.app.AlertDialog? = null
    private var campoClave: EditText? = null
    private var dialogoCrear: androidx.appcompat.app.AlertDialog? = null
    private var dialogoEstado: androidx.appcompat.app.AlertDialog? = null
    private var camposCrear: Map<String, EditText> = emptyMap()
    private val admins get() = arguments?.getBoolean("admins") == true
    private lateinit var adaptador: PersonalAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(
            binding.encabezado,
            if (admins) R.string.gestion_administradores else R.string.gestion_validadores,
            if (admins) R.string.personal_subtitulo_administradores else R.string.personal_subtitulo_validadores,
            volver = true,
        )
        binding.btnNuevo.setText(if (admins) R.string.personal_nuevo_administrador else R.string.personal_nuevo_validador)
        binding.btnNuevo.setOnClickListener { crear() }
        BarraListado.insertarAntesDe(binding.btnNuevo).conOrden(false).alCambiar { modelo.filtrar(it) }
        adaptador = PersonalAdapter(
            ::confirmarCambioEstado,
            { restablecer(it.id) },
            conRestablecer = !admins,
            puedeCambiarEstado = !admins,
            esListaAdmins = admins,
            alCambiarPrincipal = ::confirmarPrincipal,
        )
        binding.lista.layoutManager = LinearLayoutManager(requireContext())
        binding.lista.adapter = adaptador
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.iniciar(admins) }
        binding.btnMas.setOnClickListener { modelo.cargar(false) }

        modelo.estado.observe(viewLifecycleOwner) { estado ->
            binding.progress.isVisible = estado is EstadoLista.Cargando
            binding.btnNuevo.isVisible = estado is EstadoLista.Exito || estado is EstadoLista.Vacio
            binding.lista.isVisible = estado is EstadoLista.Exito
            binding.estadoVacio.root.isVisible = estado is EstadoLista.Error || estado is EstadoLista.Vacio
            binding.estadoVacio.btnReintentar.isVisible = estado is EstadoLista.Error
            binding.estadoVacio.tvMensaje.text = when (estado) {
                is EstadoLista.Error -> estado.mensaje
                EstadoLista.Vacio -> getString(R.string.personal_vacio)
                else -> ""
            }
            adaptador.mostrar(if (estado is EstadoLista.Exito) estado.items else emptyList())
        }
        modelo.principal.observe(viewLifecycleOwner) {
            adaptador.permitirCambioEstado(PersonalViewModel.puedeCambiarEstadoPersonal(admins, it == true))
            adaptador.definirPrincipal(it == true)
        }
        modelo.hayMas.observe(viewLifecycleOwner) { binding.btnMas.isVisible = it }
        modelo.cargando.observe(viewLifecycleOwner) { binding.btnMas.isEnabled = !it }
        modelo.procesando.observe(viewLifecycleOwner) {
            adaptador.bloquear(it == true)
            binding.btnNuevo.isEnabled = it != true
        }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show(); modelo.mensaje.value = null }
        }
        modelo.claveCambiada.observe(viewLifecycleOwner) { texto ->
            if (texto != null) {
                modelo.claveCambiada.value = null
                dialogoClave?.dismiss()
                Toast.makeText(requireContext(), texto, Toast.LENGTH_LONG).show()
            }
        }
        modelo.erroresClave.observe(viewLifecycleOwner) { errores ->
            if (errores != null) {
                modelo.erroresClave.value = null
                campoClave?.mostrarErrorCampo(errores["password"]?.joinToString("\n"))
                val otros = errores.filterKeys { it != "password" }.values.flatten()
                if (otros.isNotEmpty()) Toast.makeText(requireContext(), otros.joinToString("\n"), Toast.LENGTH_LONG).show()
            }
        }
        modelo.creado.observe(viewLifecycleOwner) {
            if (it == true) { modelo.creado.value = null; dialogoCrear?.dismiss() }
        }
        modelo.erroresCrear.observe(viewLifecycleOwner) { errores ->
            if (errores != null) {
                modelo.erroresCrear.value = null
                // El diálogo sigue abierto: cada error va bajo su campo.
                errores.forEach { (campo, textos) -> camposCrear[campo]?.mostrarErrorCampo(textos.joinToString("\n")) }
                val otros = errores.filterKeys { it !in camposCrear }.values.flatten()
                if (otros.isNotEmpty()) Toast.makeText(requireContext(), otros.joinToString("\n"), Toast.LENGTH_LONG).show()
            }
        }
        view.entrarDesdeAbajo()
        modelo.iniciar(admins)
    }

    private fun confirmarCambioEstado(u: UsuarioDto) {
        dialogoEstado?.dismiss()
        dialogoEstado = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (u.activo) R.string.gestion_desactivar else R.string.gestion_activar)
            .setMessage(getString(if (u.activo) R.string.personal_desactivar_mensaje else R.string.personal_activar_mensaje, u.name))
            .setNegativeButton(R.string.gestion_cancelar, null)
            .setPositiveButton(if (u.activo) R.string.gestion_desactivar else R.string.gestion_activar) { _, _ -> modelo.cambiarActivo(u) }
            .show()
    }

    private fun confirmarPrincipal(u: UsuarioDto) {
        dialogoEstado?.dismiss()
        val quitar = u.esAdminPrincipal
        dialogoEstado = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (quitar) R.string.personal_quitar_principal else R.string.personal_hacer_principal)
            .setMessage(getString(if (quitar) R.string.personal_quitar_principal_mensaje else R.string.personal_hacer_principal_mensaje, u.name))
            .setNegativeButton(R.string.gestion_cancelar, null)
            .setPositiveButton(if (quitar) R.string.personal_quitar_principal else R.string.personal_hacer_principal) { _, _ -> modelo.cambiarPrincipal(u) }
            .show()
    }

    private fun restablecer(id: Long) {
        val vista = layoutInflater.inflate(R.layout.dialogo_restablecer_clave, null)
        val clave = vista.findViewById<EditText>(R.id.claveNueva)
        val confirmacion = vista.findViewById<EditText>(R.id.claveConfirmacion)
        campoClave = clave
        val dialogo = MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.gestion_restablecer).setView(vista)
            .setNegativeButton(R.string.gestion_cancelar, null).setPositiveButton(R.string.gestion_continuar, null).create()
        dialogo.setOnShowListener {
            dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                // Se borran los errores del intento anterior para no mostrar uno ya corregido.
                listOf(clave, confirmacion).forEach { it.mostrarErrorCampo(null) }
                when {
                    clave.text.length < 8 -> clave.mostrarErrorCampo(getString(R.string.gestion_clave_minima))
                    clave.text.toString() != confirmacion.text.toString() -> confirmacion.mostrarErrorCampo(getString(R.string.gestion_claves_distintas))
                    else -> modelo.restablecer(id, clave.text.toString(), confirmacion.text.toString())
                }
            }
        }
        dialogo.setOnDismissListener { clave.text.clear(); confirmacion.text.clear(); campoClave = null }
        dialogoClave = dialogo
        dialogo.show()
        dialogo.window?.protegerContenido()
    }
    private fun crear() {
        val vista = layoutInflater.inflate(R.layout.dialogo_crear_personal, null)
        val nombre = vista.findViewById<EditText>(R.id.nombre)
        val correo = vista.findViewById<EditText>(R.id.correo)
        val clave = vista.findViewById<EditText>(R.id.clave)
        val confirmacion = vista.findViewById<EditText>(R.id.confirmacion)
        val campus = vista.findViewById<Spinner>(R.id.campus)
        val adminPrincipal = vista.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.adminPrincipal)
        val ayudaAdminCampus = vista.findViewById<android.widget.TextView>(R.id.ayudaAdminCampus)
        // El validador queda en el campus de quien lo crea; solo el principal elige campus al crear admins.
        val elegirCampus = admins && modelo.principal.value == true
        campus.isVisible = elegirCampus
        adminPrincipal.isVisible = elegirCampus
        ayudaAdminCampus.isVisible = admins && !elegirCampus
        val opciones = modelo.campus.value.orEmpty()
        campus.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, opciones.map { it.nombre })
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (admins) R.string.personal_nuevo_administrador else R.string.personal_nuevo_validador).setView(vista)
            .setNegativeButton(R.string.gestion_cancelar, null).setPositiveButton(R.string.gestion_crear, null).create()
        dialogo.setOnShowListener {
            dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                listOf(nombre, correo, clave, confirmacion).forEach { it.mostrarErrorCampo(null) }
                when {
                    nombre.text.isBlank() -> nombre.mostrarErrorCampo(getString(R.string.gestion_requerido))
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(correo.text.toString().trim()).matches() -> correo.mostrarErrorCampo(getString(R.string.gestion_correo_invalido))
                    clave.text.length < 8 -> clave.mostrarErrorCampo(getString(R.string.gestion_clave_minima))
                    clave.text.toString() != confirmacion.text.toString() -> confirmacion.mostrarErrorCampo(getString(R.string.gestion_claves_distintas))
                    elegirCampus && opciones.isEmpty() -> Toast.makeText(requireContext(), R.string.gestion_campus_faltante, Toast.LENGTH_LONG).show()
                    else -> {
                        val datos = if (admins && !elegirCampus) {
                            CrearPersonalPeticion.paraAdminCampus(
                                nombre.text.toString().trim(), correo.text.toString().trim(),
                                clave.text.toString(), confirmacion.text.toString(),
                            )
                        } else {
                            CrearPersonalPeticion(
                                nombre.text.toString().trim(), correo.text.toString().trim(),
                                clave.text.toString(), confirmacion.text.toString(),
                                if (elegirCampus) opciones[campus.selectedItemPosition].id else null,
                                if (admins) "ADMIN" else null,
                                if (elegirCampus) adminPrincipal.isChecked else null,
                            )
                        }
                        modelo.crear(datos)
                    }
                }
            }
        }
        camposCrear = mapOf("name" to nombre, "email" to correo, "password" to clave, "password_confirmation" to confirmacion)
        dialogo.setOnDismissListener { clave.text.clear(); confirmacion.text.clear(); camposCrear = emptyMap(); dialogoCrear = null }
        dialogoCrear = dialogo
        dialogo.show()
        // El diálogo lleva contraseñas: no se permiten capturas.
        dialogo.window?.protegerContenido()
    }

    override fun onDestroyView() {
        dialogoClave?.dismiss()
        dialogoClave = null
        dialogoCrear?.dismiss()
        dialogoEstado?.dismiss()
        dialogoEstado = null
        campoClave = null
        super.onDestroyView()
    }
}

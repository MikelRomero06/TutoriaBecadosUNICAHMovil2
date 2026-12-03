package com.example.tutoriamovil2.Login

import androidx.core.widget.doAfterTextChanged
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.prepararCampos
import com.example.tutoriamovil2.base.mostrarErrorCampo
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.FotoElegida
import com.example.tutoriamovil2.databinding.FragmentCompletarPerfilBinding
import com.example.tutoriamovil2.red.dto.cuentaEnRevision

class CompletarPerfilFragment : Fragment() {

    private var _binding: FragmentCompletarPerfilBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistroViewModel by activityViewModels()

    private var carreraId: Long = 0L
    private var campusId: Long = 0L
    private var foto: FotoElegida? = null

    private val elegirFoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) cargarFoto(uri)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCompletarPerfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarEncabezado(binding.encabezado, R.string.auth_titulo_completar, volver = true)
        binding.encabezado.tvPaso.apply { setText(R.string.auth_paso_tres_tres); visibility = View.VISIBLE }
        binding.btnAgregarFoto.setOnClickListener { elegirFoto.launch("image/*") }
        binding.btnCrearCuentaFinal.setOnClickListener { if (binding.btnCrearCuentaFinal.isEnabled) enviar() }
        prepararCampos(listOf(binding.etNombre, binding.etNumeroCuenta, binding.etTelefono, binding.etPassReg, binding.etConfirmPass), binding.btnCrearCuentaFinal, binding.tvError)
        listOf(binding.spinnerCarrera, binding.spinnerCampus).forEach { campo ->
            campo.doAfterTextChanged { campo.mostrarErrorCampo(null); binding.tvError.visibility = View.GONE }
        }

        observarCarreras()
        observarCampus()
        observarCompletar()
        viewModel.cargarCarreras()
        viewModel.cargarCampus()
    }

    private fun observarCarreras() {
        viewModel.carrerasEstado.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is PasoRegistro.Ok -> llenarCarreras()
                is PasoRegistro.Error -> mostrarError(estado.mensaje)
                else -> Unit
            }
        }
    }

    private fun llenarCarreras() {
        val nombres = viewModel.carreras.map { it.nombre }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, nombres)
        binding.spinnerCarrera.setAdapter(adapter)
        binding.spinnerCarrera.setOnClickListener {
            binding.spinnerCarrera.showDropDown()
        }
        binding.spinnerCarrera.setOnItemClickListener { _, _, posicion, _ ->
            carreraId = viewModel.carreras[posicion].id
        }
    }

    private fun observarCampus() {
        viewModel.campusEstado.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is PasoRegistro.Ok -> llenarCampus()
                is PasoRegistro.Error -> mostrarError(estado.mensaje)
                else -> Unit
            }
        }
    }

    private fun llenarCampus() {
        val nombres = viewModel.campus.map { it.nombre }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, nombres)
        binding.spinnerCampus.setAdapter(adapter)
        binding.spinnerCampus.setOnClickListener {
            binding.spinnerCampus.showDropDown()
        }
        binding.spinnerCampus.setOnItemClickListener { _, _, posicion, _ ->
            campusId = viewModel.campus[posicion].id
        }
    }

    private fun observarCompletar() {
        viewModel.completarEstado.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is PasoRegistro.Inicial -> Unit
                is PasoRegistro.Cargando -> mostrarCargando(true)
                is PasoRegistro.Error -> {
                    mostrarCargando(false)
                    val campos = mapOf("name" to binding.etNombre, "numero_cuenta" to binding.etNumeroCuenta,
                        "telefono" to binding.etTelefono, "password" to binding.etPassReg, "password_confirmation" to binding.etConfirmPass,
                        "carrera_id" to binding.spinnerCarrera, "campus_id" to binding.spinnerCampus)
                    estado.campos.forEach { (nombre, errores) -> campos[nombre]?.mostrarErrorCampo(errores.firstOrNull()) }
                    if (estado.campos.keys.none { it in campos }) mostrarError(estado.mensaje)
                }
                is PasoRegistro.Ok -> {
                    mostrarCargando(false)
                    val usuario = viewModel.usuarioCreado
                    viewModel.reiniciar()
                    // La cuenta nueva queda pendiente de revisión; si el servidor ya la dejó activa, se entra directo.
                    if (usuario == null || usuario.cuentaEnRevision) irARevision() else entrar(usuario)
                }
                else -> Unit
            }
        }
    }

    private fun enviar() {
        binding.tvError.visibility = View.GONE
        val validaciones = listOf(
            Triple(binding.etNombre, binding.etNombre.text.isNullOrBlank(), R.string.auth_nombre_requerido),
            Triple(binding.spinnerCarrera, carreraId <= 0, R.string.auth_carrera_requerida),
            Triple(binding.spinnerCampus, campusId <= 0, R.string.auth_campus_requerido),
            Triple(binding.etNumeroCuenta, !ReglasCuenta.numeroCuentaValido(ReglasCuenta.soloDigitos(binding.etNumeroCuenta.text.toString())), R.string.auth_cuenta_invalida),
            Triple(binding.etTelefono, binding.etTelefono.text.toString().count { it.isDigit() } != 8, R.string.auth_telefono_invalido),
            Triple(binding.etPassReg, binding.etPassReg.text.isNullOrEmpty(), R.string.auth_password_requerida),
            Triple(binding.etConfirmPass, binding.etPassReg.text.toString() != binding.etConfirmPass.text.toString(), R.string.auth_password_distintas),
        )
        validaciones.forEach { (campo, invalido, mensaje) -> campo.mostrarErrorCampo(if (invalido) getString(mensaje) else null) }
        if (validaciones.any { it.second }) { validaciones.first { it.second }.first.requestFocus(); return }
        viewModel.crearCuenta(
            nombre = binding.etNombre.text?.toString().orEmpty(),
            carreraId = carreraId,
            campusId = campusId,
            numeroCuenta = binding.etNumeroCuenta.text?.toString().orEmpty(),
            telefono = binding.etTelefono.text?.toString().orEmpty(),
            password = binding.etPassReg.text?.toString().orEmpty(),
            confirmar = binding.etConfirmPass.text?.toString().orEmpty(),
            foto = foto,
        )
    }

    private fun cargarFoto(uri: Uri) {
        when (val lectura = LectorFoto.leer(requireContext(), uri)) {
            is LecturaFoto.Error -> mostrarError(lectura.mensaje)
            is LecturaFoto.Ok -> {
                foto = lectura.foto
                binding.tvError.visibility = View.GONE
                binding.ivFoto.imageTintList = null
                binding.ivFoto.setPadding(0, 0, 0, 0)
                binding.ivFoto.setImageURI(uri)
            }
        }
    }

    private fun irARevision() {
        Toast.makeText(requireContext(), R.string.registro_enviado_revision, Toast.LENGTH_LONG).show()
        findNavController().navigate(R.id.action_completarPerfil_a_cuentaRevision)
    }

    private fun entrar(usuario: com.example.tutoriamovil2.red.dto.UsuarioDto) {
        Toast.makeText(requireContext(), getString(R.string.auth_cuenta_lista), Toast.LENGTH_SHORT).show()
        startActivity(Intent(requireContext(), usuario.actividadDeInicio()))
        requireActivity().finish()
    }

    private fun mostrarError(mensaje: String) {
        binding.tvError.text = mensaje
        binding.tvError.visibility = View.VISIBLE
    }

    private fun mostrarCargando(cargando: Boolean) {
        binding.progress.visibility = if (cargando) View.VISIBLE else View.GONE
        binding.btnCrearCuentaFinal.isEnabled = !cargando
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}

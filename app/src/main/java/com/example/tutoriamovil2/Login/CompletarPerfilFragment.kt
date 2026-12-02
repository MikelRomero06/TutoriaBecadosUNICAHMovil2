package com.example.tutoriamovil2.Login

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

        binding.btnBack3.setOnClickListener { findNavController().navigateUp() }
        binding.btnAgregarFoto.setOnClickListener { elegirFoto.launch("image/*") }
        binding.btnCrearCuentaFinal.setOnClickListener { enviar() }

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
                    mostrarError(estado.mensaje)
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
        Toast.makeText(requireContext(), "¡Tu cuenta quedó lista!", Toast.LENGTH_SHORT).show()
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

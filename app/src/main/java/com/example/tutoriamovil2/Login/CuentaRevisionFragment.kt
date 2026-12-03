package com.example.tutoriamovil2.Login

import com.example.tutoriamovil2.base.prepararCampos
import com.example.tutoriamovil2.base.mostrarErrorCampo
import androidx.core.widget.doAfterTextChanged
import com.example.tutoriamovil2.base.confirmarCerrarSesion
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.FotoElegida
import com.example.tutoriamovil2.databinding.FragmentCuentaRevisionBinding

/** Cuenta pendiente ("Su cuenta está en revisión") o rechazada (motivo + corregir y reenviar). */
class CuentaRevisionFragment : Fragment() {

    private var _binding: FragmentCuentaRevisionBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CuentaRevisionViewModel by viewModels()

    private var campusId: Long = 0L
    private var foto: FotoElegida? = null

    private val elegirFoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) cargarFoto(uri)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCuentaRevisionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Atrás no debe dejar entrar a la app: es lo mismo que cerrar sesión.
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = viewModel.cerrarSesion()
            },
        )

        binding.btnActualizar.setOnClickListener { viewModel.cargar() }
        binding.btnReintentar.setOnClickListener { viewModel.cargar() }
        binding.btnCerrarSesion.setOnClickListener { confirmarCerrarSesion(this) { viewModel.cerrarSesion() } }
        binding.btnCerrarSesionRechazada.setOnClickListener { confirmarCerrarSesion(this) { viewModel.cerrarSesion() } }
        binding.btnAgregarFoto.setOnClickListener { elegirFoto.launch("image/*") }
        prepararCampos(listOf(binding.etNumeroCuenta), binding.btnReenviar, binding.tvError)
        binding.spinnerCampus.doAfterTextChanged {
            binding.spinnerCampus.mostrarErrorCampo(null)
            binding.tvError.visibility = View.GONE
        }
        binding.btnReenviar.setOnClickListener {
            if (!binding.btnReenviar.isEnabled) return@setOnClickListener
            binding.tvError.visibility = View.GONE
            viewModel.reenviar(
                campusId = campusId,
                numeroCuenta = binding.etNumeroCuenta.text?.toString().orEmpty(),
                foto = foto,
            )
        }

        viewModel.estado.observe(viewLifecycleOwner) { mostrar(it) }
        viewModel.campus.observe(viewLifecycleOwner) { llenarCampus() }
        viewModel.usuario.observe(viewLifecycleOwner) { usuario ->
            campusId = usuario.campus?.id ?: 0L
            binding.etNumeroCuenta.setText(usuario.numeroCuenta.orEmpty())
            llenarCampus()
        }
        viewModel.erroresCampos.observe(viewLifecycleOwner) { errores ->
            binding.spinnerCampus.mostrarErrorCampo(errores["campus_id"]?.firstOrNull())
            binding.etNumeroCuenta.mostrarErrorCampo(errores["numero_cuenta"]?.firstOrNull())
        }
        viewModel.enviando.observe(viewLifecycleOwner) { enviando ->
            binding.progress.visibility = if (enviando) View.VISIBLE else View.GONE
            binding.btnReenviar.isEnabled = !enviando
        }
        viewModel.aviso.observe(viewLifecycleOwner) { mensaje ->
            if (mensaje != null) {
                binding.tvError.text = mensaje
                binding.tvError.visibility = View.VISIBLE
                viewModel.avisoMostrado()
            }
        }
        viewModel.sesionCerrada.observe(viewLifecycleOwner) { cerrada ->
            if (cerrada) findNavController().popBackStack(R.id.loginFragment, false)
        }

        viewModel.cargarCampus()
        if (savedInstanceState == null) viewModel.cargar()
    }

    private fun mostrar(estado: EstadoRevision) {
        val b = binding
        b.panelPendiente.visibility = if (estado is EstadoRevision.Pendiente) View.VISIBLE else View.GONE
        b.panelRechazada.visibility = if (estado is EstadoRevision.Rechazada) View.VISIBLE else View.GONE
        b.panelError.visibility = if (estado is EstadoRevision.Error) View.VISIBLE else View.GONE
        b.progressEstado.visibility = if (estado is EstadoRevision.Cargando) View.VISIBLE else View.GONE
        when (estado) {
            is EstadoRevision.Rechazada -> b.tvMotivo.text =
                listOf(
                    getString(com.example.tutoriamovil2.red.dto.categoriaRechazo(viewModel.usuario.value?.categoriaMotivo)),
                    estado.motivo?.takeIf { it.isNotBlank() } ?: getString(R.string.cuenta_motivo_no_indicado),
                ).joinToString("\n")
            is EstadoRevision.Error -> b.tvErrorEstado.text = estado.mensaje
            is EstadoRevision.Aprobada -> entrar(estado)
            else -> Unit
        }
    }

    private fun entrar(estado: EstadoRevision.Aprobada) {
        Toast.makeText(requireContext(), R.string.cuenta_aprobada, Toast.LENGTH_SHORT).show()
        com.example.tutoriamovil2.red.SesionStore.guardarDestino(estado.usuario.destinoSesion())
        startActivity(Intent(requireContext(), estado.usuario.actividadDeInicio()))
        requireActivity().finish()
    }

    private fun llenarCampus() {
        val lista = viewModel.campus.value.orEmpty()
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, lista.map { it.nombre })
        binding.spinnerCampus.setAdapter(adapter)
        viewModel.usuario.value?.campus?.let { binding.spinnerCampus.setText(it.nombre, false) }
        binding.spinnerCampus.setOnClickListener { binding.spinnerCampus.showDropDown() }
        binding.spinnerCampus.setOnItemClickListener { _, _, posicion, _ -> campusId = lista[posicion].id }
    }

    private fun cargarFoto(uri: Uri) {
        when (val lectura = LectorFoto.leer(requireContext(), uri)) {
            is LecturaFoto.Error -> {
                binding.tvError.text = lectura.mensaje
                binding.tvError.visibility = View.VISIBLE
            }
            is LecturaFoto.Ok -> {
                foto = lectura.foto
                binding.tvError.visibility = View.GONE
                binding.ivFoto.imageTintList = null
                binding.ivFoto.setPadding(0, 0, 0, 0)
                binding.ivFoto.setImageURI(uri)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

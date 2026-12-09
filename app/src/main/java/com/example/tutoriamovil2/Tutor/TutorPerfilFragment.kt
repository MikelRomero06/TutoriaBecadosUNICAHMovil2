package com.example.tutoriamovil2.Tutor

import com.example.tutoriamovil2.base.abrirAyuda
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.tutoriamovil2.Estudiante.EstadoPerfil
import com.example.tutoriamovil2.Login.Login
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.databinding.FragmentTutorPerfilBinding
import com.example.tutoriamovil2.red.CargadorFotos
import com.example.tutoriamovil2.perfil.EditarPerfilViewModel
import com.example.tutoriamovil2.perfil.EstadoFoto
import com.example.tutoriamovil2.perfil.abrirDialogoDatosPerfil
import com.example.tutoriamovil2.red.dto.TutorDto
import com.example.tutoriamovil2.red.dto.UsuarioDto
import java.util.Locale

/** Perfil del tutor: datos, foto, teléfono, materias, promedio y cierre de sesión. */
class TutorPerfilFragment : BaseFragment<FragmentTutorPerfilBinding>(FragmentTutorPerfilBinding::inflate) {

    private val viewModel: TutorPerfilViewModel by viewModels()
    private val edicion: EditarPerfilViewModel by viewModels()
    private var usuario: UsuarioDto? = null

    // Selector de fotos del sistema: no pide permisos de almacenamiento.
    private val elegirImagen = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) edicion.subirFoto(uri)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnCambiarPassword.setOnClickListener { androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(R.id.cambiarPassword) }
        binding.btnSolicitarEdicion.setOnClickListener { androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(R.id.solicitarEdicion) }
        binding.btnBuzon.setOnClickListener { androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(R.id.buzon) }
        binding.btnAyuda.setOnClickListener { abrirAyuda() }
        binding.btnMisMaterias.setOnClickListener { androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(R.id.misMaterias) }
        val sinDato = getString(R.string.perfil_tutor_sin_dato)
        binding.btnCambiarFoto.setOnClickListener { elegirFoto() }
        binding.ivFotoTutor.setOnClickListener { elegirFoto() }
        binding.btnEditarTelefono.setOnClickListener {
            usuario?.let {
                abrirDialogoDatosPerfil(edicion, it, conNombre = false) { nuevo ->
                    Toast.makeText(requireContext(), R.string.perfil_datos_guardados, Toast.LENGTH_SHORT).show()
                    usuario = nuevo
                    binding.tvTelefonoTutor.text = nuevo.telefono?.ifBlank { null } ?: sinDato
                }
            }
        }
        edicion.estadoFoto.observe(viewLifecycleOwner) { pintarEstadoFoto(it) }

        binding.btnCerrarSesionTutor.setOnClickListener {
            com.example.tutoriamovil2.base.confirmarCerrarSesion(this) {
                binding.btnCerrarSesionTutor.isEnabled = false
                viewModel.cerrarSesion()
            }
        }

        viewModel.sesionCerrada.observe(viewLifecycleOwner) { cerrada ->
            if (cerrada) volverAlLogin()
        }

        viewModel.estadoPerfil.observe(viewLifecycleOwner) { estado ->
            binding.progressTutor.isVisible = estado is EstadoPerfil.Cargando
            when (estado) {
                is EstadoPerfil.Exito -> {
                    val usuario = estado.usuario
                    this.usuario = usuario
                    binding.tvNombreTutor.text = usuario.name
                    binding.tvCorreoTutor.text = usuario.email
                    binding.tvCarreraTutor.text = usuario.carrera?.nombre?.ifBlank { null } ?: sinDato
                    binding.tvTelefonoTutor.text = usuario.telefono?.ifBlank { null } ?: sinDato
                    mostrarFoto(usuario.fotoUrl)
                }
                is EstadoPerfil.Error ->
                    Toast.makeText(requireContext(), estado.mensaje, Toast.LENGTH_SHORT).show()
                is EstadoPerfil.Cargando -> Unit
            }
        }

        viewModel.datosTutor.observe(viewLifecycleOwner) { tutor ->
            binding.tvMateriasTutor.text = tutor?.materias?.mapNotNull { it.nombre }?.joinToString()?.ifBlank { null } ?: sinDato
            binding.tvPromedioTutor.text = promedioTexto(tutor)
            binding.tvCumplidasTutor.text = (tutor?.totalCumplidas ?: 0).toString()
        }

        viewModel.cargarPerfil()
        edicion.cargarSolicitudFoto()
    }

    private fun mostrarFoto(url: String?) {
        if (url.isNullOrBlank()) return
        binding.ivFotoTutor.setPadding(0, 0, 0, 0)
        binding.ivFotoTutor.scaleType = ImageView.ScaleType.CENTER_CROP
        CargadorFotos.mostrar(viewLifecycleOwner.lifecycleScope, binding.ivFotoTutor, url)
    }

    private fun elegirFoto() {
        if (edicion.estadoFoto.value is EstadoFoto.Subiendo) return
        elegirImagen.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun pintarEstadoFoto(estado: EstadoFoto) {
        val subiendo = estado is EstadoFoto.Subiendo
        binding.btnCambiarFoto.isEnabled = !subiendo
        binding.btnCambiarFoto.setText(if (subiendo) R.string.perfil_foto_subiendo else R.string.perfil_cambiar_foto)
        binding.tvFotoEstadoTutor.isVisible = estado is EstadoFoto.Pendiente
        when (estado) {
            is EstadoFoto.Aplicada -> {
                Toast.makeText(requireContext(), R.string.perfil_foto_aplicada, Toast.LENGTH_SHORT).show()
                mostrarFoto(estado.url)
                edicion.fotoAvisada()
            }
            is EstadoFoto.Pendiente -> if (estado.recienEnviada) {
                Toast.makeText(requireContext(), R.string.perfil_foto_pendiente_toast, Toast.LENGTH_LONG).show()
                edicion.fotoAvisada()
            }
            is EstadoFoto.Error -> {
                Toast.makeText(requireContext(), estado.mensaje, Toast.LENGTH_LONG).show()
                edicion.fotoAvisada()
            }
            else -> Unit
        }
    }

    private fun promedioTexto(tutor: TutorDto?): String {
        val total = tutor?.totalCalificaciones ?: 0
        val promedio = tutor?.promedio
        if (promedio == null || total == 0) return getString(R.string.perfil_tutor_sin_calificaciones)
        return resources.getQuantityString(
            R.plurals.perfil_tutor_calificaciones, total, String.format(Locale.US, "%.1f", promedio), total,
        )
    }

    private fun volverAlLogin() {
        val intent = Intent(requireContext(), Login::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        requireActivity().finish()
    }
}

package com.example.tutoriamovil2.Login

import com.example.tutoriamovil2.base.prepararCampos
import com.example.tutoriamovil2.base.mostrarErrorCampo
import android.content.Intent
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.animation.ObjectAnimator
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.base.flotar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.FragmentLoginBinding
import com.example.tutoriamovil2.red.dto.UsuarioDto
import com.example.tutoriamovil2.red.dto.correoVencido
import com.example.tutoriamovil2.red.dto.cuentaEnRevision

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels()
    private var accionPendiente: (() -> Unit)? = null
    private var mascotaFlotando: ObjectAnimator? = null

    private val permisoRedLocal = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            accionPendiente?.invoke()
            accionPendiente = null
        } else {
            accionPendiente = null
            _binding?.let {
                it.tvError.setText(R.string.auth_red_local)
                it.tvError.visibility = View.VISIBLE
            }
        }
    }

    private fun conRedLocal(accion: () -> Unit) {
        // Android 17 exige este permiso para llegar al servidor local.
        if (Build.VERSION.SDK_INT >= 37 && ContextCompat.checkSelfPermission(
                requireContext(), "android.permission.ACCESS_LOCAL_NETWORK",
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            binding.tvError.visibility = View.GONE
            accionPendiente = accion
            permisoRedLocal.launch("android.permission.ACCESS_LOCAL_NETWORK")
        } else {
            accion()
        }
    }

    private fun enviarLogin() {
        val vista = _binding ?: return
        if (!vista.btnIniciarSesion.isEnabled) return
        vista.tvError.visibility = View.GONE
        vista.etCorreo.mostrarErrorCampo(null)
        vista.etPassword.mostrarErrorCampo(null)
        when {
            !android.util.Patterns.EMAIL_ADDRESS.matcher(vista.etCorreo.text.toString().trim()).matches() -> {
                vista.etCorreo.mostrarErrorCampo(getString(R.string.auth_correo_invalido)); return
            }
            vista.etPassword.text.isNullOrEmpty() -> {
                vista.etPassword.mostrarErrorCampo(getString(R.string.auth_password_requerida)); return
            }
        }
        viewModel.iniciarSesion(
            vista.etCorreo.text?.toString().orEmpty(),
            vista.etPassword.text?.toString().orEmpty(),
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        avisarVersionNueva()


        // El encabezado azul empieza bajo la barra de estado y el pie respeta la barra de navegación.
        val arribaBase = binding.bloqueMarca.paddingTop
        val abajoBase = binding.hoja.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.bloqueMarca.updatePadding(top = arribaBase + barras.top)
            binding.hoja.updatePadding(bottom = abajoBase + barras.bottom)
            insets
        }

        if (savedInstanceState == null) {
            binding.bloqueMarca.entrarDesdeAbajo(distanciaDp = 12f)
            binding.imgMascota.entrarDesdeAbajo(retraso = 120, distanciaDp = 40f, duracion = 560)
            binding.hoja.entrarDesdeAbajo(retraso = 60, distanciaDp = 48f, duracion = 480)
        }
        // Flota cuando termina de entrar; las dos animaciones mueven la misma propiedad.
        binding.imgMascota.postDelayed({
            _binding?.let { mascotaFlotando = it.imgMascota.flotar() }
        }, if (savedInstanceState == null) 700L else 0L)

        prepararCampos(listOf(binding.etCorreo, binding.etPassword), binding.btnIniciarSesion, binding.tvError)
        binding.etPassword.setOnEditorActionListener { _, accion, _ ->
            if (accion == EditorInfo.IME_ACTION_DONE) {
                binding.btnIniciarSesion.performClick()
                true
            } else false
        }

        binding.btnIniciarSesion.setOnClickListener {
            conRedLocal { enviarLogin() }
        }

        binding.btnOlvide.setOnClickListener { findNavController().navigate(R.id.recuperarCorreoFragment) }

        binding.btnRegistro.setOnClickListener {
            conRedLocal { findNavController().navigate(R.id.action_login_a_registroCorreo) }
        }

        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is EstadoLogin.Inicial -> Unit
                is EstadoLogin.Cargando -> mostrarCargando(true)
                is EstadoLogin.Error -> {
                    mostrarCargando(false)
                    val campos = mapOf("email" to binding.etCorreo, "correo" to binding.etCorreo, "password" to binding.etPassword)
                    estado.campos.forEach { (nombre, errores) -> campos[nombre]?.mostrarErrorCampo(errores.firstOrNull()) }
                    binding.tvError.text = estado.mensaje
                    binding.tvError.visibility = if (estado.campos.keys.any { it in campos }) View.GONE else View.VISIBLE
                }
                is EstadoLogin.Autenticado -> {
                    // Se consume aquí; si no, al volver al login se repetiría la navegación.
                    viewModel.estadoAtendido()
                    mostrarCargando(false)
                    entrar(estado.usuario)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mostrarMensajeSalida()
    }

    fun mostrarMensajeSalida() {
        val vista = _binding ?: return
        com.example.tutoriamovil2.red.EventosSesion.consumirMensaje()?.let {
            vista.tvError.text = it
            vista.tvError.visibility = View.VISIBLE
        }
    }

    /** Si el servidor tiene una versión más nueva, un aviso discreto con el enlace de descarga. */
    private fun avisarVersionNueva() {
        if (avisoVersionMostrado) return
        val contexto = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val res = com.example.tutoriamovil2.data.AuthRepositorio(com.example.tutoriamovil2.red.ApiCliente.auth(contexto)).versionApp()
            val datos = (res as? com.example.tutoriamovil2.red.Resultado.Exito)?.dato ?: return@launch
            val enlace = datos.url?.takeIf { it.isNotBlank() }
            if (!com.example.tutoriamovil2.red.Enlaces.hayVersionNueva(com.example.tutoriamovil2.BuildConfig.VERSION_NAME, datos.version) || enlace == null) return@launch
            val vista = _binding?.root ?: return@launch
            avisoVersionMostrado = true
            com.google.android.material.snackbar.Snackbar
                .make(vista, getString(R.string.version_nueva, datos.version), com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                .setAction(R.string.version_descargar) {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(enlace))) }
                }
                .show()
        }
    }

    private fun mostrarCargando(cargando: Boolean) {
        binding.progress.visibility = if (cargando) View.VISIBLE else View.GONE
        binding.btnIniciarSesion.isEnabled = !cargando
    }

    private fun entrar(usuario: UsuarioDto) {
        // Cuenta pendiente o rechazada: no puede usar la app, se la lleva a su estado.
        if (usuario.cuentaEnRevision) {
            findNavController().navigate(R.id.action_login_a_cuentaRevision)
            return
        }

        // Pasó el año desde la última confirmación del correo: primero se confirma.
        if (usuario.correoVencido) {
            findNavController().navigate(R.id.action_login_a_correoVencido)
            return
        }

        Toast.makeText(
            requireContext(),
            getString(R.string.auth_sesion_iniciada, usuario.name),
            Toast.LENGTH_SHORT,
        ).show()

        com.example.tutoriamovil2.red.SesionStore.guardarDestino(usuario.destinoSesion())
        startActivity(Intent(requireContext(), usuario.actividadDeInicio()))
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mascotaFlotando?.cancel()
        mascotaFlotando = null
        _binding = null
    }


    private companion object {
        /** Se avisa una sola vez por sesión de la aplicación. */
        var avisoVersionMostrado = false
    }
}

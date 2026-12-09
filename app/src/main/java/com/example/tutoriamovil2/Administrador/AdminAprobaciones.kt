package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.FragmentAdminAprobacionesBinding
import com.example.tutoriamovil2.red.CargadorFotos
import com.example.tutoriamovil2.base.BarraListado
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.base.entrarConRebote

/** Aprobaciones pendientes del administrador, con cuentas, cambios de foto y postulaciones a tutor. */
class AdminAprobaciones : Fragment() {

    private var _binding: FragmentAdminAprobacionesBinding? = null
    private val binding get() = _binding!!

    private val cuentas: CuentasViewModel by viewModels()
    private lateinit var cuentaAdapter: CuentaPendienteAdapter
    private val soloFotos get() = arguments?.getString("modo") == "fotos"
    private val soloCuentas get() = arguments?.getString("modo") == "cuentas"

    private val viewModel: AdminAprobacionesViewModel by viewModels()

    private lateinit var fotoAdapter: FotoAprobacionAdapter
    private lateinit var postulacionAdapter: PostulacionAprobacionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminAprobacionesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mostrarFoto: (android.widget.ImageView, String?) -> Unit = { imagen, url ->
            CargadorFotos.mostrar(viewLifecycleOwner.lifecycleScope, imagen, url)
        }
        fotoAdapter = FotoAprobacionAdapter(
            onAprobar = { viewModel.aprobarFoto(it.id) },
            onRechazar = { rechazarCuenta(it.id, esFoto = true) },
            mostrarFoto = mostrarFoto,
        )
        postulacionAdapter = PostulacionAprobacionAdapter(
            onAprobar = { viewModel.aprobarPostulacion(it.id) },
            onRechazar = { postulacion, motivo -> viewModel.rechazarPostulacion(postulacion.id, motivo) },
            mostrarFoto = mostrarFoto,
        )

        cuentaAdapter = CuentaPendienteAdapter({ cuentas.revisar(it.id) }, { rechazarCuenta(it.id) }, mostrarFoto)
        if (soloFotos) viewModel.elegirTab(TabAprobaciones.FOTOS)
        if (soloCuentas) viewModel.elegirTab(TabAprobaciones.CUENTAS)
        binding.tarjetaTabs.isVisible = !soloFotos && !soloCuentas
        configurarEncabezado(binding.encabezado, if (soloFotos) R.string.admin_tab_fotos else if (soloCuentas) R.string.gestion_cuentas else R.string.admin_aprobaciones_titulo,
            if (soloFotos) R.string.admin_fotos_subtitulo else if (soloCuentas) R.string.admin_cuentas_subtitulo else R.string.aprobaciones_subtitulo)
        BarraListado.insertarAntesDe(binding.tvResumen).alCambiar {
            cuentas.filtrar(it)
            viewModel.filtrar(it)
        }
        binding.grupoTab.check(when (viewModel.tab.value) {
            TabAprobaciones.FOTOS -> R.id.chipFotos
            TabAprobaciones.POSTULACIONES -> R.id.chipPostulaciones
            else -> R.id.chipCuentas
        })
        binding.grupoTab.setOnCheckedStateChangeListener { _, ids ->
            viewModel.elegirTab(when (ids.firstOrNull()) {
                R.id.chipFotos -> TabAprobaciones.FOTOS
                R.id.chipPostulaciones -> TabAprobaciones.POSTULACIONES
                else -> TabAprobaciones.CUENTAS
            })
        }
        binding.estadoVacio.btnReintentar.setOnClickListener {
            if (viewModel.tab.value == TabAprobaciones.CUENTAS) cuentas.cargar() else viewModel.recargarActual()
        }
        binding.btnMasCuentas.setOnClickListener {
            when (viewModel.tab.value) {
                TabAprobaciones.FOTOS -> viewModel.cargarFotos(mas = true)
                TabAprobaciones.POSTULACIONES -> viewModel.cargarPostulaciones(mas = true)
                else -> cuentas.cargar(false)
            }
        }
        binding.rvAprobaciones.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                cargarPostulacionesAlFinal(automatico = dy <= 0)
            }
        })
        viewModel.hayMasPostulaciones.observe(viewLifecycleOwner) { pintar() }
        viewModel.cargandoPostulaciones.observe(viewLifecycleOwner) {
            if (viewModel.tab.value == TabAprobaciones.POSTULACIONES) pintar()
        }
        viewModel.hayMasFotos.observe(viewLifecycleOwner) { pintar() }
        viewModel.cargandoFotos.observe(viewLifecycleOwner) { if (viewModel.tab.value == TabAprobaciones.FOTOS) binding.btnMasCuentas.isEnabled = !it }
        cuentas.estado.observe(viewLifecycleOwner) { if (viewModel.tab.value == TabAprobaciones.CUENTAS) pintar() }
        cuentas.hayMas.observe(viewLifecycleOwner) { pintar() }
        cuentas.cargando.observe(viewLifecycleOwner) { if (viewModel.tab.value == TabAprobaciones.CUENTAS) binding.btnMasCuentas.isEnabled = !it }
        cuentas.procesando.observe(viewLifecycleOwner) { cuentaAdapter.bloqueado = it }
        cuentas.mensaje.observe(viewLifecycleOwner) {
            if (it != null) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                cuentas.mensaje.value = null
            }
        }
        view.entrarDesdeAbajo()

        viewModel.tab.observe(viewLifecycleOwner) { pintar() }
        viewModel.fotos.observe(viewLifecycleOwner) { if (viewModel.tab.value == TabAprobaciones.FOTOS) pintar() }
        viewModel.postulaciones.observe(viewLifecycleOwner) {
            if (viewModel.tab.value == TabAprobaciones.POSTULACIONES) pintar()
        }
        viewModel.procesando.observe(viewLifecycleOwner) { enProceso ->
            fotoAdapter.bloqueado = enProceso
            postulacionAdapter.bloqueado = enProceso
        }
        viewModel.mensaje.observe(viewLifecycleOwner) { texto ->
            if (texto != null) {
                Toast.makeText(requireContext(), texto, Toast.LENGTH_SHORT).show()
                viewModel.consumirMensaje()
            }
        }
    }

    /** Al volver a la pestaña se refrescan ambas listas (p. ej. llegó una postulación nueva). */
    override fun onResume() {
        super.onResume()
        if (!soloFotos) cuentas.cargar()
        if (!soloCuentas) viewModel.cargarFotos()
        if (!soloFotos && !soloCuentas) viewModel.cargarPostulaciones()
    }

    private fun pintar() {
        binding.btnMasCuentas.isVisible = when (viewModel.tab.value) {
            TabAprobaciones.CUENTAS -> cuentas.hayMas.value == true && cuentas.estado.value is EstadoLista.Exito
            TabAprobaciones.FOTOS -> viewModel.hayMasFotos.value == true && viewModel.fotos.value is EstadoLista.Exito
            TabAprobaciones.POSTULACIONES -> viewModel.hayMasPostulaciones.value == true && viewModel.postulaciones.value is EstadoLista.Exito
            else -> false
        }
        binding.btnMasCuentas.isEnabled = when (viewModel.tab.value) {
            TabAprobaciones.FOTOS -> viewModel.cargandoFotos.value != true
            TabAprobaciones.POSTULACIONES -> viewModel.cargandoPostulaciones.value != true
            else -> cuentas.cargando.value != true
        }
        when (viewModel.tab.value ?: TabAprobaciones.CUENTAS) {
            TabAprobaciones.CUENTAS -> {
                usarAdapter(cuentaAdapter)
                aplicar(cuentas.estado.value, { cuentaAdapter.submitList(it) }, R.string.cuentas_vacio)
            }
            TabAprobaciones.FOTOS -> {
                usarAdapter(fotoAdapter)
                aplicar(viewModel.fotos.value, { fotoAdapter.submitList(it) }, R.string.admin_fotos_vacio)
            }
            TabAprobaciones.POSTULACIONES -> {
                usarAdapter(postulacionAdapter)
                aplicar(viewModel.postulaciones.value, {
                    postulacionAdapter.submitList(it) {
                        _binding?.rvAprobaciones?.post { cargarPostulacionesAlFinal() }
                    }
                }, R.string.admin_postulaciones_vacio)
            }
        }
    }

    private fun usarAdapter(adapter: RecyclerView.Adapter<*>) {
        if (binding.rvAprobaciones.adapter !== adapter) binding.rvAprobaciones.adapter = adapter
    }

    private fun cargarPostulacionesAlFinal(automatico: Boolean = true) {
        val lista = _binding?.rvAprobaciones ?: return
        if (viewModel.tab.value != TabAprobaciones.POSTULACIONES || !lista.isVisible || lista.height == 0) return
        if (automatico && viewModel.errorMasPostulaciones) return
        if (!lista.canScrollVertically(1)) viewModel.cargarPostulaciones(mas = true)
    }

    /** Estados de cada pestaña: cargando · lista · vacío · error con reintento. */
    private fun <T> aplicar(estado: EstadoLista<T>?, entregar: (List<T>) -> Unit, @StringRes vacio: Int) {
        if (estado == null) return
        binding.progress.isVisible = estado is EstadoLista.Cargando
        binding.rvAprobaciones.isVisible = estado is EstadoLista.Exito
        binding.tvResumen.isVisible = estado is EstadoLista.Exito
        binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error

        when (estado) {
            EstadoLista.Cargando -> Unit
            is EstadoLista.Exito -> {
                entregar(estado.items)
                binding.tvResumen.text =
                    resources.getQuantityString(R.plurals.admin_resumen_pendientes, estado.items.size, estado.items.size)
            }
            EstadoLista.Vacio -> {
                entregar(emptyList())
                binding.estadoVacio.tvMensaje.setText(vacio)
                binding.estadoVacio.btnReintentar.isVisible = false
            }
            is EstadoLista.Error -> {
                binding.estadoVacio.tvMensaje.text = estado.mensaje
                binding.estadoVacio.btnReintentar.isVisible = true
            }
        }
    }

    private fun rechazarCuenta(id: Long, esFoto: Boolean = false) {
        val contenido = layoutInflater.inflate(R.layout.dialogo_rechazar_cuenta, null)
        val categoria = contenido.findViewById<android.widget.Spinner>(R.id.categoria)
        val motivo = contenido.findViewById<android.widget.EditText>(R.id.motivo)
        val campoMotivo = contenido.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilMotivo)
        motivo.doAfterTextChanged { campoMotivo.error = null }
        categoria.isVisible = !esFoto
        val codigos = com.example.tutoriamovil2.red.dto.categoriasRechazo
        categoria.adapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item,
            codigos.map { getString(com.example.tutoriamovil2.red.dto.categoriaRechazo(it)) })
        val dialogo = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.gestion_rechazar).setView(contenido)
            .setNegativeButton(R.string.gestion_cancelar, null)
            .setPositiveButton(R.string.gestion_rechazar, null).create()
        dialogo.setOnShowListener {
            dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val texto = motivo.text.toString().trim()
                if (texto.length !in 10..500) campoMotivo.error = getString(R.string.rechazo_longitud)
                else {
                    if (esFoto) viewModel.rechazarFoto(id, texto)
                    else cuentas.revisar(id, codigos[categoria.selectedItemPosition], texto)
                    dialogo.dismiss()
                }
            }
        }
        motivo.setOnEditorActionListener { _, accion, _ ->
            if (accion == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.performClick()
                true
            } else false
        }
        dialogo.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

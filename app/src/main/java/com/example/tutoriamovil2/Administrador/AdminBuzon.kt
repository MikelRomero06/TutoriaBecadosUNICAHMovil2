package com.example.tutoriamovil2.Administrador

import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.BarraListado
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.entrarDesdeAbajo
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentAdminBuzonBinding
import com.example.tutoriamovil2.perfil.TIPO_QUEJA
import com.example.tutoriamovil2.perfil.TIPO_SUGERENCIA
import com.example.tutoriamovil2.perfil.fechaHoraSugerenciaTutoria
import com.example.tutoriamovil2.red.CargadorFotos
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.SugerenciaDto
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout

/** Bandeja de sugerencias y quejas, con pestañas de estado y filtro por tipo. */
class AdminBuzon : BaseFragment<FragmentAdminBuzonBinding>(FragmentAdminBuzonBinding::inflate) {

    private val modelo: AdminBuzonViewModel by viewModels()
    private lateinit var adapter: SugerenciaAdminAdapter

    private var dialogo: AlertDialog? = null
    private var campoRespuesta: TextInputLayout? = null
    private var avisoRespuesta: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.buzon_admin_titulo, R.string.buzon_admin_subtitulo, volver = true)
        BarraListado.insertarAntesDe(binding.progress).alCambiar { modelo.filtrar(it) }
        adapter = SugerenciaAdminAdapter(
            onTomar = { modelo.tomar(it.id) },
            onResponder = ::responder,
            onCitarAutor = { citar(it, it.autor?.id, it.autor?.name) },
            onCitarOtro = { envio -> envio.otraParte()?.let { citar(envio, it.id, it.name) } },
            mostrarFoto = { imagen, url -> CargadorFotos.mostrar(viewLifecycleOwner.lifecycleScope, imagen, url) },
        )
        binding.rvLista.adapter = adapter
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar(forzarCarga = true) }
        binding.btnMas.setOnClickListener { modelo.cargar(mas = true) }
        binding.rvLista.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = cargarAlFinal()
        })

        // Se marca antes de poner los escuchas para que no recarguen la lista.
        binding.chipAbiertas.isChecked = modelo.pestana.value == "ABIERTA"
        binding.chipRevision.isChecked = modelo.pestana.value == "EN_REVISION"
        binding.chipRespondidas.isChecked = modelo.pestana.value == "CERRADA"
        binding.chipTodos.isChecked = modelo.tipo.value == null
        binding.chipSugerencias.isChecked = modelo.tipo.value == TIPO_SUGERENCIA
        binding.chipQuejas.isChecked = modelo.tipo.value == TIPO_QUEJA
        binding.grupoPestanas.setOnCheckedStateChangeListener { _, ids ->
            modelo.elegirPestana(
                when (ids.firstOrNull()) {
                    R.id.chipRevision -> "EN_REVISION"
                    R.id.chipRespondidas -> "CERRADA"
                    else -> "ABIERTA"
                },
            )
        }
        binding.grupoTipos.setOnCheckedStateChangeListener { _, ids ->
            modelo.elegirTipo(
                when (ids.firstOrNull()) {
                    R.id.chipSugerencias -> TIPO_SUGERENCIA
                    R.id.chipQuejas -> TIPO_QUEJA
                    else -> null
                },
            )
        }

        modelo.estado.observe(viewLifecycleOwner) { pintar() }
        modelo.hayMas.observe(viewLifecycleOwner) { pintar() }
        modelo.cargando.observe(viewLifecycleOwner) { binding.btnMas.isEnabled = !it }
        modelo.procesando.observe(viewLifecycleOwner) {
            adapter.bloqueado = it
            dialogo?.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = !it
        }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                modelo.consumirMensaje()
            }
        }
        modelo.resultadoRespuesta.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultadoRespuesta.value = null
            resolverRespuesta(res)
        }
        view.entrarDesdeAbajo()
    }

    override fun onResume() {
        super.onResume()
        modelo.cargar()
    }

    override fun onDestroyView() {
        dialogo?.dismiss()
        dialogo = null
        super.onDestroyView()
    }

    private fun cargarAlFinal() {
        val lista = view?.findViewById<RecyclerView>(R.id.rvLista) ?: return
        if (modelo.errorMas || !lista.isVisible || lista.height == 0) return
        if (!lista.canScrollVertically(1)) modelo.cargar(mas = true)
    }

    /** Estados: cargando, lista, vacío y error con reintento. */
    private fun pintar() {
        val estado = modelo.estado.value ?: return
        binding.progress.isVisible = estado is EstadoLista.Cargando
        binding.rvLista.isVisible = estado is EstadoLista.Exito
        binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error
        binding.btnMas.isVisible = modelo.hayMas.value == true && estado is EstadoLista.Exito
        when (estado) {
            EstadoLista.Cargando -> Unit
            is EstadoLista.Exito -> adapter.submitList(estado.items) { view?.post { cargarAlFinal() } }
            EstadoLista.Vacio -> {
                adapter.submitList(emptyList())
                binding.estadoVacio.tvMensaje.setText(
                    when (modelo.pestana.value) {
                        "EN_REVISION" -> R.string.buzon_admin_vacio_revision
                        "CERRADA" -> R.string.buzon_admin_vacio_respondidas
                        else -> R.string.buzon_admin_vacio_abiertas
                    },
                )
                binding.estadoVacio.btnReintentar.isVisible = false
            }
            is EstadoLista.Error -> {
                binding.estadoVacio.tvMensaje.text = estado.mensaje
                binding.estadoVacio.btnReintentar.isVisible = true
            }
        }
    }

    /** Lleva a citar a una persona del envío, con la tutoría si la hay. */
    private fun citar(envio: SugerenciaDto, personaId: Long?, nombre: String?) {
        if (personaId == null) return
        val tutoria = envio.tutoria
        val contexto = if (tutoria != null) {
            listOfNotNull(tutoria.materia?.ifBlank { null }, fechaHoraSugerenciaTutoria(tutoria).ifBlank { null }).joinToString(" · ")
        } else {
            getString(R.string.buzon_admin_contexto_citar, envio.asunto.orEmpty())
        }
        findNavController().navigate(
            R.id.action_adminBuzon_to_adminCitar,
            bundleOf(
                AdminCitar.ARG_CITADO_ID to personaId,
                AdminCitar.ARG_CITADO_NOMBRE to nombre,
                AdminCitar.ARG_TUTORIA_ID to (tutoria?.id ?: 0L),
                AdminCitar.ARG_CONTEXTO to contexto,
            ),
        )
    }

    /** El diálogo se cierra solo cuando el servidor acepta la respuesta; si falla, conserva el texto. */
    private fun responder(envio: SugerenciaDto) {
        if (dialogo != null) return
        val contenido = layoutInflater.inflate(R.layout.dialogo_responder_sugerencia, null)
        val campo = contenido.findViewById<TextInputLayout>(R.id.tilRespuesta)
        val texto = contenido.findViewById<EditText>(R.id.etRespuesta)
        val aviso = contenido.findViewById<TextView>(R.id.tvErrorRespuesta)
        texto.doAfterTextChanged {
            campo.error = null
            aviso.isVisible = false
        }
        val nuevo = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.buzon_admin_responder_titulo)
            .setView(contenido)
            .setNegativeButton(R.string.gestion_cancelar, null)
            .setPositiveButton(R.string.buzon_admin_enviar_respuesta, null)
            .create()
        fun enviar() {
            val respuesta = texto.text?.toString().orEmpty().trim()
            if (respuesta.length !in 10..2000) campo.error = getString(R.string.buzon_admin_error_respuesta)
            else modelo.responder(envio.id, respuesta)
        }
        nuevo.setOnShowListener {
            nuevo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener { enviar() }
        }
        nuevo.setOnDismissListener {
            dialogo = null
            campoRespuesta = null
            avisoRespuesta = null
        }
        dialogo = nuevo
        campoRespuesta = campo
        avisoRespuesta = aviso
        nuevo.show()
    }

    private fun resolverRespuesta(res: Resultado<SugerenciaDto>) {
        when {
            res is Resultado.Exito -> dialogo?.dismiss()
            res is Resultado.ErrorApi && (res.esConflicto || res.esNoEncontrado) -> dialogo?.dismiss()
            res is Resultado.ErrorValidacion -> {
                val deCampo = res.errores["respuesta"]?.firstOrNull()
                if (deCampo != null) campoRespuesta?.error = deCampo else mostrarAviso(res.errores.values.firstOrNull()?.firstOrNull() ?: res.mensaje)
            }
            else -> mostrarAviso(res.mensajeError())
        }
    }

    private fun mostrarAviso(texto: String) {
        avisoRespuesta?.text = texto
        avisoRespuesta?.isVisible = true
    }
}

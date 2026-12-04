package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.databinding.FragmentAdminCatalogoBinding
import com.example.tutoriamovil2.red.dto.*
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AdminCatalogo : BaseFragment<FragmentAdminCatalogoBinding>(FragmentAdminCatalogoBinding::inflate) {
    private val modelo: AdminCatalogoViewModel by viewModels()
    private var abierta: View? = null
    private var camposActuales: Map<String, TextInputLayout> = emptyMap()
    private var busquedaJob: Job? = null
    private var tipoConsultaClases = true
    private var textoConsulta = ""
    private var paginaConsulta = 1
    private var resultadosConsulta: LinearLayout? = null
    private var textoPaginacion: TextView? = null
    private var botonAnterior: View? = null
    private var botonSiguiente: View? = null

    private data class Campo(val caja: TextInputLayout, val entrada: EditText)
    private enum class Accion { CREAR, EDITAR, ELIMINAR, CONSULTAR }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.admin_catalogo_titulo, R.string.admin_catalogo_subtitulo, volver = true)
        binding.contenidoCatalogo.isVisible = false
        binding.progressCatalogo.isVisible = true
        binding.contenidoCatalogo.addView(tituloSeccion(getString(R.string.catalogo_clases)))
        Accion.entries.forEach { binding.contenidoCatalogo.addView(tarjeta(true, it)) }
        binding.contenidoCatalogo.addView(tituloSeccion(getString(R.string.catalogo_facultades)))
        Accion.entries.forEach { binding.contenidoCatalogo.addView(tarjeta(false, it)) }

        modelo.autorizado.observe(viewLifecycleOwner) { autorizado ->
            binding.progressCatalogo.isVisible = false
            binding.contenidoCatalogo.isVisible = autorizado == true
            if (autorizado != true) {
                Toast.makeText(requireContext(), R.string.catalogo_solo_principal, Toast.LENGTH_LONG).show()
                binding.root.post { if (isAdded) findNavControllerSafeBack() }
            }
        }
        modelo.mensaje.observe(viewLifecycleOwner) { texto ->
            if (!texto.isNullOrBlank()) {
                Toast.makeText(requireContext(), texto, Toast.LENGTH_LONG).show()
                modelo.mensaje.value = null
            }
        }
        modelo.errores.observe(viewLifecycleOwner) { errores ->
            camposActuales.values.forEach { it.error = null }
            errores?.forEach { (campo, mensajes) -> camposActuales[campo]?.error = mensajes.joinToString("\n") }
        }
        modelo.trabajando.observe(viewLifecycleOwner) { binding.progressCatalogo.isVisible = it }
        modelo.clases.observe(viewLifecycleOwner) { if (tipoConsultaClases) resultadosConsulta?.let { destino -> renderClases(destino, it) } }
        modelo.facultades.observe(viewLifecycleOwner) { if (!tipoConsultaClases) resultadosConsulta?.let { destino -> renderFacultades(destino, it) } }
        modelo.meta.observe(viewLifecycleOwner) { meta ->
            val ultima = meta?.ultimaPagina ?: 1
            paginaConsulta = (meta?.paginaActual ?: 1).coerceIn(1, ultima)
            textoPaginacion?.text = getString(R.string.catalogo_pagina, paginaConsulta, ultima)
            botonAnterior?.isEnabled = paginaConsulta > 1
            botonSiguiente?.isEnabled = paginaConsulta < ultima
        }
        modelo.verificarAcceso()
    }

    private fun findNavControllerSafeBack() {
        runCatching { findNavController().popBackStack() }
    }

    private fun tituloSeccion(texto: String) = TextView(requireContext()).apply {
        text = texto
        textSize = 20f
        setTextColor(requireContext().getColor(R.color.ink))
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(8), dp(18), dp(8), dp(8))
    }

    private fun tarjeta(clases: Boolean, accion: Accion): View {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(18).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(requireContext().getColor(R.color.white))
            useCompatPadding = false
            layoutParams = ViewGroup.MarginLayoutParams(-1, -2).apply { setMargins(dp(4), dp(5), dp(4), dp(5)) }
        }
        val columna = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        val encabezado = TextView(requireContext()).apply {
            text = getString(when (accion) { Accion.CREAR -> R.string.catalogo_crear; Accion.EDITAR -> R.string.catalogo_editar; Accion.ELIMINAR -> R.string.catalogo_eliminar; Accion.CONSULTAR -> R.string.catalogo_consultar })
            textSize = 16f
            setTextColor(requireContext().getColor(R.color.ink))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        val panel = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(16))
            isVisible = false
        }
        columna.addView(encabezado)
        columna.addView(panel)
        card.addView(columna)
        encabezado.setOnClickListener {
            if (abierta !== panel) {
                abierta?.isVisible = false
                abierta = panel
                panel.removeAllViews()
                if (accion == Accion.CONSULTAR) panelConsulta(panel, clases) else panelAccion(panel, clases, accion)
            }
            panel.isVisible = !panel.isVisible
        }
        return card
    }

    private fun panelAccion(panel: LinearLayout, clases: Boolean, accion: Accion) {
        val campos = linkedMapOf<String, Campo>()
        fun campo(clave: String, pista: Int, numero: Boolean = false): EditText {
            val caja = TextInputLayout(requireContext()).apply {
                hint = getString(pista)
                boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
            }
            val edit = EditText(requireContext()).apply {
                inputType = if (numero) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
                setSingleLine(true)
            }
            caja.addView(edit)
            panel.addView(caja)
            campos[clave] = Campo(caja, edit)
            return edit
        }
        val id = if (accion != Accion.CREAR) campo("id", R.string.catalogo_id, true) else null
        if (accion == Accion.CREAR || accion == Accion.EDITAR) {
            val codigo = campo("codigo", R.string.catalogo_codigo)
            val nombre = campo("nombre", R.string.catalogo_nombre)
            var carrera: Spinner? = null
            var facultad: Spinner? = null
            if (clases) {
                carrera = spinner(panel, modelo.carreras.value.orEmpty().map { it.nombre }, R.string.catalogo_carrera)
                facultad = spinner(panel, modelo.opcionesFacultades.value.orEmpty().map { it.nombre }, R.string.catalogo_facultad)
            }
            camposActuales = campos.mapValues { it.value.caja }
            panel.addView(boton(R.string.catalogo_guardar) {
                campos.values.forEach { it.caja.error = null }
                val codigoTexto = codigo.text.toString().trim()
                val nombreTexto = nombre.text.toString().trim()
                if (codigoTexto.isBlank() || nombreTexto.isBlank()) {
                    campos[if (codigoTexto.isBlank()) "codigo" else "nombre"]?.caja?.error = getString(R.string.gestion_requerido)
                    return@boton
                }
                if (clases) {
                    val carreras = modelo.carreras.value.orEmpty()
                    val facultades = modelo.opcionesFacultades.value.orEmpty()
                    if (carreras.isEmpty() || facultades.isEmpty()) { Toast.makeText(requireContext(), R.string.catalogo_datos_faltantes, Toast.LENGTH_LONG).show(); return@boton }
                    val carreraId = carreras[carrera!!.selectedItemPosition].id
                    val facultadId = facultades[facultad!!.selectedItemPosition].id
                    if (accion == Accion.CREAR) modelo.crearClase(codigoTexto, nombreTexto, carreraId, facultadId)
                    else id?.text?.toString()?.toLongOrNull()?.let { modelo.editarClase(it, codigoTexto, nombreTexto, carreraId, facultadId) } ?: run { campos["id"]?.caja?.error = getString(R.string.catalogo_id_invalido) }
                } else {
                    if (accion == Accion.CREAR) modelo.crearFacultad(codigoTexto, nombreTexto)
                    else id?.text?.toString()?.toLongOrNull()?.let { modelo.editarFacultad(it, codigoTexto, nombreTexto) } ?: run { campos["id"]?.caja?.error = getString(R.string.catalogo_id_invalido) }
                }
            })
        } else if (accion == Accion.ELIMINAR) {
            camposActuales = campos.mapValues { it.value.caja }
            panel.addView(boton(R.string.catalogo_eliminar) {
                val valor = id?.text?.toString()?.toLongOrNull()
                if (valor == null) { campos["id"]?.caja?.error = getString(R.string.catalogo_id_invalido); return@boton }
                MaterialAlertDialogBuilder(requireContext()).setMessage(R.string.catalogo_confirmar_eliminar)
                    .setNegativeButton(R.string.gestion_cancelar, null)
                    .setPositiveButton(R.string.catalogo_eliminar) { _, _ -> if (clases) modelo.eliminarClase(valor) else modelo.eliminarFacultad(valor) }.show()
            })
        }
    }

    private fun panelConsulta(panel: LinearLayout, clases: Boolean) {
        tipoConsultaClases = clases
        paginaConsulta = 1
        val buscar = campoTexto(panel, R.string.catalogo_buscar)
        val resultados = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        resultadosConsulta = resultados
        val paginacion = TextView(requireContext()).apply { textSize = 13f; setTextColor(requireContext().getColor(R.color.grey)); setPadding(0, dp(8), 0, dp(8)) }
        textoPaginacion = paginacion
        val controles = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        val anterior = boton(R.string.catalogo_anterior) { if (paginaConsulta > 1) consultar(clases, buscar.text.toString(), paginaConsulta - 1) }
        botonAnterior = anterior
        controles.addView(anterior, LinearLayout.LayoutParams(0, -2, 1f))
        controles.addView(paginacion, LinearLayout.LayoutParams(0, -2, 2f))
        val siguiente = boton(R.string.catalogo_siguiente) { consultar(clases, buscar.text.toString(), paginaConsulta + 1) }
        botonSiguiente = siguiente
        controles.addView(siguiente, LinearLayout.LayoutParams(0, -2, 1f))
        panel.addView(resultados)
        panel.addView(controles)
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                busquedaJob?.cancel(); paginaConsulta = 1
                busquedaJob = viewLifecycleOwner.lifecycleScope.launch { delay(350); consultar(clases, s?.toString().orEmpty(), 1) }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        }
        buscar.addTextChangedListener(watcher)
        consultar(clases, "", 1)
    }

    private fun consultar(clases: Boolean, texto: String, pagina: Int) {
        textoConsulta = texto
        paginaConsulta = pagina.coerceAtLeast(1)
        if (clases) modelo.buscarClases(textoConsulta, paginaConsulta) else modelo.buscarFacultades(textoConsulta, paginaConsulta)
    }

    private fun renderClases(destino: LinearLayout, lista: List<ClaseCatalogoDto>) {
        destino.removeAllViews()
        if (lista.isEmpty()) destino.addView(texto(R.string.catalogo_sin_resultados))
        lista.forEach { clase ->
            val fila = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8)) }
            fila.addView(TextView(requireContext()).apply { text = clase.codigo ?: getString(R.string.admin_guion); textSize = 12f; setTextColor(requireContext().getColor(R.color.grey)) })
            fila.addView(TextView(requireContext()).apply { text = clase.nombre.uppercase(); textSize = 15f; setTypeface(typeface, android.graphics.Typeface.BOLD); setTextColor(requireContext().getColor(R.color.ink)) })
            fila.addView(TextView(requireContext()).apply { text = getString(R.string.catalogo_id_fila, clase.id); textSize = 11f; setTextColor(requireContext().getColor(R.color.grey)) })
            destino.addView(fila)
        }
    }

    private fun renderFacultades(destino: LinearLayout, lista: List<FacultadCatalogoDto>) {
        destino.removeAllViews()
        if (lista.isEmpty()) destino.addView(texto(R.string.catalogo_sin_resultados))
        lista.forEach { f ->
            destino.addView(TextView(requireContext()).apply { text = "${f.codigo} · ${f.nombre} · ID ${f.id}"; textSize = 15f; setTextColor(requireContext().getColor(R.color.ink)); setPadding(dp(8), dp(10), dp(8), dp(10)) })
        }
    }

    private fun spinner(parent: LinearLayout, items: List<String>, hint: Int): Spinner {
        parent.addView(TextView(requireContext()).apply { setText(hint); setTextColor(requireContext().getColor(R.color.grey)); textSize = 12f; setPadding(0, dp(6), 0, 0) })
        return Spinner(requireContext()).also { spinner ->
            spinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, items.ifEmpty { listOf(getString(R.string.catalogo_datos_faltantes)) })
            spinner.contentDescription = getString(hint)
            parent.addView(spinner, LinearLayout.LayoutParams(-1, dp(52)))
        }
    }

    private fun campoTexto(parent: LinearLayout, hint: Int): EditText {
        val caja = TextInputLayout(requireContext()).apply { this.hint = getString(hint); boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE }
        val entrada = EditText(requireContext()).apply { setSingleLine(true) }
        caja.addView(entrada); parent.addView(caja, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        return entrada
    }

    private fun texto(id: Int) = TextView(requireContext()).apply { setText(id); setTextColor(requireContext().getColor(R.color.grey)); setPadding(dp(8), dp(8), dp(8), dp(8)) }
    private fun boton(id: Int, click: () -> Unit) = com.google.android.material.button.MaterialButton(requireContext()).apply { setText(id); setOnClickListener { click() } }
    private fun dp(valor: Int) = (valor * resources.displayMetrics.density).toInt()
}

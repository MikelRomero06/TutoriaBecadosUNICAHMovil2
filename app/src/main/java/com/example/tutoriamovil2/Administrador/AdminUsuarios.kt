package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.vistaVacia
import com.example.tutoriamovil2.base.descargarReporte
import com.example.tutoriamovil2.graficas.GraficaBarrasView
import com.example.tutoriamovil2.graficas.GraficaDonaView
import com.example.tutoriamovil2.graficas.comoClases
import com.example.tutoriamovil2.graficas.comoResultados
import com.example.tutoriamovil2.graficas.comoMeses
import com.example.tutoriamovil2.red.Enlaces
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.databinding.FragmentAdminUsuariosBinding
import com.example.tutoriamovil2.red.dto.TutorCompletadasDto
import com.example.tutoriamovil2.red.dto.UsuarioAdminDto
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class AdminUsuarios : BaseFragment<FragmentAdminUsuariosBinding>(FragmentAdminUsuariosBinding::inflate) {
    private val modelo: AdminUsuariosViewModel by viewModels()
    private var tutorAbierto: Long? = null
    private var trabajoBusquedaTutores: Job? = null
    private var trabajoBusquedaEstudiantes: Job? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.usuarios_titulo, R.string.usuarios_subtitulo, volver = true)
        prepararBloque(binding.bloqueTutores, R.string.usuarios_tutores, AdminUsuariosViewModel.TUTORES)
        prepararBloque(binding.bloqueEstudiantes, R.string.usuarios_estudiantes, AdminUsuariosViewModel.ESTUDIANTES)
        modelo.tutores.observe(viewLifecycleOwner) { pintar(AdminUsuariosViewModel.TUTORES) }
        modelo.estudiantes.observe(viewLifecycleOwner) { pintar(AdminUsuariosViewModel.ESTUDIANTES) }
        modelo.detalle.observe(viewLifecycleOwner) { pintar(AdminUsuariosViewModel.TUTORES) }
        modelo.detallesCargando.observe(viewLifecycleOwner) { pintar(AdminUsuariosViewModel.TUTORES) }
        modelo.erroresDetalle.observe(viewLifecycleOwner) { pintar(AdminUsuariosViewModel.TUTORES) }
        modelo.cargandoTutores.observe(viewLifecycleOwner) { binding.progressUsuarios.isVisible = it || modelo.cargandoEstudiantes.value == true }
        modelo.cargandoEstudiantes.observe(viewLifecycleOwner) { binding.progressUsuarios.isVisible = it || modelo.cargandoTutores.value == true }
        modelo.cargarTodo()
    }

    private fun prepararBloque(contenedor: LinearLayout, titulo: Int, tipo: String) {
        contenedor.addView(TextView(requireContext()).apply { setText(titulo); textSize = 20f; setTextColor(requireContext().getColor(R.color.ink)); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(dp(8), dp(12), dp(8), dp(8)) })
        if (tipo == AdminUsuariosViewModel.TUTORES) contenedor.addView(TextView(requireContext()).apply { setText(R.string.usuarios_horas_ayuda); textSize = 13f; setTextColor(requireContext().getColor(R.color.grey)); setPadding(dp(8), 0, dp(8), dp(8)) })
        val busqueda = (layoutInflater.inflate(R.layout.campo_catalogo, null) as TextInputLayout).apply { hint = getString(R.string.usuarios_buscar); boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE; isHintEnabled = true }
        val entrada = com.google.android.material.textfield.TextInputEditText(busqueda.context).apply { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_FILTER; setSingleLine(true); filters = arrayOf(android.text.InputFilter.LengthFilter(120)) }
        busqueda.addView(entrada)
        contenedor.addView(busqueda, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(4), dp(4), dp(4), dp(8)) })
        entrada.doAfterTextChanged { editable ->
            val job = viewLifecycleOwner.lifecycleScope.launch {
                delay(350)
                modelo.buscar(tipo, editable?.toString().orEmpty())
            }
            if (tipo == AdminUsuariosViewModel.TUTORES) { trabajoBusquedaTutores?.cancel(); trabajoBusquedaTutores = job }
            else { trabajoBusquedaEstudiantes?.cancel(); trabajoBusquedaEstudiantes = job }
        }
        contenedor.tag = entrada
        contenedor.addView(LinearLayout(requireContext()).apply { tag = "lista"; orientation = LinearLayout.VERTICAL })
        val paginacion = LinearLayout(requireContext()).apply { tag = "paginacion"; orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(8)) }
        contenedor.addView(paginacion)
    }

    private fun pintar(tipo: String) {
        val contenedor = if (tipo == AdminUsuariosViewModel.TUTORES) binding.bloqueTutores else binding.bloqueEstudiantes
        val lista = contenedor.findViewWithTag<LinearLayout>("lista") ?: return
        val estado = if (tipo == AdminUsuariosViewModel.TUTORES) modelo.tutores.value else modelo.estudiantes.value
        lista.removeAllViews()
        when (estado) {
            EstadoLista.Cargando -> lista.addView(texto(R.string.usuarios_cargando))
            EstadoLista.Vacio -> lista.addView(vistaVacia(if (tipo == AdminUsuariosViewModel.TUTORES) R.string.usuarios_sin_tutores else R.string.usuarios_sin_estudiantes))
            is EstadoLista.Error -> lista.addView(textoDinamico(estado.mensaje))
            is EstadoLista.Exito -> estado.items.forEach { usuario -> lista.addView(tarjeta(usuario, tipo == AdminUsuariosViewModel.TUTORES)) }
            null -> Unit
        }
        pintarPaginacion(contenedor, tipo)
    }

    private fun tarjeta(usuario: UsuarioAdminDto, esTutor: Boolean): View {
        val card = MaterialCardView(requireContext()).apply { radius = dp(20).toFloat(); strokeWidth = dp(1); setStrokeColor(requireContext().getColor(R.color.line)); cardElevation = 0f; setCardBackgroundColor(requireContext().getColor(R.color.white)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(4), dp(4), dp(4), dp(6)) } }
        val columna = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
        val encabezado = TextView(requireContext()).apply {
            text = buildString {
                append(usuario.name); append("\n"); append(usuario.email); append("\n")
                append(usuario.carrera?.nombre ?: getString(R.string.usuarios_sin_carrera))
                if (esTutor) append("\n${usuario.tutoriasCompletadas ?: 0} ${getString(R.string.usuarios_completadas)}")
                if (esTutor && usuario.materias.isNotEmpty()) append("\n${usuario.materias.joinToString(" · ") { materia -> listOfNotNull(materia.codigo, materia.nombre).joinToString(" ") }}")
            }
            textSize = 14f; setTextColor(requireContext().getColor(R.color.ink)); setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        columna.addView(encabezado)
        if (esTutor) {
            encabezado.isClickable = true; encabezado.isFocusable = true
            encabezado.setOnClickListener { tutorAbierto = if (tutorAbierto == usuario.id) null else usuario.id; if (tutorAbierto == usuario.id) modelo.cargarDetalle(usuario.id); pintar(AdminUsuariosViewModel.TUTORES) }
            if (tutorAbierto == usuario.id) columna.addView(detalle(usuario.id))
        }
        card.addView(columna)
        return card
    }

    private fun detalle(id: Long): View {
        val panel = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(4)) }
        if (id in modelo.detallesCargando.value.orEmpty()) panel.addView(texto(R.string.usuarios_cargando_detalle))
        else {
            val error = modelo.erroresDetalle.value?.get(id)
            if (error != null) {
                panel.addView(textoDinamico(error))
                panel.addView(boton(R.string.usuarios_reintentar) { modelo.cargarDetalle(id, reintentar = true) })
            } else modelo.detalle.value?.get(id)?.let { datos -> pintarDetalle(panel, id, datos) } ?: panel.addView(texto(R.string.usuarios_cargando_detalle))
        }
        return panel
    }

    private fun pintarDetalle(panel: LinearLayout, id: Long, datos: TutorCompletadasDto) {
        panel.addView(textoDinamico(getString(R.string.usuarios_total_completadas, datos.completadas)))
        panel.addView(textoDinamico(getString(R.string.usuarios_total_horas, datos.horas)))
        panel.addView(textoDinamico(getString(R.string.usuarios_ultima, datos.ultimaCompletada?.let(::fecha) ?: getString(R.string.usuarios_sin_completadas))))
        val separacion = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) }
        panel.addView(GraficaBarrasView(requireContext()).apply {
            horizontal = true
            mostrar(getString(R.string.usuarios_grafica_clases), datos.porClase.comoClases(), getString(R.string.usuarios_grafica_sin_clases))
        }, separacion)
        panel.addView(GraficaBarrasView(requireContext()).apply {
            mostrar(getString(R.string.usuarios_grafica_meses), datos.porMes.comoMeses(), getString(R.string.usuarios_grafica_sin_meses))
        }, separacion)
        val resultados = datos.porResultado.comoResultados()
        panel.addView(GraficaDonaView(requireContext()).apply {
            mostrar(getString(R.string.usuarios_grafica_resultados), resultados, getString(R.string.usuarios_grafica_sin_estados), getString(R.string.graficas_total))
        }, separacion)
        panel.addView(textoDinamico(resultados.joinToString(" · ") { "${it.nombre}: ${it.valor.toInt()}" }))
        val exportar = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(12), 0, 0) }
        listOf("csv" to R.string.reporte_csv, "pdf" to R.string.reporte_pdf).forEach { (formato, texto) ->
            exportar.addView(boton(texto, { descargarReporte(Enlaces.Reporte.TUTOR, formato, mapOf("usuario_id" to id.toString())) }), LinearLayout.LayoutParams(-2, dp(48)).apply { marginEnd = dp(8) })
        }
        panel.addView(exportar)
    }
    private fun pintarPaginacion(contenedor: LinearLayout, tipo: String) {
        val fila = contenedor.findViewWithTag<LinearLayout>("paginacion") ?: return
        fila.removeAllViews()
        val esTutor = tipo == AdminUsuariosViewModel.TUTORES
        val pagina = if (esTutor) modelo.paginaTutores.value ?: 1 else modelo.paginaEstudiantes.value ?: 1
        val ultima = if (esTutor) modelo.totalPaginasTutores.value ?: 1 else modelo.totalPaginasEstudiantes.value ?: 1
        fila.addView(boton(R.string.usuarios_anterior) { if (pagina > 1) modelo.cambiarPagina(tipo, pagina - 1) }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) })
        fila.addView(TextView(requireContext()).apply { text = getString(R.string.usuarios_pagina, pagina, ultima); textSize = 13f; setTextColor(requireContext().getColor(R.color.grey)); gravity = android.view.Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
        fila.addView(boton(R.string.usuarios_siguiente) { if (pagina < ultima) modelo.cambiarPagina(tipo, pagina + 1) }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) })
    }

    private fun fecha(valor: String): String = runCatching { SimpleDateFormat("dd/MM/yyyy", Locale("es", "HN")).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(valor)!!) }.getOrDefault(valor)
    private fun texto(id: Int) = TextView(requireContext()).apply { setText(id); textSize = 14f; setTextColor(requireContext().getColor(R.color.grey)); setPadding(dp(8), dp(10), dp(8), dp(10)) }
    private fun textoDinamico(valor: String) = TextView(requireContext()).apply { text = valor; textSize = 14f; setTextColor(requireContext().getColor(R.color.ink)); setPadding(dp(8), dp(5), dp(8), dp(5)) }
    private fun boton(id: Int, click: () -> Unit) = MaterialButton(requireContext()).apply { setText(id); setOnClickListener { click() } }
    private fun boton(id: Int, click: () -> Unit, params: LinearLayout.LayoutParams) = boton(id, click).also { it.layoutParams = params }
    private fun dp(valor: Int) = (valor * resources.displayMetrics.density).toInt()
}

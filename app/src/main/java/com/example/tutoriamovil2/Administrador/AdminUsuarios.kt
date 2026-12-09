package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.content.Context
import android.view.Gravity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.tutoriamovil2.R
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
        busqueda.endIconMode = TextInputLayout.END_ICON_CLEAR_TEXT
        busqueda.setEndIconContentDescription("Limpiar búsqueda")
        entrada.setText(modelo.filtroActual(tipo))
        contenedor.addView(busqueda, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(4), dp(4), dp(4), dp(8)) })
        entrada.doAfterTextChanged { editable ->
            val consulta = editable?.toString().orEmpty()
            val job = viewLifecycleOwner.lifecycleScope.launch {
                if (consulta.isNotBlank()) delay(350)
                modelo.buscar(tipo, consulta)
            }
            if (tipo == AdminUsuariosViewModel.TUTORES) { trabajoBusquedaTutores?.cancel(); trabajoBusquedaTutores = job }
            else { trabajoBusquedaEstudiantes?.cancel(); trabajoBusquedaEstudiantes = job }
        }
        contenedor.tag = entrada
        contenedor.addView(TextView(requireContext()).apply {
            tag = "contador"
            textSize = 13f
            setTextColor(Color.parseColor("#1240B5"))
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(8), dp(4), dp(8), dp(8))
            isVisible = false
        })
        contenedor.addView(LinearLayout(requireContext()).apply { tag = "lista"; orientation = LinearLayout.VERTICAL })
        val paginacion = LinearLayout(requireContext()).apply { tag = "paginacion"; orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(8)) }
        contenedor.addView(paginacion)
    }

    private fun pintar(tipo: String) {
        val contenedor = if (tipo == AdminUsuariosViewModel.TUTORES) binding.bloqueTutores else binding.bloqueEstudiantes
        val lista = contenedor.findViewWithTag<LinearLayout>("lista") ?: return
        val estado = if (tipo == AdminUsuariosViewModel.TUTORES) modelo.tutores.value else modelo.estudiantes.value
        val esTutor = tipo == AdminUsuariosViewModel.TUTORES
        val total = if (esTutor) modelo.totalTutores.value else modelo.totalEstudiantes.value
        val buscando = modelo.filtroActual(tipo).isNotBlank()
        contenedor.findViewWithTag<TextView>("contador")?.apply {
            isVisible = total != null && (estado is EstadoLista.Exito || estado == EstadoLista.Vacio)
            val cantidad = total ?: 0
            val nombre = if (esTutor) {
                if (cantidad == 1) "tutor" else "tutores"
            } else {
                if (cantidad == 1) "estudiante" else "estudiantes"
            }
            text = if (buscando) "$cantidad $nombre ${if (cantidad == 1) "encontrado" else "encontrados"}"
            else "$cantidad $nombre ${if (cantidad == 1) "registrado" else "registrados"}"
        }
        lista.removeAllViews()
        when (estado) {
            EstadoLista.Cargando -> lista.addView(texto(R.string.usuarios_cargando))
            EstadoLista.Vacio -> lista.addView(if (buscando) textoDinamico("No se encontraron coincidencias. Probá con otro nombre o correo.") else texto(if (esTutor) R.string.usuarios_sin_tutores else R.string.usuarios_sin_estudiantes))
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
            } else modelo.detalle.value?.get(id)?.let { datos -> pintarDetalle(panel, datos) } ?: panel.addView(texto(R.string.usuarios_cargando_detalle))
        }
        return panel
    }

    private fun pintarDetalle(panel: LinearLayout, datos: TutorCompletadasDto) {
        val resumen = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setBaselineAligned(false)
        }
        resumen.addView(indicador("Tutorías completadas", datos.completadas.toString(), "#EEF3FF", "#1240B5"),
            LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(4) })
        resumen.addView(indicador("Horas acumuladas", "${datos.horas} h", "#FFF7DF", "#946400"),
            LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(4) })
        panel.addView(resumen, LinearLayout.LayoutParams(-1, -2))
        panel.addView(textoDinamico("Distribución de tutorías por materia").apply {
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(16), 0, dp(8))
        })
        val materias = datos.porClase.filter { it.completadas > 0 }.sortedByDescending { it.completadas }
        val colores = listOf("#1240B5", "#FFC21F", "#159D89", "#8965CB", "#D66B42", "#287C9E")
        if (datos.completadas <= 0 || materias.isEmpty()) {
            panel.addView(textoDinamico(if (datos.completadas <= 0) "Este tutor aún no tiene tutorías completadas." else "No hay información disponible por materia."))
        } else {
            val segmentos = materias.mapIndexed { indice, fila ->
                SegmentoDona(fila.materia.nombre, fila.completadas, Color.parseColor(colores[indice % colores.size]))
            }.toMutableList()
            val suma = segmentos.sumOf { it.cantidad.toLong() }
            if (suma < datos.completadas.toLong()) {
                segmentos.add(SegmentoDona("Sin desglose por materia", (datos.completadas.toLong() - suma).toInt(), Color.parseColor("#737887")))
            }
            val totalGrafica = segmentos.sumOf { it.cantidad.toLong() }
            val dona = GraficaDona(requireContext(), segmentos, datos.completadas)
            panel.addView(dona, LinearLayout.LayoutParams(-1, dp(210)).apply {
                topMargin = dp(4); bottomMargin = dp(12)
            })
            if (suma > datos.completadas.toLong()) {
                panel.addView(textoDinamico("Los porcentajes se calculan sobre el desglose disponible."))
            }
            segmentos.forEach { segmento ->
                val porcentaje = segmento.cantidad.toDouble() / totalGrafica * 100.0
                val fila = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(9), 0, dp(9))
                }
                fila.addView(View(requireContext()).apply {
                    background = GradientDrawable().apply {
                        setColor(segmento.color)
                        cornerRadius = dp(4).toFloat()
                    }
                }, LinearLayout.LayoutParams(dp(12), dp(12)).apply { marginEnd = dp(10) })
                val etiquetas = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(context).apply {
                        text = segmento.nombre
                        textSize = 14f
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(context.getColor(R.color.ink))
                    })
                    addView(TextView(context).apply {
                        text = if (segmento.cantidad == 1) "1 tutoría completada" else "${segmento.cantidad} tutorías completadas"
                        textSize = 12f
                        setTextColor(context.getColor(R.color.grey))
                    })
                }
                fila.addView(etiquetas, LinearLayout.LayoutParams(0, -2, 1f))
                fila.addView(TextView(requireContext()).apply {
                    text = String.format(Locale("es", "HN"), "%.1f%%", porcentaje).replace(".0%", "%").replace(",0%", "%")
                    textSize = 16f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(requireContext().getColor(R.color.ink))
                    setPadding(dp(8), 0, 0, 0)
                })
                panel.addView(fila, LinearLayout.LayoutParams(-1, -2))
            }
        }
        panel.addView(textoDinamico(getString(R.string.usuarios_ultima, datos.ultimaCompletada?.let(::fecha) ?: getString(R.string.usuarios_sin_completadas))))
    }

    private data class SegmentoDona(val nombre: String, val cantidad: Int, val color: Int)

    private class GraficaDona(
        context: Context,
        private val segmentos: List<SegmentoDona>,
        private val total: Int
    ) : View(context) {
        private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        private val densidad = resources.displayMetrics.density
        private val escalaTexto = resources.displayMetrics.scaledDensity

        init {
            contentDescription = "Gráfica de tutorías por materia. Total: $total. " +
                    segmentos.joinToString(". ") { "${it.nombre}: ${it.cantidad} tutorías" }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val lado = minOf(width, height).toFloat()
            if (lado <= 0f) return
            val cx = width / 2f
            val cy = height / 2f
            val grosor = minOf(28f * densidad, lado * 0.16f)
            val radio = (lado - grosor) / 2f - 8f * densidad
            if (radio <= 0f) return
            val rect = RectF(cx - radio, cy - radio, cx + radio, cy + radio)
            pincel.style = Paint.Style.STROKE
            pincel.strokeWidth = grosor
            pincel.strokeCap = Paint.Cap.BUTT
            pincel.color = Color.parseColor("#EDF0F5")
            canvas.drawCircle(cx, cy, radio, pincel)
            val suma = segmentos.sumOf { it.cantidad.toLong() }
            var inicio = -90f
            if (suma > 0) {
                segmentos.forEachIndexed { indice, segmento ->
                    val angulo = if (indice == segmentos.lastIndex) 270f - inicio
                    else (segmento.cantidad.toDouble() / suma * 360.0).toFloat()
                    pincel.color = segmento.color
                    canvas.drawArc(rect, inicio, angulo, false, pincel)
                    inicio += angulo
                }
            }
            pincel.style = Paint.Style.FILL
            pincel.textAlign = Paint.Align.CENTER
            pincel.typeface = Typeface.DEFAULT_BOLD
            pincel.textSize = minOf(34f * escalaTexto, radio * 0.55f)
            pincel.color = Color.parseColor("#1240B5")
            val valor = total.toString()
            val anchoMaximo = (radio - grosor / 2f) * 1.7f
            if (pincel.measureText(valor) > anchoMaximo && anchoMaximo > 0f) {
                pincel.textSize *= anchoMaximo / pincel.measureText(valor)
            }
            canvas.drawText(valor, cx, cy - (pincel.ascent() + pincel.descent()) / 2f - 8f * densidad, pincel)
            pincel.typeface = Typeface.DEFAULT
            pincel.textSize = minOf(12f * escalaTexto, radio * 0.22f)
            pincel.color = context.getColor(R.color.grey)
            canvas.drawText("Tutorías", cx, cy + 20f * densidad, pincel)
        }
    }

    private fun indicador(etiqueta: String, valor: String, fondo: String, color: String): LinearLayout =
        LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor(fondo))
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(10), dp(12), dp(10), dp(12))
            addView(TextView(context).apply {
                text = etiqueta
                textSize = 12f
                setTextColor(context.getColor(R.color.ink))
            })
            addView(TextView(context).apply {
                text = valor
                textSize = 24f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor(color))
            })
        }

    private fun pintarPaginacion(contenedor: LinearLayout, tipo: String) {
        val fila = contenedor.findViewWithTag<LinearLayout>("paginacion") ?: return
        fila.removeAllViews()
        val esTutor = tipo == AdminUsuariosViewModel.TUTORES
        val pagina = if (esTutor) modelo.paginaTutores.value ?: 1 else modelo.paginaEstudiantes.value ?: 1
        val ultima = if (esTutor) modelo.totalPaginasTutores.value ?: 1 else modelo.totalPaginasEstudiantes.value ?: 1
        val estado = if (esTutor) modelo.tutores.value else modelo.estudiantes.value
        fila.isVisible = estado is EstadoLista.Exito && ultima > 1
        if (!fila.isVisible) return
        fila.addView(boton(R.string.usuarios_anterior) { if (pagina > 1) modelo.cambiarPagina(tipo, pagina - 1) }.apply { isEnabled = pagina > 1 }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) })
        fila.addView(TextView(requireContext()).apply { text = getString(R.string.usuarios_pagina, pagina, ultima); textSize = 13f; setTextColor(requireContext().getColor(R.color.grey)); gravity = android.view.Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
        fila.addView(boton(R.string.usuarios_siguiente) { if (pagina < ultima) modelo.cambiarPagina(tipo, pagina + 1) }.apply { isEnabled = pagina < ultima }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) })
    }

    private fun fecha(valor: String): String = runCatching { SimpleDateFormat("dd/MM/yyyy", Locale("es", "HN")).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(valor)!!) }.getOrDefault(valor)
    private fun texto(id: Int) = TextView(requireContext()).apply { setText(id); textSize = 14f; setTextColor(requireContext().getColor(R.color.grey)); setPadding(dp(8), dp(10), dp(8), dp(10)) }
    private fun textoDinamico(valor: String) = TextView(requireContext()).apply { text = valor; textSize = 14f; setTextColor(requireContext().getColor(R.color.ink)); setPadding(dp(8), dp(5), dp(8), dp(5)) }
    private fun boton(id: Int, click: () -> Unit) = MaterialButton(requireContext()).apply { setText(id); setOnClickListener { click() } }
    private fun boton(id: Int, click: () -> Unit, params: LinearLayout.LayoutParams) = boton(id, click).also { it.layoutParams = params }
    private fun dp(valor: Int) = (valor * resources.displayMetrics.density).toInt()
}





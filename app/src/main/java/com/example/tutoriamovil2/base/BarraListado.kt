package com.example.tutoriamovil2.base

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.BarraListadoBinding

/**
 * Barra común de los listados: búsqueda, orden "Más recientes / Más antiguos" y,
 * si la pantalla lo pide, los botones CSV y PDF.
 */
class BarraListado @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    private val binding = BarraListadoBinding.inflate(LayoutInflater.from(context), this)
    private var filtro = FiltroListado()
    private var pendiente: Runnable? = null
    private val filaFechas = LinearLayout(context).apply { orientation = HORIZONTAL }
    private val botonDesde = com.google.android.material.button.MaterialButton(context)
    private val botonHasta = com.google.android.material.button.MaterialButton(context)
    private var alCambiar: ((FiltroListado) -> Unit)? = null

    init {
        orientation = VERTICAL
        val lado = (20 * resources.displayMetrics.density).toInt()
        setPadding(lado, (8 * resources.displayMetrics.density).toInt(), lado, 0)
        val filaAtajos = LinearLayout(context).apply { orientation = HORIZONTAL }
        botonDesde.setText(R.string.filtro_desde)
        botonHasta.setText(R.string.filtro_hasta)
        filaFechas.addView(botonDesde, LayoutParams(0, -2, 1f))
        filaFechas.addView(botonHasta, LayoutParams(0, -2, 1f))
        addView(filaFechas)
        addView(filaAtajos)
        botonDesde.setOnClickListener { elegirFecha(true) }
        botonHasta.setOnClickListener { elegirFecha(false) }
        filaAtajos.addView(com.google.android.material.button.MaterialButton(context).apply {
            setText(R.string.filtro_hoy)
            setOnClickListener {
                val hoy = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                aplicar(filtro.copy(desde = hoy, hasta = hoy))
            }
        })
        filaAtajos.addView(com.google.android.material.button.MaterialButton(context).apply {
            setText(R.string.filtro_limpiar)
            setOnClickListener { aplicar(filtro.copy(desde = null, hasta = null)) }
        })
        filaAtajos.tag = "atajosFecha"
        binding.etBuscar.doAfterTextChanged { texto ->
            val nuevo = texto?.toString().orEmpty()
            if (nuevo == filtro.buscar) return@doAfterTextChanged
            // Se espera un momento para no pedir al servidor por cada letra.
            pendiente?.let(::removeCallbacks)
            pendiente = Runnable { aplicar(filtro.copy(buscar = nuevo)) }.also { postDelayed(it, 400) }
        }
        binding.etBuscar.setOnEditorActionListener { _, accion, _ ->
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                pendiente?.let(::removeCallbacks)
                aplicar(filtro.copy(buscar = binding.etBuscar.text?.toString().orEmpty()))
                true
            } else false
        }
        binding.grupoOrden.setOnCheckedStateChangeListener { _, ids ->
            val orden = if (ids.firstOrNull() == R.id.chipAntiguos) Orden.ANTIGUOS else Orden.RECIENTES
            aplicar(filtro.copy(orden = orden))
        }
    }

    private fun aplicar(nuevo: FiltroListado) {
        if (nuevo == filtro) return
        filtro = nuevo
        if (nuevo.desde != null) botonDesde.text = nuevo.desde else botonDesde.setText(R.string.filtro_desde)
        if (nuevo.hasta != null) botonHasta.text = nuevo.hasta else botonHasta.setText(R.string.filtro_hasta)
        alCambiar?.invoke(nuevo)
    }

    /** Muestra u oculta la búsqueda (algunos listados solo necesitan el orden). */
    fun conBusqueda(visible: Boolean): BarraListado = apply { binding.campoBuscar.isVisible = visible }

    /** Muestra u oculta el orden. */
    fun conOrden(visible: Boolean): BarraListado = apply {
        binding.grupoOrden.isVisible = visible
    }

    /** Muestra u oculta el filtro por fechas (desde, hasta, Hoy y Limpiar). */
    fun conFechas(visible: Boolean): BarraListado = apply {
        filaFechas.isVisible = visible
        findViewWithTag<View>("atajosFecha")?.isVisible = visible
    }

    private fun elegirFecha(esDesde: Boolean) {
        val calendario = java.util.Calendar.getInstance()
        val actual = if (esDesde) filtro.desde else filtro.hasta
        actual?.let { runCatching {
            calendario.time = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(it)!!
        } }
        android.app.DatePickerDialog(context, { _, anio, mes, dia ->
            val fecha = String.format(java.util.Locale.US, "%04d-%02d-%02d", anio, mes + 1, dia)
            aplicar(if (esDesde) filtro.copy(desde = fecha) else filtro.copy(hasta = fecha))
        }, calendario.get(java.util.Calendar.YEAR), calendario.get(java.util.Calendar.MONTH), calendario.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }

    /** Activa los botones CSV y PDF; [alExportar] recibe `csv` o `pdf`. */
    fun conExportar(alExportar: (String) -> Unit): BarraListado = apply {
        binding.btnCsv.isVisible = true
        binding.btnPdf.isVisible = true
        binding.btnCsv.setOnClickListener { alExportar("csv") }
        binding.btnPdf.setOnClickListener { alExportar("pdf") }
    }

    /** Deshabilita CSV y PDF mientras se descarga un archivo. */
    fun exportando(activo: Boolean) {
        binding.btnCsv.isEnabled = !activo
        binding.btnPdf.isEnabled = !activo
    }

    fun filtroActual(): FiltroListado = filtro

    /** Se llama cada vez que cambia la búsqueda o el orden. */
    fun alCambiar(accion: (FiltroListado) -> Unit): BarraListado = apply { alCambiar = accion }

    override fun onDetachedFromWindow() {
        pendiente?.let(::removeCallbacks)
        super.onDetachedFromWindow()
    }

    companion object {
        /** Inserta una barra justo antes de [referencia] (normalmente el indicador de carga). */
        fun insertarAntesDe(referencia: View): BarraListado {
            val padre = referencia.parent as ViewGroup
            val barra = BarraListado(referencia.context)
            barra.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            padre.addView(barra, padre.indexOfChild(referencia))
            return barra
        }
    }
}

package com.example.tutoriamovil2.graficas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tutoriamovil2.R

/**
 * Barras con título, valores sobre cada barra y mensaje cuando no hay datos.
 * Horizontales para nombres largos (clases, materias); verticales para meses o semanas.
 */
class GraficaBarrasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    private val titulo = TextView(context)
    private val barras = BarrasCanvas(context)
    private val vacio = TextView(context)

    /** Verticales (por defecto) u horizontales. Se fija antes de llamar a [mostrar]. */
    var horizontal: Boolean = false
        set(valor) {
            field = valor
            barras.horizontal = valor
        }

    init {
        orientation = VERTICAL
        titulo.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(ContextCompat.getColor(context, R.color.ink))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        addView(titulo, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(barras, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        vacio.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(ContextCompat.getColor(context, R.color.grey))
            gravity = Gravity.CENTER
            visibility = GONE
        }
        addView(vacio, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        })
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        barras.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isFocusable = true
        agregarDescargaGrafica { titulo.text.toString() }
    }

    /** Si todos los valores son cero se considera sin datos. */
    fun mostrar(tituloTexto: String, puntos: List<PuntoGrafica>, mensajeVacio: String = "Sin datos para mostrar.") {
        titulo.text = tituloTexto
        val conDatos = puntos.isNotEmpty() && CalculoGraficas.total(puntos) > 0.0
        barras.visibility = if (conDatos) VISIBLE else GONE
        vacio.visibility = if (conDatos) GONE else VISIBLE
        vacio.text = mensajeVacio
        if (conDatos) barras.datos(puntos)
        contentDescription = CalculoGraficas.descripcion(tituloTexto, puntos, conPorcentaje = false, vacio = mensajeVacio)
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    private class BarrasCanvas(context: Context) : View(context) {
        var horizontal = false
        private var puntos: List<PuntoGrafica> = emptyList()
        private val densidad = resources.displayMetrics.density
        private val escala = resources.displayMetrics.scaledDensity
        private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        private val texto = TextPaint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val tinta = ContextCompat.getColor(context, R.color.ink)
        private val gris = ContextCompat.getColor(context, R.color.grey)
        private val linea = ContextCompat.getColor(context, R.color.line)

        fun datos(nuevos: List<PuntoGrafica>) {
            puntos = nuevos
            requestLayout()
            invalidate()
        }

        override fun onMeasure(anchoSpec: Int, altoSpec: Int) {
            val ancho = MeasureSpec.getSize(anchoSpec)
            val alto = if (horizontal) (puntos.size * FILA_DP * densidad).toInt() else (ALTO_VERTICAL_DP * densidad).toInt()
            setMeasuredDimension(ancho, alto)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (puntos.isEmpty()) return
            val maximo = puntos.maxOf { it.valor }
            if (horizontal) dibujarHorizontal(canvas, maximo) else dibujarVertical(canvas, maximo)
        }

        private fun dibujarHorizontal(canvas: Canvas, maximo: Double) {
            texto.textSize = 12f * escala
            val anchoEtiqueta = width * 0.34f
            val anchoValor = 34f * densidad
            val inicioBarra = anchoEtiqueta + 8f * densidad
            val largoMax = (width - inicioBarra - anchoValor).coerceAtLeast(1f)
            val grosor = 16f * densidad
            puntos.forEachIndexed { i, p ->
                val centro = (i + 0.5f) * FILA_DP * densidad
                texto.color = tinta
                texto.textAlign = Paint.Align.LEFT
                val nombre = TextUtils.ellipsize(p.nombre, texto, anchoEtiqueta, TextUtils.TruncateAt.END).toString()
                canvas.drawText(nombre, 0f, centro + texto.textSize / 3f, texto)
                pincel.color = linea
                rect.set(inicioBarra, centro - grosor / 2f, inicioBarra + largoMax, centro + grosor / 2f)
                canvas.drawRoundRect(rect, 4f * densidad, 4f * densidad, pincel)
                val largo = largoMax * CalculoGraficas.fraccionBarra(p.valor, maximo)
                if (largo > 0f) {
                    pincel.color = p.color
                    rect.set(inicioBarra, centro - grosor / 2f, inicioBarra + maxOf(largo, 4f * densidad), centro + grosor / 2f)
                    canvas.drawRoundRect(rect, 4f * densidad, 4f * densidad, pincel)
                }
                texto.color = gris
                canvas.drawText(CalculoGraficas.valorTexto(p.valor), inicioBarra + largoMax + 6f * densidad, centro + texto.textSize / 3f, texto)
            }
        }

        private fun dibujarVertical(canvas: Canvas, maximo: Double) {
            texto.textSize = 11f * escala
            val altoEtiqueta = 18f * densidad
            val altoValor = 16f * densidad
            val base = height - altoEtiqueta
            val zona = width.toFloat() / puntos.size
            val ancho = minOf(zona * 0.6f, 40f * densidad)
            val altoMax = (base - altoValor).coerceAtLeast(1f)
            pincel.color = linea
            canvas.drawRect(0f, base, width.toFloat(), base + 1f * densidad, pincel)
            puntos.forEachIndexed { i, p ->
                val centro = zona * (i + 0.5f)
                val alto = altoMax * CalculoGraficas.fraccionBarra(p.valor, maximo)
                if (alto > 0f) {
                    pincel.color = p.color
                    rect.set(centro - ancho / 2f, base - maxOf(alto, 3f * densidad), centro + ancho / 2f, base)
                    canvas.drawRoundRect(rect, 4f * densidad, 4f * densidad, pincel)
                }
                texto.textAlign = Paint.Align.CENTER
                texto.color = tinta
                canvas.drawText(CalculoGraficas.valorTexto(p.valor), centro, base - maxOf(alto, 3f * densidad) - 4f * densidad, texto)
                texto.color = gris
                val nombre = TextUtils.ellipsize(p.nombre, texto, zona, TextUtils.TruncateAt.END).toString()
                canvas.drawText(nombre, centro, height - 4f * densidad, texto)
            }
        }

        private companion object {
            const val FILA_DP = 30f
            const val ALTO_VERTICAL_DP = 170f
        }
    }
}

package com.example.tutoriamovil2.graficas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tutoriamovil2.R

/**
 * Dona (o torta) con título, leyenda de valores y mensaje cuando no hay datos.
 * Se alimenta con [mostrar]; todo se dibuja con Canvas.
 */
class GraficaDonaView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    private val titulo = TextView(context)
    private val dona = DonaCanvas(context)
    private val leyenda = LinearLayout(context)
    private val vacio = TextView(context)
    private var selectorFacultad: android.widget.Spinner? = null

    private var textoVacio = "Sin datos para mostrar."

    init {
        orientation = VERTICAL
        val tinta = ContextCompat.getColor(context, R.color.ink)
        val gris = ContextCompat.getColor(context, R.color.grey)
        titulo.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(tinta)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        addView(titulo, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(dona, LayoutParams(dp(180), dp(180)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(8)
        })
        leyenda.orientation = VERTICAL
        addView(leyenda, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        vacio.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(gris)
            gravity = Gravity.CENTER
            visibility = GONE
        }
        addView(vacio, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        })
        // La gráfica se lee como un solo bloque, no pieza por pieza.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        dona.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        leyenda.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        isFocusable = true
        agregarDescargaGrafica { titulo.text.toString() }
    }

    /** Dibuja los [puntos]; si la suma es cero muestra [mensajeVacio]. */
    fun mostrar(tituloTexto: String, puntos: List<PuntoGrafica>, mensajeVacio: String = textoVacio, etiquetaTotal: String = "total") {
        textoVacio = mensajeVacio
        titulo.text = tituloTexto
        val validos = puntos.filter { it.valor > 0.0 }
        val suma = CalculoGraficas.total(validos)
        val conDatos = validos.isNotEmpty() && suma > 0.0
        dona.visibility = if (conDatos) VISIBLE else GONE
        leyenda.visibility = if (puntos.isNotEmpty()) VISIBLE else GONE
        vacio.visibility = if (conDatos) GONE else VISIBLE
        vacio.text = mensajeVacio
        leyenda.removeAllViews()
        if (conDatos) {
            dona.datos(validos, CalculoGraficas.valorTexto(suma), etiquetaTotal)
        }
        puntos.forEach { leyenda.addView(filaLeyenda(it, suma)) }
        contentDescription = CalculoGraficas.descripcion(tituloTexto, validos, conPorcentaje = true, vacio = mensajeVacio)
    }

    fun filtrarFacultad(opciones: List<String>, seleccionada: String?, alCambiar: (String?) -> Unit) {
        val selector = selectorFacultad ?: android.widget.Spinner(context).also {
            selectorFacultad = it
            addView(TextView(context).apply { text = "Facultad" }, 0)
            addView(it, 1)
            it.contentDescription = "Facultad"
        }
        val nombres = listOf("Todas las facultades") + opciones
        selector.onItemSelectedListener = null
        selector.adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, nombres)
        selector.setSelection((opciones.indexOf(seleccionada) + 1).coerceAtLeast(0))
        selector.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val elegida = opciones.getOrNull(position - 1)
                if (elegida != seleccionada) alCambiar(elegida)
            }
        }
    }

    private fun filaLeyenda(punto: PuntoGrafica, suma: Double): View {
        val fila = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, dp(3))
        }
        val muestra = View(context).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(punto.color)
            }
        }
        fila.addView(muestra, LayoutParams(dp(12), dp(12)).apply { marginEnd = dp(10) })
        fila.addView(TextView(context).apply {
            text = punto.nombre
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(ContextCompat.getColor(context, R.color.ink))
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        fila.addView(TextView(context).apply {
            text = "${CalculoGraficas.valorTexto(punto.valor)}  ·  ${CalculoGraficas.porcentajeEntero(punto.valor, suma)} %"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(ContextCompat.getColor(context, R.color.grey))
        }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        return fila
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    /** Anillo con el total al centro. */
    private class DonaCanvas(context: Context) : View(context) {
        private var puntos: List<PuntoGrafica> = emptyList()
        private var textoTotal = ""
        private var etiqueta = ""
        private val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val pincelTexto = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val area = RectF()

        fun datos(nuevos: List<PuntoGrafica>, total: String, etiquetaTotal: String) {
            puntos = nuevos
            textoTotal = total
            etiqueta = etiquetaTotal
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (puntos.isEmpty()) return
            val lado = minOf(width, height).toFloat()
            val grosor = lado * 0.2f
            pincel.strokeWidth = grosor
            val margen = grosor / 2f + 2f
            area.set((width - lado) / 2f + margen, (height - lado) / 2f + margen,
                (width + lado) / 2f - margen, (height + lado) / 2f - margen)
            val separacion = if (puntos.size > 1) 1.5f else 0f
            CalculoGraficas.arcos(puntos).forEachIndexed { i, arco ->
                pincel.color = puntos[i].color
                val barrido = (arco.barrido - separacion).coerceAtLeast(0.5f)
                canvas.drawArc(area, arco.inicio + separacion / 2f, barrido, false, pincel)
            }
            val densidad = resources.displayMetrics.scaledDensity
            pincelTexto.color = ContextCompat.getColor(context, R.color.ink)
            pincelTexto.textSize = 26f * densidad
            pincelTexto.isFakeBoldText = true
            canvas.drawText(textoTotal, width / 2f, height / 2f + 4f * densidad, pincelTexto)
            pincelTexto.color = ContextCompat.getColor(context, R.color.grey)
            pincelTexto.textSize = 12f * densidad
            pincelTexto.isFakeBoldText = false
            canvas.drawText(etiqueta, width / 2f, height / 2f + 22f * densidad, pincelTexto)
        }
    }
}

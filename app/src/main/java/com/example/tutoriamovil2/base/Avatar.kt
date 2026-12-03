package com.example.tutoriamovil2.base

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.example.tutoriamovil2.R
import java.util.Locale

fun avatarIniciales(contexto: Context, nombre: String): Drawable = object : Drawable() {
    private val iniciales = nombre.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.take(1) }.uppercase(Locale.getDefault())
    private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: Canvas) {
        val area = RectF(bounds)
        val radio = minOf(area.width(), area.height()) / 2f
        pincel.color = ContextCompat.getColor(contexto, R.color.primary)
        canvas.drawCircle(area.centerX(), area.centerY(), radio, pincel)
        pincel.color = Color.WHITE
        pincel.textSize = radio * 0.8f
        pincel.textAlign = Paint.Align.CENTER
        pincel.isFakeBoldText = true
        canvas.drawText(iniciales, area.centerX(), area.centerY() - (pincel.ascent() + pincel.descent()) / 2, pincel)
    }
    override fun setAlpha(alpha: Int) { pincel.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { pincel.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
}

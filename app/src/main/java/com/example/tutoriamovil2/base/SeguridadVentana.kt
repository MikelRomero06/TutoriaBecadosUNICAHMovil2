package com.example.tutoriamovil2.base

import android.view.Window
import android.view.WindowManager

fun Window.protegerContenido(proteger: Boolean = true) {
    if (proteger) addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    else clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
}

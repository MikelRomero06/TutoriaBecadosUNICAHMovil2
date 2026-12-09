package com.example.tutoriamovil2.Login

import com.example.tutoriamovil2.base.protegerContenido
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import com.example.tutoriamovil2.base.prepararInsetsTeclado
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import com.example.tutoriamovil2.R

class Login : AppCompatActivity() {

    private var enLogin = true
    private var barras = Insets.NONE
    private var teclado = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        // Todo el flujo de acceso lleva contraseñas o códigos: sin capturas ni vista previa en recientes.
        window.protegerContenido()

        val contenedor = findViewById<View>(R.id.nav_host_fragment)
        val franja = findViewById<View>(R.id.franjaEstado)
        prepararInsetsTeclado(contenedor, aplicar = { _, insets, alturaTeclado ->
            barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            teclado = alturaTeclado
            ajustarBordes(contenedor, franja)
        })

        // El login pinta su encabezado azul detrás de la barra de estado;
        // en el registro esa zona la cubre la franja azul.
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navHost.navController.addOnDestinationChangedListener { _, destino, _ ->
            enLogin = destino.id == R.id.loginFragment
            ajustarBordes(contenedor, franja)
        }
        // Una llamada rechazada por cuenta en revisión nos trae directo a la pantalla de estado.
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_CUENTA_EN_REVISION, false)) {
            navHost.navController.navigate(R.id.cuentaRevisionFragment)
        }
        // Una llamada rechazada por correo vencido nos trae directo a "Confirme su correo".
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_CORREO_VENCIDO, false)) {
            navHost.navController.navigate(R.id.correoVencidoFragment)
        }
        // Todas las pantallas de este flujo tienen azul arriba: íconos en blanco.
        WindowCompat.getInsetsController(window, contenedor).isAppearanceLightStatusBars = false
    }

    override fun onResume() {
        super.onResume()
        com.example.tutoriamovil2.red.EventosSesion.alCaducar = {
            runOnUiThread {
                val host = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                host.navController.popBackStack(R.id.loginFragment, false)
                (host.childFragmentManager.primaryNavigationFragment as? LoginFragment)?.mostrarMensajeSalida()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        com.example.tutoriamovil2.red.EventosSesion.alCaducar = null
    }

    private fun ajustarBordes(contenedor: View, franja: View) {
        franja.updateLayoutParams { height = if (enLogin) 0 else barras.top }
        contenedor.updatePadding(
            left = barras.left,
            right = barras.right,
            top = 0,
            // Con el teclado abierto se deja su espacio para que el botón siga a la vista.
            bottom = if (enLogin) teclado else maxOf(barras.bottom, teclado),
        )
    }

    companion object {
        private const val EXTRA_CUENTA_EN_REVISION = "cuenta_en_revision"
        private const val EXTRA_CORREO_VENCIDO = "correo_vencido"

        /** Abre el login parado en "Confirme su correo" (limpia la pila anterior). */
        fun intentCorreoVencido(contexto: Context): Intent =
            Intent(contexto, Login::class.java).apply {
                putExtra(EXTRA_CORREO_VENCIDO, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

        /** Abre el login ya parado en la pantalla de estado de la cuenta (limpia la pila anterior). */
        fun intentCuentaEnRevision(contexto: Context): Intent =
            Intent(contexto, Login::class.java).apply {
                putExtra(EXTRA_CUENTA_EN_REVISION, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
    }
}

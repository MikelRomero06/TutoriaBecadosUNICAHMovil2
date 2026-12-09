package com.example.tutoriamovil2.Validador

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.tutoriamovil2.Login.Login
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.prepararMarcoConBarra
import com.example.tutoriamovil2.base.prepararInsetsTeclado
import com.example.tutoriamovil2.push.PushNavegacion
import com.example.tutoriamovil2.push.prepararNotificaciones
import com.example.tutoriamovil2.red.EventosSesion
import com.google.android.material.bottomnavigation.BottomNavigationView

/** Panel del validador: revisión de cuentas, fotos y perfil. */
class Validador : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_validador)
        val barraInferior = findViewById<BottomNavigationView>(R.id.bottomNavValidador)
        prepararMarcoConBarra(
            raiz = findViewById(R.id.ConstraintLayout),
            franja = findViewById(R.id.franjaEstado),
            barraInferior = barraInferior,
        )

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_validador) as NavHostFragment
        barraInferior.setupWithNavController(navHost.navController)
        prepararInsetsTeclado(findViewById(R.id.nav_host_validador), espacioInferior = { barraInferior.height })

        com.example.tutoriamovil2.red.SesionStore.guardarDestino("validador")
    }

    override fun onResume() {
        super.onResume()
        // Si el servidor responde 401, se vuelve al login.
        EventosSesion.alCaducar = {
            runOnUiThread {
                android.widget.Toast.makeText(this, R.string.sesion_vencida, android.widget.Toast.LENGTH_LONG).show()
                volverAlLogin()
            }
        }
        // Si pasó el año del correo, se pide confirmarlo.
        EventosSesion.alCorreoVencido = { runOnUiThread { irACorreoVencido() } }
    }

    private fun irACorreoVencido() {
        startActivity(Login.intentCorreoVencido(this))
        finish()
    }

    override fun onPause() {
        super.onPause()
        EventosSesion.alCaducar = null
        EventosSesion.alCorreoVencido = null
    }

    private fun volverAlLogin() {
        val intent = Intent(this, Login::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}

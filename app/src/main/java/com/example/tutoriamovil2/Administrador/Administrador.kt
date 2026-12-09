package com.example.tutoriamovil2.Administrador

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

/** Panel del administrador (Bienestar): inicio, no realizadas, aprobaciones y bitácora. */
class Administrador : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_administrador)
        val barraInferior = findViewById<BottomNavigationView>(R.id.bottomNavAdministrador)
        prepararMarcoConBarra(
            raiz = findViewById(R.id.ConstraintLayout),
            franja = findViewById(R.id.franjaEstado),
            barraInferior = barraInferior,
        )

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_administrador) as NavHostFragment
        barraInferior.setupWithNavController(navHost.navController)
        prepararInsetsTeclado(findViewById(R.id.nav_host_administrador), espacioInferior = { barraInferior.height })

        com.example.tutoriamovil2.red.SesionStore.guardarDestino("admin")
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

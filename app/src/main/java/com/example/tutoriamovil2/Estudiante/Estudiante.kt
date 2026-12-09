package com.example.tutoriamovil2.Estudiante

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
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
import kotlinx.coroutines.launch

class Estudiante : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_estudiante)
        val barraInferior = findViewById<BottomNavigationView>(R.id.bottomNavEstudiante)
        prepararMarcoConBarra(
            raiz = findViewById(R.id.ConstraintLayout),
            franja = findViewById(R.id.franjaEstado),
            barraInferior = barraInferior,
        )

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_estudiante) as NavHostFragment
        barraInferior.setupWithNavController(navHost.navController)
        prepararInsetsTeclado(findViewById(R.id.nav_host_estudiante), espacioInferior = { barraInferior.height })

        prepararNotificaciones(PushNavegacion.DESTINO_ESTUDIANTE)
        if (savedInstanceState == null) abrirDesdePush(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        abrirDesdePush(intent)
    }

    /** Toque de una notificación: la citación va a Notificaciones; la respuesta del buzón, al buzón; la tutoría, a su detalle. */
    private fun abrirDesdePush(intent: Intent) {
        if (!PushNavegacion.esPush(intent.extras)) return
        val datos = PushNavegacion.datos(intent.extras)
        intent.replaceExtras(Bundle())
        val nav = (supportFragmentManager.findFragmentById(R.id.nav_host_estudiante) as NavHostFragment).navController
        findViewById<View>(R.id.nav_host_estudiante).post {
            val tutoriaId = datos.tutoriaId
            if (datos.esSugerencia) {
                nav.navigate(R.id.buzon)
                return@post
            }
            if (tutoriaId == null || datos.esCitacion) {
                nav.navigate(R.id.notificaciones)
                return@post
            }
            lifecycleScope.launch {
                val tutoria = PushNavegacion.buscarTutoria(this@Estudiante, tutoriaId)
                if (tutoria != null) {
                    nav.navigate(R.id.estudianteTutoriaSolicitada, tutoria.comoArgumentos())
                } else {
                    findViewById<BottomNavigationView>(R.id.bottomNavEstudiante).selectedItemId = R.id.misTutoriasFragment
                }
            }
        }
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
        // Si el servidor responde 403 porque la cuenta sigue en revisión, se muestra su estado.
        EventosSesion.alCuentaEnRevision = { runOnUiThread { irACuentaEnRevision() } }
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
        EventosSesion.alCuentaEnRevision = null
    }

    private fun irACuentaEnRevision() {
        startActivity(Login.intentCuentaEnRevision(this))
        finish()
    }

    private fun volverAlLogin() {
        val intent = Intent(this, Login::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
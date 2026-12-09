package com.example.tutoriamovil2.Administrador

import android.graphics.Rect
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.base.descargarReporte
import com.example.tutoriamovil2.graficas.GraficaBarrasView
import com.example.tutoriamovil2.graficas.GraficaDonaView
import com.example.tutoriamovil2.graficas.comoCategorias
import com.example.tutoriamovil2.graficas.comoEstados
import com.example.tutoriamovil2.graficas.comoSemanas
import com.example.tutoriamovil2.red.Enlaces
import com.example.tutoriamovil2.red.dto.AdminGraficasDto
import com.example.tutoriamovil2.databinding.FragmentInicioBinding
import com.example.tutoriamovil2.databinding.ItemKpiAdminBinding
import com.example.tutoriamovil2.databinding.ItemProgramaCampusBinding
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Inicio del administrador: contadores pendientes y tutorías de hoy. */
class Inicio : Fragment() {

    private var _binding: FragmentInicioBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminInicioViewModel by viewModels()
    private val adapter = TutoriaHoyAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentInicioBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val hoy = SimpleDateFormat("EEEE d MMM yyyy", Locale("es", "HN")).format(Date())
            .replace(".", "").replaceFirstChar { it.uppercase() }
        configurarEncabezado(binding.encabezado, R.string.admin_saludo)
        binding.encabezado.tvSubtitulo.isVisible = true
        binding.encabezado.tvSubtitulo.text = getString(R.string.admin_resumen_fecha, hoy)
        binding.vacioHoy.tvMensaje.setText(R.string.admin_hoy_vacio)

        binding.rvTutoriasHoy.adapter = adapter
        binding.btnReintentarCarga.setOnClickListener { viewModel.cargar() }
        binding.btnResumenCsv.setOnClickListener { exportar(Enlaces.Reporte.RESUMEN, "csv") }
        binding.btnResumenPdf.setOnClickListener { exportar(Enlaces.Reporte.RESUMEN, "pdf") }
        binding.btnProgramaCsv.setOnClickListener { exportar(Enlaces.Reporte.PROGRAMA, "csv") }
        binding.btnProgramaPdf.setOnClickListener { exportar(Enlaces.Reporte.PROGRAMA, "pdf") }

        viewModel.errorFiltro.observe(viewLifecycleOwner) {
            if (!it.isNullOrBlank()) {
                android.widget.Toast.makeText(requireContext(), it, android.widget.Toast.LENGTH_LONG).show()
                viewModel.errorFiltro.value = null
            }
        }
        configurarTarjetas()

        // Cada contador lleva a la pestaña donde se resuelve.
        binding.kpiAprobaciones.root.setOnClickListener { irA(R.id.adminAprobaciones) }
        binding.kpiNoRealizadas.root.setOnClickListener { irA(R.id.adminNoRealizadas) }
        binding.kpiEventos.root.setOnClickListener { irA(R.id.adminBitacora) }
        binding.kpiHoy.root.setOnClickListener { irATutoriasHoy() }
        viewModel.subtituloPrograma.observe(viewLifecycleOwner) {
            if (it.isNotBlank()) binding.tvSubtituloRegistrados.text = it
        }

        viewModel.esPrincipal.observe(viewLifecycleOwner) { pintarPrograma() }
        viewModel.programa.observe(viewLifecycleOwner) { pintarPrograma() }
        viewModel.errorPrograma.observe(viewLifecycleOwner) { pintarPrograma() }

        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            binding.progress.isVisible = estado is EstadoAdminInicio.Cargando
            binding.scrollInicio.isVisible = estado is EstadoAdminInicio.Exito
            binding.grupoError.isVisible = estado is EstadoAdminInicio.Error

            when (estado) {
                EstadoAdminInicio.Cargando -> Unit
                is EstadoAdminInicio.Error -> binding.tvError.text = estado.mensaje
                is EstadoAdminInicio.Exito -> {
                    val c = estado.resumen.contadores
                    val totalHoy = maxOf(c.tutoriasHoy, estado.tutorias.size)
                    mostrarValor(binding.kpiEstudiantes, c.estudiantesRegistrados)
                    mostrarValor(binding.kpiTutores, c.tutoresRegistrados)
                    mostrarValor(binding.kpiAprobaciones, c.aprobacionesPendientes, resaltar = true)
                    mostrarValor(binding.kpiNoRealizadas, c.noRealizadasSinRevisar, resaltar = true)
                    mostrarValor(binding.kpiEventos, c.eventosSinRevisar, resaltar = true)
                    mostrarValor(binding.kpiHoy, totalHoy, actividad = true)
                    pintarGraficas(
                        estado.resumen.graficas, binding.cardGraficasResumen,
                        binding.graficaEstados, binding.graficaSemanas, binding.graficaMaterias, binding.graficaCarreras,
                    )
                    estado.resumen.graficas?.let {
                        binding.graficaCarreras.filtrarFacultad(it.facultades.orEmpty(), viewModel.facultadResumen, viewModel::filtrarResumen)
                    }
                    adapter.submitList(estado.tutorias)
                    binding.rvTutoriasHoy.isVisible = estado.tutorias.isNotEmpty()
                    binding.vacioHoy.root.isVisible = estado.tutorias.isEmpty()
                }
            }
        }
    }

    /** Al volver de aprobar algo, los contadores se actualizan. */
    override fun onResume() {
        super.onResume()
        viewModel.cargar()
    }

    /** Fija icono, etiqueta y acción de cada tarjeta; el valor llega con los datos. */
    private fun configurarTarjetas() {
        fun tarjeta(
            k: ItemKpiAdminBinding, icono: Int, etiqueta: Int,
            nota: Int? = null, accion: Int? = null,
        ) {
            k.ivIcono.setImageResource(icono)
            k.tvEtiqueta.setText(etiqueta)
            k.tvNota.isVisible = nota != null
            nota?.let(k.tvNota::setText)
            k.tvAccion.isVisible = accion != null
            accion?.let(k.tvAccion::setText)
            k.root.isClickable = accion != null
            k.root.isFocusable = accion != null
        }
        tarjeta(binding.kpiEstudiantes, R.drawable.ic_kpi_estudiantes, R.string.admin_estudiantes_registrados, nota = R.string.admin_tutores_aparte)
        tarjeta(binding.kpiTutores, R.drawable.ic_kpi_tutores, R.string.admin_tutores_registrados)
        tarjeta(binding.kpiAprobaciones, R.drawable.ic_kpi_aprobaciones, R.string.admin_metrica_aprobaciones, accion = R.string.admin_accion_revisar)
        tarjeta(binding.kpiNoRealizadas, R.drawable.ic_kpi_no_realizadas, R.string.admin_metrica_no_realizadas, accion = R.string.admin_accion_revisar)
        tarjeta(binding.kpiEventos, R.drawable.ic_kpi_eventos, R.string.admin_metrica_eventos, accion = R.string.admin_accion_revisar)
        tarjeta(binding.kpiHoy, R.drawable.ic_kpi_hoy, R.string.admin_metrica_hoy, accion = R.string.admin_accion_ver_hoy)
    }

    /** Muestra el número; pendientes con valor y actividad de hoy se resaltan como en la web. */
    private fun mostrarValor(k: ItemKpiAdminBinding, valor: Int, resaltar: Boolean = false, actividad: Boolean = false) {
        val ctx = requireContext()
        k.tvValor.text = valor.toString()
        val pendiente = resaltar && valor > 0
        val activo = actividad && valor > 0
        k.root.setCardBackgroundColor(ctx.getColor(if (pendiente) R.color.accent_container else R.color.white))
        k.root.strokeColor = ctx.getColor(
            when {
                pendiente -> R.color.accent
                activo -> R.color.primary_soft
                else -> R.color.line
            },
        )
        k.root.strokeWidth = ((if (pendiente) 2 else 1) * resources.displayMetrics.density).toInt()
        if (k.root.isClickable) {
            k.root.contentDescription = getString(R.string.admin_kpi_cd, k.tvEtiqueta.text, valor)
        }
    }

    /** Estructura del programa: totales, tabla por campus y estados de carga o error. */
    private fun pintarPrograma() {
        binding.cardPrograma.isVisible = viewModel.esPrincipal.value == true
        val datos = viewModel.programa.value
        binding.grupoProgramaDatos.isVisible = datos != null
        binding.tvProgramaEstado.isVisible = datos == null
        if (datos == null) {
            binding.tvProgramaEstado.text = viewModel.errorPrograma.value ?: getString(R.string.usuarios_cargando)
            return
        }
        pintarGraficas(
            datos.graficas, binding.grupoGraficasPrograma,
            binding.progEstados, binding.progSemanas, binding.progMaterias, binding.progCarreras,
        )
        datos.graficas?.let {
            binding.progCarreras.filtrarFacultad(it.facultades.orEmpty(), viewModel.facultadPrograma, viewModel::filtrarPrograma)
        }
        binding.tvProgEstudiantes.text = datos.totales.estudiantes.toString()
        binding.tvProgTutores.text = datos.totales.tutores.toString()
        val lista = binding.listaCampus
        lista.removeAllViews()
        datos.porCampus.forEachIndexed { i, sede ->
            val fila = ItemProgramaCampusBinding.inflate(layoutInflater, lista, false)
            fila.tvCampus.text = sede.nombre
            fila.tvEstudiantes.text = sede.estudiantes.toString()
            fila.tvTutores.text = sede.tutores.toString()
            fila.divisor.isVisible = i < datos.porCampus.lastIndex
            lista.addView(fila.root)
        }
    }

    /** Las cuatro gráficas del servidor; si no llegaron `graficas`, el bloque se oculta. */
    private fun pintarGraficas(
        g: AdminGraficasDto?, contenedor: View,
        estados: GraficaDonaView, semanas: GraficaBarrasView, materias: GraficaBarrasView, carreras: GraficaDonaView,
    ) {
        contenedor.isVisible = g != null
        if (g == null) return
        estados.mostrar(getString(R.string.graficas_estados), g.estados.comoEstados(), getString(R.string.graficas_sin_tutorias), getString(R.string.graficas_total))
        semanas.mostrar(getString(R.string.graficas_semanas), g.semanales.comoSemanas(), getString(R.string.graficas_sin_tutorias))
        materias.horizontal = true
        materias.mostrar(getString(R.string.graficas_materias), g.materias.comoCategorias(getString(R.string.graficas_sin_dato)), getString(R.string.graficas_sin_tutorias))
        carreras.mostrar(getString(R.string.graficas_carreras), g.carreras.comoCategorias(getString(R.string.graficas_sin_carrera)), getString(R.string.graficas_sin_tutorias), getString(R.string.graficas_total))
    }

    private fun exportar(tipo: String, formato: String) {
        val facultad = if (tipo == Enlaces.Reporte.PROGRAMA) viewModel.facultadPrograma else viewModel.facultadResumen
        descargarReporte(tipo, formato, facultad?.let { mapOf("facultad" to it) }.orEmpty())
    }

    /** Baja hasta la lista de tutorías de hoy. */
    private fun irATutoriasHoy() {
        val destino = binding.tvTituloHoy
        val zona = Rect()
        destino.getDrawingRect(zona)
        binding.scrollInicio.offsetDescendantRectToMyCoords(destino, zona)
        val margen = (16 * resources.displayMetrics.density).toInt()
        binding.scrollInicio.smoothScrollTo(0, (zona.top - margen).coerceAtLeast(0))
    }

    private fun irA(destino: Int) {
        requireActivity().findViewById<BottomNavigationView>(R.id.bottomNavAdministrador)?.selectedItemId = destino
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

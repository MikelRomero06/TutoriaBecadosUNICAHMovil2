package com.example.tutoriamovil2.Administrador

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.databinding.FragmentAdminCitarBinding
import com.example.tutoriamovil2.red.dto.CitacionPeticion
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Crea una citación desde una tutoría no realizada o desde un evento de la bitácora.
 * Los datos llegan por argumentos: ver las constantes de [Companion].
 */
class AdminCitar : Fragment() {

    private var _binding: FragmentAdminCitarBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminCitarViewModel by viewModels()

    private var tutoriaId = 0L
    private var bitacoraId = 0L
    private var tutorId = 0L
    private var estudianteId = 0L
    private var citadoId = 0L

    // Fecha y hora elegidas; -1 es "sin elegir".
    private var anio = -1
    private var mes = -1
    private var dia = -1
    private var hora = -1
    private var minuto = -1

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminCitarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val args = requireArguments()
        tutoriaId = args.getLong(ARG_TUTORIA_ID, 0L)
        bitacoraId = args.getLong(ARG_BITACORA_ID, 0L)
        tutorId = args.getLong(ARG_TUTOR_ID, 0L)
        estudianteId = args.getLong(ARG_ESTUDIANTE_ID, 0L)
        citadoId = args.getLong(ARG_CITADO_ID, 0L)

        if (savedInstanceState != null) {
            anio = savedInstanceState.getInt(ESTADO_ANIO, -1)
            mes = savedInstanceState.getInt(ESTADO_MES, -1)
            dia = savedInstanceState.getInt(ESTADO_DIA, -1)
            hora = savedInstanceState.getInt(ESTADO_HORA, -1)
            minuto = savedInstanceState.getInt(ESTADO_MINUTO, -1)
        }

        prepararCitado(args.getString(ARG_TUTOR_NOMBRE), args.getString(ARG_ESTUDIANTE_NOMBRE), args.getString(ARG_CITADO_NOMBRE))
        val contexto = args.getString(ARG_CONTEXTO)?.ifBlank { null }
        binding.tvCitacionContexto.text = when {
            contexto == null -> getString(R.string.admin_citar_contexto_libre)
            tutoriaId > 0 -> getString(R.string.admin_citar_contexto_tutoria, contexto)
            else -> contexto
        } + (args.getString(ARG_CITADO_NOMBRE)?.let { "\n" + getString(R.string.admin_citar_citado, it) } ?: "")

        mostrarFechaYHora()
        binding.etFecha.setOnClickListener { elegirFecha() }
        binding.etHora.setOnClickListener { elegirHora() }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnCancelar.setOnClickListener { findNavController().navigateUp() }
        com.example.tutoriamovil2.base.prepararFormulario(binding.btnCrearCitacion, binding.etMotivo, binding.etLugar)
        binding.btnCrearCitacion.setOnClickListener { enviar() }

        binding.etMotivo.doAfterTextChanged { binding.tilMotivo.error = null }
        binding.etLugar.doAfterTextChanged { binding.tilLugar.error = null }

        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            val enviando = estado is EstadoCitar.Enviando
            binding.progressCitacion.isVisible = enviando
            binding.btnCrearCitacion.isEnabled = !enviando
            binding.btnCancelar.isEnabled = !enviando
            when (estado) {
                EstadoCitar.Creada -> {
                    Toast.makeText(requireContext(), R.string.admin_citar_creada, Toast.LENGTH_SHORT).show()
                    viewModel.consumir()
                    findNavController().navigateUp()
                }
                is EstadoCitar.Error -> {
                    mostrarError(estado)
                    viewModel.consumir()
                }
                else -> Unit
            }
        }
    }

    /** Con tutor y estudiante se elige a quién citar; con una sola persona el grupo se oculta. */
    private fun prepararCitado(tutor: String?, estudiante: String?, citado: String?) {
        val sinNombre = getString(R.string.admin_sin_nombre)
        val elegible = tutorId > 0 && estudianteId > 0
        binding.rgCitado.isVisible = elegible
        // La etiqueta "¿A quién se cita?" es el hermano anterior del grupo.
        val padre = binding.rgCitado.parent as ViewGroup
        padre.getChildAt(padre.indexOfChild(binding.rgCitado) - 1)?.isVisible = elegible
        if (elegible) {
            binding.rbTutor.text = getString(R.string.admin_citar_rb_tutor, tutor?.ifBlank { null } ?: sinNombre)
            binding.rbEstudiante.text =
                getString(R.string.admin_citar_rb_estudiante, estudiante?.ifBlank { null } ?: sinNombre)
        } else if (citadoId <= 0) {
            // Tutoría con una sola persona conocida: se cita a esa.
            citadoId = maxOf(tutorId, estudianteId)
        }
    }

    private fun elegirFecha() {
        val restricciones = CalendarConstraints.Builder().setValidator(DateValidatorPointForward.now()).build()
        val selector = MaterialDatePicker.Builder.datePicker()
            .setCalendarConstraints(restricciones)
            .build()
        selector.addOnPositiveButtonClickListener { millis ->
            // El selector devuelve la medianoche en UTC.
            val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
            anio = c.get(Calendar.YEAR)
            mes = c.get(Calendar.MONTH)
            dia = c.get(Calendar.DAY_OF_MONTH)
            binding.tilFecha.error = null
            mostrarFechaYHora()
        }
        selector.show(childFragmentManager, "fecha_cita")
    }

    private fun elegirHora() {
        val selector = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(if (hora >= 0) hora else 9)
            .setMinute(if (minuto >= 0) minuto else 0)
            .build()
        selector.addOnPositiveButtonClickListener {
            hora = selector.hour
            minuto = selector.minute
            binding.tilHora.error = null
            mostrarFechaYHora()
        }
        selector.show(childFragmentManager, "hora_cita")
    }

    private fun mostrarFechaYHora() {
        binding.etFecha.setText(
            if (dia < 0) "" else String.format(Locale.US, "%02d/%02d/%04d", dia, mes + 1, anio),
        )
        binding.etHora.setText(
            if (hora < 0) "" else String.format(Locale.US, "%02d:%02d", hora, minuto),
        )
    }

    private fun enviar() {
        var valido = true

        val motivo = binding.etMotivo.text?.toString().orEmpty().trim()
        val lugar = binding.etLugar.text?.toString().orEmpty().trim()
        val mensaje = if (lugar.isEmpty()) motivo else motivo + "\n" + getString(R.string.admin_citar_lugar, lugar)
        if (motivo.length < 10) {
            binding.tilMotivo.error = getString(R.string.admin_err_citar_motivo)
            valido = false
        } else if (mensaje.length > 1000) {
            binding.tilMotivo.error = getString(R.string.admin_err_citar_largo)
            valido = false
        }

        val citado = when {
            binding.rgCitado.isVisible -> when (binding.rgCitado.checkedRadioButtonId) {
                R.id.rbTutor -> tutorId
                R.id.rbEstudiante -> estudianteId
                else -> 0L
            }
            else -> citadoId
        }
        if (citado <= 0) {
            Toast.makeText(requireContext(), R.string.admin_err_citar_citado, Toast.LENGTH_SHORT).show()
            valido = false
        }

        // La fecha es opcional, pero si se pone debe llevar fecha y hora, y ser futura.
        var fechaCita: String? = null
        if (dia >= 0 && hora < 0) {
            binding.tilHora.error = getString(R.string.admin_err_citar_hora)
            valido = false
        } else if (dia < 0 && hora >= 0) {
            binding.tilFecha.error = getString(R.string.admin_err_citar_fecha)
            valido = false
        } else if (dia >= 0) {
            val cita = Calendar.getInstance().apply { set(anio, mes, dia, hora, minuto, 0) }
            if (!cita.after(Calendar.getInstance())) {
                binding.tilFecha.error = getString(R.string.admin_err_citar_fecha_pasada)
                valido = false
            } else {
                fechaCita = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(cita.time)
            }
        }

        if (!valido) return
        viewModel.enviar(
            CitacionPeticion(
                userId = citado,
                mensaje = mensaje,
                fechaCita = fechaCita,
                tutoriaId = tutoriaId.takeIf { it > 0 },
                bitacoraId = bitacoraId.takeIf { it > 0 },
            ),
        )
    }

    /** Cada error 422 va al campo que corresponde; el resto, como aviso. */
    private fun mostrarError(error: EstadoCitar.Error) {
        val deMensaje = error.errores["mensaje"]?.firstOrNull()
        val deFecha = error.errores["fecha_cita"]?.firstOrNull()
        if (deMensaje != null) binding.tilMotivo.error = deMensaje
        if (deFecha != null) binding.tilFecha.error = deFecha
        if (deMensaje == null && deFecha == null) {
            val otro = error.errores.values.firstOrNull()?.firstOrNull() ?: error.mensaje
            Toast.makeText(requireContext(), otro, Toast.LENGTH_LONG).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(ESTADO_ANIO, anio)
        outState.putInt(ESTADO_MES, mes)
        outState.putInt(ESTADO_DIA, dia)
        outState.putInt(ESTADO_HORA, hora)
        outState.putInt(ESTADO_MINUTO, minuto)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_TUTORIA_ID = "tutoriaId"
        const val ARG_BITACORA_ID = "bitacoraId"
        const val ARG_CONTEXTO = "contexto"
        const val ARG_TUTOR_ID = "tutorId"
        const val ARG_TUTOR_NOMBRE = "tutorNombre"
        const val ARG_ESTUDIANTE_ID = "estudianteId"
        const val ARG_ESTUDIANTE_NOMBRE = "estudianteNombre"
        const val ARG_CITADO_ID = "citadoId"
        const val ARG_CITADO_NOMBRE = "citadoNombre"

        private const val ESTADO_ANIO = "anio"
        private const val ESTADO_MES = "mes"
        private const val ESTADO_DIA = "dia"
        private const val ESTADO_HORA = "hora"
        private const val ESTADO_MINUTO = "minuto"
    }
}

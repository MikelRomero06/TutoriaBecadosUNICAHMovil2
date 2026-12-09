package com.example.tutoriamovil2.Estudiante

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentExplorarBinding
import com.example.tutoriamovil2.red.CargadorFotos
import com.example.tutoriamovil2.red.Resultado
import com.example.tutoriamovil2.red.dto.MateriaDto
import com.example.tutoriamovil2.red.dto.CarreraDto
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.RadioButton
import android.widget.TextView
import com.google.android.material.textfield.TextInputEditText
import java.text.Normalizer
import java.util.Locale

class ExplorarFragment : Fragment() {

    private var _binding: FragmentExplorarBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExplorarViewModel by viewModels()
    private lateinit var tutorAdapter: TutorAdapter
    private var filtros: FiltrosVisibles? = null

    private var sincronizandoFiltros = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentExplorarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarLista()
        configurarCabecera()
        configurarBuscador()
        configurarChips()
        observar()

        viewModel.iniciar()
    }

    // CONFIGURAR LISTADO DE TUTORES
    private fun configurarLista() {
        tutorAdapter = TutorAdapter(
            mostrarFoto = { vista, url ->
                CargadorFotos.mostrar(
                    viewLifecycleOwner.lifecycleScope,
                    vista,
                    url
                )
            },
            alTocar = { tutor ->
                findNavController().navigate(
                    R.id.estudiantePerfilTutor,
                    Bundle().apply {
                        putLong(EstudiantePerfilTutor.ARG_TUTOR_ID, tutor.id)
                    },
                )
            },
        )

        val lm = LinearLayoutManager(requireContext())

        binding.rvTutores.layoutManager = lm
        binding.rvTutores.adapter = tutorAdapter

        binding.rvTutores.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    rv: RecyclerView,
                    dx: Int,
                    dy: Int
                ) {
                    if (
                        dy > 0 &&
                        lm.findLastVisibleItemPosition() >=
                        tutorAdapter.itemCount - 3
                    ) {
                        viewModel.cargarMas()
                    }
                }
            }
        )

        binding.btnReintentar.setOnClickListener {
            viewModel.reintentar()
        }
    }

    private fun configurarCabecera() {
        binding.btnNotif.setOnClickListener {
            findNavController().navigate(R.id.notificaciones)
        }
    }

    private fun configurarBuscador() {
        binding.etBuscar.doAfterTextChanged {
            if (!sincronizandoFiltros) {
                viewModel.buscar(it?.toString().orEmpty())
            }
        }

        binding.btnLimpiarFiltros.setOnClickListener {
            sincronizandoFiltros = true

            try {
                binding.etBuscar.text.clear()
            } finally {
                sincronizandoFiltros = false
            }

            viewModel.limpiarFiltros()
        }
    }

    private fun configurarChips() {

        binding.grupoCarrera.setOnCheckedStateChangeListener { _, ids ->
            if (!sincronizandoFiltros) {
                if (ids.isNotEmpty()) {
                    viewModel.usarMiCarrera(ids.contains(R.id.chipCarrera))
                } else if (filtros?.carreraElegida == null) {
                    sincronizandoFiltros = true
                    try {
                        binding.grupoCarrera.check(
                            if (filtros?.soloMiCarrera == true) R.id.chipCarrera else R.id.chipTodas
                        )
                    } finally {
                        sincronizandoFiltros = false
                    }
                }
            }
        }

        binding.grupoModalidad.setOnCheckedStateChangeListener { _, ids ->

            if (!sincronizandoFiltros) {
                viewModel.filtrarModalidad(
                    when {
                        ids.contains(R.id.chipPresencial) ->
                            "PRESENCIAL"

                        ids.contains(R.id.chipVirtual) ->
                            "VIRTUAL"

                        else -> null
                    },
                )
            }
        }

        binding.chipOtraCarrera.setOnClickListener {
            binding.chipOtraCarrera.isChecked = filtros?.carreraElegida != null
            elegirCarrera()
        }

        binding.chipMateria.setOnClickListener {

            binding.chipMateria.isChecked =
                filtros?.materia != null

            elegirMateria()
        }

        binding.chipMateria.setOnCloseIconClickListener {
            viewModel.elegirMateria(null)
        }
    }

    private fun elegirCarrera() {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.chipOtraCarrera.isEnabled = false
            try {
                val carreras = viewModel.carrerasParaFiltro()
                if (_binding == null) return@launch
                if (carreras.isEmpty()) {
                    aviso("No se pudieron cargar las carreras. Intentá nuevamente.")
                } else {
                    mostrarDialogoCarreras(carreras)
                }
            } finally {
                _binding?.chipOtraCarrera?.isEnabled = true
            }
        }
    }

    private fun mostrarDialogoCarreras(carreras: Map<Long, String>) {
        val vista = layoutInflater.inflate(R.layout.dialog_filtrar_carrera, null)
        val buscador = vista.findViewById<TextInputEditText>(R.id.etBuscarCarrera)
        val lista = vista.findViewById<ListView>(R.id.listaCarreras)
        val cantidad = vista.findViewById<TextView>(R.id.tvCantidadCarreras)
        val vacio = vista.findViewById<TextView>(R.id.tvSinCarreras)
        val seleccion = filtros?.carreraElegida?.id
            ?: filtros?.takeIf { it.soloMiCarrera }?.miCarrera?.id

        fun normalizar(texto: String) = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace("\\p{M}+".toRegex(), "")
            .lowercase(Locale.ROOT).trim()

        val catalogo = carreras.map { CarreraDto(it.key, it.value) }
            .sortedBy { normalizar(it.nombre) }
        val visibles = mutableListOf<CarreraDto>()
        val adaptador = object : BaseAdapter() {
            override fun getCount() = visibles.size
            override fun getItem(position: Int) = visibles.getOrNull(position)
            override fun getItemId(position: Int) = getItem(position)?.id ?: -1L
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val fila = convertView ?: layoutInflater.inflate(R.layout.item_materia_filtro, parent, false)
                val carrera = getItem(position)
                fila.findViewById<TextView>(R.id.tvNombreMateria).text = carrera?.nombre.orEmpty()
                fila.findViewById<TextView>(R.id.tvCarreraMateria).isVisible = false
                fila.findViewById<RadioButton>(R.id.rbMateria).isChecked = carrera != null && carrera.id == seleccion
                return fila
            }
        }
        lista.adapter = adaptador
        fun actualizar(texto: String) {
            val consulta = normalizar(texto)
            visibles.clear()
            visibles.addAll(catalogo.filter { normalizar(it.nombre).contains(consulta) })
            cantidad.text = if (visibles.size == 1) "1 carrera encontrada" else "${visibles.size} carreras encontradas"
            vacio.isVisible = visibles.isEmpty()
            lista.isVisible = visibles.isNotEmpty()
            adaptador.notifyDataSetChanged()
            if (visibles.isNotEmpty()) lista.setSelection(0)
        }
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Seleccionar carrera")
            .setView(vista)
            .setNegativeButton(R.string.cancelar_comun, null)
            .create()
        lista.setOnItemClickListener { _, _, posicion, _ ->
            visibles.getOrNull(posicion)?.let {
                viewModel.elegirCarrera(it)
                dialogo.dismiss()
            }
        }
        buscador.doAfterTextChanged { actualizar(it?.toString().orEmpty()) }
        actualizar("")
        dialogo.show()
    }

    // CONSULTAR MATERIAS
    private fun elegirMateria() {

        viewLifecycleOwner.lifecycleScope.launch {

            binding.chipMateria.isEnabled = false

            try {

                val res = viewModel.materiasParaFiltro()

                when {

                    res is Resultado.Exito &&
                            res.dato.isNotEmpty() -> {

                        val carreras = viewModel.carrerasParaFiltro()

                        if (_binding != null) {
                            mostrarDialogoMaterias(
                                res.dato,
                                carreras
                            )
                        }
                    }

                    res is Resultado.Exito -> {
                        aviso(
                            getString(R.string.explorar_sin_materias)
                        )
                    }

                    else -> {
                        aviso(res.mensajeError())
                    }
                }

            } finally {
                _binding?.chipMateria?.isEnabled = true
            }
        }
    }
    // MOSTRAR FILTRO DE MATERIAS
    private fun mostrarDialogoMaterias(
        materias: List<MateriaDto>,
        carreras: Map<Long, String>
    ) {

        val vista = layoutInflater.inflate(
            R.layout.dialog_filtrar_materia,
            null
        )

        val buscador = vista.findViewById<TextInputEditText>(
            R.id.etBuscarMateria
        )

        val lista = vista.findViewById<ListView>(
            R.id.listaMaterias
        )

        val cantidad = vista.findViewById<TextView>(
            R.id.tvCantidadMaterias
        )

        val sinMaterias = vista.findViewById<TextView>(
            R.id.tvSinMaterias
        )

        val materiaSeleccionada = filtros?.materia?.id

        fun normalizar(texto: String): String {

            return Normalizer.normalize(
                texto,
                Normalizer.Form.NFD
            )
                .replace("\\p{M}+".toRegex(), "")
                .lowercase(Locale.ROOT)
                .trim()
        }

        fun nombreCarrera(materia: MateriaDto): String {

            return carreras[materia.carreraId]
                ?: filtros?.miCarrera
                    ?.takeIf { it.id == materia.carreraId }
                    ?.nombre
                ?: ""
        }

        val materiasOrdenadas = materias.sortedWith(
            compareBy<MateriaDto> {
                normalizar(it.nombre.orEmpty())
            }.thenBy {
                normalizar(nombreCarrera(it))
            }
        )

        val visibles = mutableListOf<MateriaDto?>()

        val adaptador = object : BaseAdapter() {

            override fun getCount(): Int =
                visibles.size

            override fun getItem(position: Int): MateriaDto? =
                visibles.getOrNull(position)

            override fun getItemId(position: Int): Long =
                visibles.getOrNull(position)?.id ?: -1L

            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {

                val fila = convertView ?: layoutInflater.inflate(
                    R.layout.item_materia_filtro,
                    parent,
                    false
                )

                val materia = getItem(position)

                val nombre = fila.findViewById<TextView>(
                    R.id.tvNombreMateria
                )

                val carrera = fila.findViewById<TextView>(
                    R.id.tvCarreraMateria
                )

                val radio = fila.findViewById<RadioButton>(
                    R.id.rbMateria
                )

                nombre.text = materia?.nombre
                    ?: getString(R.string.explorar_todas_materias)

                val textoCarrera = materia?.let {
                    nombreCarrera(it)
                }.orEmpty()

                carrera.text = textoCarrera
                carrera.isVisible = textoCarrera.isNotBlank()

                radio.isChecked =
                    materia?.id == materiaSeleccionada

                return fila
            }
        }

        lista.adapter = adaptador

        fun actualizarResultados(texto: String) {

            val consulta = normalizar(texto)

            val resultados = materiasOrdenadas.filter { materia ->

                val nombre = normalizar(
                    materia.nombre.orEmpty()
                )

                val carrera = normalizar(
                    nombreCarrera(materia)
                )

                consulta.isBlank() ||
                        nombre.contains(consulta) ||
                        carrera.contains(consulta)
            }

            visibles.clear()

            if (consulta.isBlank()) {
                visibles.add(null)
            }

            visibles.addAll(resultados)

            cantidad.text = if (resultados.size == 1) {
                "1 materia encontrada"
            } else {
                "${resultados.size} materias encontradas"
            }

            sinMaterias.isVisible = visibles.isEmpty()
            lista.isVisible = visibles.isNotEmpty()

            adaptador.notifyDataSetChanged()

            if (visibles.isNotEmpty()) {
                lista.setSelection(0)
            }
        }

        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.explorar_filtrar_materia)
            .setView(vista)
            .setNegativeButton(R.string.cancelar_comun, null)
            .create()

        lista.setOnItemClickListener { _, _, posicion, _ ->

            viewModel.elegirMateria(
                visibles[posicion]
            )

            dialogo.dismiss()
        }

        buscador.doAfterTextChanged {

            actualizarResultados(
                it?.toString().orEmpty()
            )
        }

        actualizarResultados("")

        dialogo.show()
    }


    // OBSERVAR FILTROS Y RESULTADOS
    private fun observar() {

        viewModel.filtros.observe(viewLifecycleOwner) { f ->

            filtros = f
            sincronizandoFiltros = true

            try {

                // Mostrar limpiar solo cuando sea necesario
                binding.btnLimpiarFiltros.isVisible =
                    f.tieneFiltrosActivos

                // Sincronizar buscador sin alterar espacios al escribir
                if (
                    binding.etBuscar.text.toString().trim() !=
                    f.busqueda
                ) {
                    binding.etBuscar.setText(f.busqueda)

                    binding.etBuscar.setSelection(
                        binding.etBuscar.text.length
                    )
                }

                // Sincronizar carrera
                binding.chipCarrera.isVisible =
                    f.miCarrera != null

                val idCarrera = if (f.carreraElegida != null) {
                    View.NO_ID
                } else if (f.soloMiCarrera) {
                    R.id.chipCarrera
                } else {
                    R.id.chipTodas
                }

                if (
                    binding.grupoCarrera.checkedChipId !=
                    idCarrera
                ) {
                    if (idCarrera == View.NO_ID) binding.grupoCarrera.clearCheck()
                    else binding.grupoCarrera.check(idCarrera)
                }

                binding.chipOtraCarrera.text = f.carreraElegida?.nombre ?: "Carrera"
                binding.chipOtraCarrera.isChecked = f.carreraElegida != null

                // Sincronizar materia
                binding.chipMateria.text =
                    f.materia?.nombre
                        ?: getString(R.string.label_materia)

                binding.chipMateria.isChecked =
                    f.materia != null

                binding.chipMateria.isCloseIconVisible =
                    f.materia != null

                // Sincronizar modalidad
                val idModalidad = when (f.modalidad) {

                    "PRESENCIAL" -> R.id.chipPresencial

                    "VIRTUAL" -> R.id.chipVirtual

                    else -> View.NO_ID
                }

                if (
                    binding.grupoModalidad.checkedChipId !=
                    idModalidad
                ) {
                    if (idModalidad == View.NO_ID) {
                        binding.grupoModalidad.clearCheck()
                    } else {
                        binding.grupoModalidad.check(idModalidad)
                    }
                }

            } finally {
                sincronizandoFiltros = false
            }
        }

        viewModel.estado.observe(viewLifecycleOwner) { estado ->

            binding.progress.isVisible =
                estado is EstadoExplorar.Cargando

            binding.rvTutores.isVisible =
                estado is EstadoExplorar.Exito

            binding.grupoVacio.isVisible =
                estado is EstadoExplorar.Vacio ||
                        estado is EstadoExplorar.Error

            binding.progressMas.isVisible =
                estado is EstadoExplorar.Exito &&
                        estado.cargandoMas

            when (estado) {

                is EstadoExplorar.Cargando -> {
                    binding.tvResumen.text = ""
                }

                is EstadoExplorar.Exito -> {

                    tutorAdapter.submitList(estado.tutores)

                    binding.tvResumen.text =
                        resumen(estado.total)
                }

                is EstadoExplorar.Vacio -> {

                    tutorAdapter.submitList(emptyList())

                    binding.tvResumen.text = resumen(0)

                    binding.ivVacio.setImageResource(
                        R.drawable.magnuspensando1
                    )

                    binding.tvEstado.setText(
                        R.string.explorar_vacio_mensaje
                    )

                    binding.btnReintentar.isVisible = false
                }

                is EstadoExplorar.Error -> {

                    binding.tvResumen.text = ""

                    binding.ivVacio.setImageResource(
                        R.drawable.magnuspensando1
                    )

                    binding.tvEstado.text = estado.mensaje

                    binding.btnReintentar.isVisible = true
                }
            }
        }
    }

    private fun resumen(cantidad: Int): String {

        val donde = filtros?.let {

            if (it.carreraElegida != null) {
                it.carreraElegida.nombre
            } else if (it.soloMiCarrera) {
                it.miCarrera?.nombre
            } else {
                getString(R.string.explorar_todas_carreras)
            }
        }

        val cuantos = resources.getQuantityString(
            R.plurals.explorar_cantidad_tutores,
            cantidad,
            cantidad
        )

        return listOfNotNull(
            donde,
            cuantos
        ).joinToString(" · ")
    }

    private fun aviso(texto: String) {

        Toast.makeText(
            requireContext(),
            texto,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}


package com.example.tutoriamovil2.perfil

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.tutoriamovil2.Administrador.EstadoLista
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.base.BaseFragment
import com.example.tutoriamovil2.base.configurarEncabezado
import com.example.tutoriamovil2.data.mensajeError
import com.example.tutoriamovil2.databinding.FragmentBuzonBinding
import com.example.tutoriamovil2.red.Resultado

/** Buzón de sugerencias y quejas: formulario de envío y lista de "Mis envíos". */
class BuzonFragment : BaseFragment<FragmentBuzonBinding>(FragmentBuzonBinding::inflate) {

    private val modelo: BuzonViewModel by viewModels()
    private lateinit var adapter: SugerenciaAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarEncabezado(binding.encabezado, R.string.buzon_titulo, R.string.buzon_subtitulo, volver = true)
        val args = arguments
        modelo.prepararFormulario(
            args?.getString(ARG_TIPO),
            args?.getLong(ARG_TUTORIA_ID, 0L),
            args?.getString(ARG_TUTORIA_ETIQUETA),
        )
        val esTutor = findNavController().graph.id == R.id.nav_tutor
        modelo.cargarOpciones(esTutor)

        configurarFormulario()
        prepararLista()
        com.example.tutoriamovil2.base.BarraListado.insertarAntesDe(binding.rvEnvios)
            .alCambiar(modelo::filtrar)
        observarEnvio()
    }

    override fun onResume() {
        super.onResume()
        modelo.cargar()
    }

    private fun configurarFormulario() {
        binding.chipQueja.isChecked = modelo.tipo == TIPO_QUEJA
        binding.chipSugerencia.isChecked = modelo.tipo != TIPO_QUEJA
        binding.grupoTipoBuzon.setOnCheckedStateChangeListener { _, ids ->
            modelo.tipo = if (ids.firstOrNull() == R.id.chipQueja) TIPO_QUEJA else TIPO_SUGERENCIA
            ocultarAviso()
        }

        val categorias = categoriasBuzon.map { textoCategoria(requireContext(), it) }
        binding.acCategoriaBuzon.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categorias))
        binding.acCategoriaBuzon.setOnClickListener { binding.acCategoriaBuzon.showDropDown() }
        binding.acCategoriaBuzon.setOnItemClickListener { _, _, posicion, _ ->
            modelo.categoria = categoriasBuzon[posicion]
            binding.tilCategoriaBuzon.error = null
            ocultarAviso()
        }
        mostrarCategoria()

        binding.acTutoriaBuzon.setOnClickListener { binding.acTutoriaBuzon.showDropDown() }
        binding.acTutoriaBuzon.setOnItemClickListener { _, _, posicion, _ ->
            val opciones = modelo.opciones.value.orEmpty()
            modelo.tutoriaId = opciones.getOrNull(posicion - 1)?.id
            mostrarTutoria()
            binding.tilTutoriaBuzon.error = null
        }
        modelo.opciones.observe(viewLifecycleOwner) { opciones ->
            val sinTutoria = getString(R.string.buzon_sin_tutoria)
            binding.acTutoriaBuzon.setAdapter(
                ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, listOf(sinTutoria) + opciones.map { it.etiqueta }),
            )
            mostrarTutoria()
        }

        binding.etAsuntoBuzon.doAfterTextChanged {
            binding.tilAsuntoBuzon.error = null
            ocultarAviso()
        }
        binding.etDescripcionBuzon.doAfterTextChanged {
            binding.tilDescripcionBuzon.error = null
            ocultarAviso()
        }
        binding.btnEnviarBuzon.setOnClickListener { enviar() }
        modelo.enviando.observe(viewLifecycleOwner) { enviando ->
            binding.btnEnviarBuzon.isEnabled = !enviando
            binding.btnEnviarBuzon.setText(if (enviando) R.string.enviando_comun else R.string.buzon_enviar)
            binding.progresoBuzon.isVisible = enviando
        }
    }

    private fun mostrarCategoria() {
        val codigo = modelo.categoria
        binding.acCategoriaBuzon.setText(if (codigo == null) "" else textoCategoria(requireContext(), codigo), false)
    }

    private fun mostrarTutoria() {
        val opcion = modelo.opciones.value.orEmpty().firstOrNull { it.id == modelo.tutoriaId }
        binding.acTutoriaBuzon.setText(opcion?.etiqueta.orEmpty(), false)
    }

    private fun ocultarAviso() {
        binding.tvAvisoBuzon.isVisible = false
    }

    private fun enviar() {
        val asunto = binding.etAsuntoBuzon.text?.toString().orEmpty().trim()
        val descripcion = binding.etDescripcionBuzon.text?.toString().orEmpty().trim()
        var primero: View? = null
        if (modelo.categoria == null) {
            binding.tilCategoriaBuzon.error = getString(R.string.buzon_error_categoria)
            primero = binding.acCategoriaBuzon
        }
        if (asunto.length !in 5..120) {
            binding.tilAsuntoBuzon.error = getString(R.string.buzon_error_asunto)
            primero = primero ?: binding.etAsuntoBuzon
        }
        if (descripcion.length !in 10..2000) {
            binding.tilDescripcionBuzon.error = getString(R.string.buzon_error_descripcion)
            primero = primero ?: binding.etDescripcionBuzon
        }
        if (primero != null) {
            primero.requestFocus()
            return
        }
        ocultarAviso()
        modelo.enviar(asunto, descripcion)
    }

    private fun observarEnvio() {
        modelo.resultado.observe(viewLifecycleOwner) { res ->
            if (res == null) return@observe
            modelo.resultado.value = null
            when (res) {
                is Resultado.Exito -> {
                    binding.etAsuntoBuzon.setText("")
                    binding.etDescripcionBuzon.setText("")
                    mostrarCategoria()
                    mostrarTutoria()
                    Toast.makeText(requireContext(), R.string.buzon_exito, Toast.LENGTH_LONG).show()
                }
                is Resultado.ErrorValidacion -> mostrarErrores(res)
                else -> avisar(res.mensajeError())
            }
        }
    }

    /** Cada error 422 va bajo su campo; `general` (tope de envíos sin responder) y el resto, como aviso. */
    private fun mostrarErrores(res: Resultado.ErrorValidacion) {
        val errores = res.errores
        binding.tilCategoriaBuzon.error = errores["categoria"]?.firstOrNull() ?: errores["tipo"]?.firstOrNull()
        binding.tilTutoriaBuzon.error = errores["tutoria_id"]?.firstOrNull()
        binding.tilAsuntoBuzon.error = errores["asunto"]?.firstOrNull()
        binding.tilDescripcionBuzon.error = errores["descripcion"]?.firstOrNull()
        val deCampo = listOf("categoria", "tipo", "tutoria_id", "asunto", "descripcion").any { errores.containsKey(it) }
        val general = errores["general"]?.firstOrNull()
        if (general != null) avisar(general) else if (!deCampo) avisar(res.mensaje)
    }

    private fun avisar(texto: String) {
        binding.tvAvisoBuzon.text = texto
        binding.tvAvisoBuzon.isVisible = true
    }

    private fun prepararLista() {
        adapter = SugerenciaAdapter()
        binding.rvEnvios.adapter = adapter
        binding.estadoVacio.btnReintentar.setOnClickListener { modelo.cargar(forzarCarga = true) }
        binding.btnMas.setOnClickListener { modelo.cargar(mas = true) }
        modelo.estado.observe(viewLifecycleOwner) { pintar() }
        modelo.hayMas.observe(viewLifecycleOwner) { pintar() }
        modelo.cargando.observe(viewLifecycleOwner) { binding.btnMas.isEnabled = !it }
        modelo.mensaje.observe(viewLifecycleOwner) {
            if (it != null) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                modelo.consumirMensaje()
            }
        }
    }

    /** Estados: cargando, lista, vacío y error con reintento. */
    private fun pintar() {
        val estado = modelo.estado.value ?: return
        binding.progress.isVisible = estado is EstadoLista.Cargando
        binding.rvEnvios.isVisible = estado is EstadoLista.Exito
        binding.estadoVacio.root.isVisible = estado is EstadoLista.Vacio || estado is EstadoLista.Error
        binding.btnMas.isVisible = modelo.hayMas.value == true && estado is EstadoLista.Exito
        when (estado) {
            EstadoLista.Cargando -> Unit
            is EstadoLista.Exito -> adapter.submitList(estado.items)
            EstadoLista.Vacio -> {
                adapter.submitList(emptyList())
                binding.estadoVacio.tvMensaje.setText(R.string.buzon_vacio)
                binding.estadoVacio.btnReintentar.isVisible = false
            }
            is EstadoLista.Error -> {
                binding.estadoVacio.tvMensaje.text = estado.mensaje
                binding.estadoVacio.btnReintentar.isVisible = true
            }
        }
    }

    companion object {
        const val ARG_TIPO = "tipo"
        const val ARG_TUTORIA_ID = "tutoriaId"
        const val ARG_TUTORIA_ETIQUETA = "tutoriaEtiqueta"
    }
}

package com.example.tutoriamovil2.perfil

import android.content.DialogInterface
import android.text.InputFilter
import android.text.InputType
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import com.example.tutoriamovil2.Login.ReglasCuenta
import com.example.tutoriamovil2.R
import com.example.tutoriamovil2.red.dto.CampusDto
import com.example.tutoriamovil2.red.dto.UsuarioDto
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/** Teléfono válido: 8 dígitos; se aceptan guiones o espacios al escribirlo (el API los quita). */
fun telefonoValido(texto: String): Boolean = ReglasCuenta.soloDigitos(texto).length == 8

/**
 * Diálogo para los cambios directos del perfil. Con [conNombre] (admin) también edita el nombre;
 * si no, manda el nombre y la carrera actuales, que el API exige sin cambios.
 * Con [campus] (solo admin) muestra el selector de campus, que es obligatorio.
 * Se queda abierto hasta que el servidor confirma; los errores salen en cada campo.
 * Solo el diálogo observa el resultado: así nadie consume "Guardado" antes de cerrarlo.
 */
fun Fragment.abrirDialogoDatosPerfil(
    modelo: EditarPerfilViewModel,
    usuario: UsuarioDto,
    conNombre: Boolean,
    campus: List<CampusDto>? = null,
    alGuardar: (UsuarioDto) -> Unit,
) {
    val ctx = requireContext()
    val margen = (20 * resources.displayMetrics.density).toInt()

    fun campo(pista: Int, valor: String?, tipo: Int, maximo: Int): Pair<TextInputLayout, TextInputEditText> {
        val caja = TextInputLayout(ctx).apply { hint = getString(pista) + " *" }
        val texto = TextInputEditText(caja.context).apply {
            inputType = tipo
            filters = arrayOf(InputFilter.LengthFilter(maximo))
            setText(valor.orEmpty())
        }
        caja.addView(texto)
        return caja to texto
    }

    val (cajaNombre, nombre) = campo(
        R.string.perfil_campo_nombre, usuario.name,
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, 255,
    )
    val (cajaTelefono, telefono) = campo(R.string.perfil_campo_telefono, usuario.telefono, InputType.TYPE_CLASS_PHONE, 9)
    // Selector de campus; arranca con el campus actual si sigue activo.
    var campusElegido = campus?.firstOrNull { it.id == usuario.campus?.id }
    val cajaCampus = TextInputLayout(
        ctx, null, com.google.android.material.R.attr.textInputOutlinedExposedDropdownMenuStyle,
    ).apply { hint = getString(R.string.perfil_campo_campus) + " *" }
    val listaCampus = MaterialAutoCompleteTextView(cajaCampus.context).apply {
        inputType = InputType.TYPE_NULL
        setSimpleItems(campus.orEmpty().map { it.nombre }.toTypedArray())
        setText(campusElegido?.nombre.orEmpty(), false)
        setOnItemClickListener { _, _, posicion, _ ->
            campusElegido = campus?.getOrNull(posicion)
            cajaCampus.error = null
        }
    }
    cajaCampus.addView(listaCampus)
    val contenedor = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(margen, margen / 2, margen, 0)
        addView(android.widget.TextView(ctx).apply { setText(R.string.campos_obligatorios) })
        if (conNombre) addView(cajaNombre)
        addView(cajaTelefono)
        if (campus != null) addView(cajaCampus)
    }

    modelo.datosVistos()
    val dialogo = MaterialAlertDialogBuilder(ctx)
        .setTitle(if (conNombre) R.string.perfil_editar_datos else R.string.perfil_editar_telefono)
        .setView(contenedor)
        .setNegativeButton(R.string.gestion_cancelar, null)
        .setPositiveButton(R.string.catalogo_guardar, null)
        .show()
    val guardar = dialogo.getButton(DialogInterface.BUTTON_POSITIVE)
    val cancelar = dialogo.getButton(DialogInterface.BUTTON_NEGATIVE)

    val observador = Observer<EstadoDatos> { estado ->
        // Mientras guarda no se puede cerrar: si no, el resultado se perdería.
        val guardando = estado is EstadoDatos.Guardando
        guardar.isEnabled = !guardando
        cancelar.isEnabled = !guardando
        dialogo.setCancelable(!guardando)
        guardar.text = getString(if (estado is EstadoDatos.Guardando) R.string.perfil_guardando else R.string.catalogo_guardar)
        when (estado) {
            is EstadoDatos.Guardado -> {
                dialogo.dismiss()
                alGuardar(estado.usuario)
            }
            is EstadoDatos.Error -> {
                cajaNombre.error = estado.errores["name"]?.firstOrNull()
                cajaCampus.error = estado.errores["campus_id"]?.firstOrNull()
                cajaTelefono.error = estado.errores["telefono"]?.firstOrNull()
                    ?: estado.mensaje.takeIf { cajaNombre.error == null && cajaCampus.error == null }
            }
            else -> Unit
        }
    }
    modelo.estadoDatos.observe(viewLifecycleOwner, observador)
    dialogo.setOnDismissListener {
        modelo.estadoDatos.removeObserver(observador)
        modelo.datosVistos()
    }

    guardar.setOnClickListener {
        cajaNombre.error = if (conNombre && nombre.text.isNullOrBlank()) getString(R.string.perfil_nombre_obligatorio) else null
        cajaTelefono.error = if (telefonoValido(telefono.text.toString())) null else getString(R.string.auth_telefono_invalido)
        cajaCampus.error = if (campus != null && campusElegido == null) getString(R.string.perfil_campus_obligatorio) else null
        if (cajaNombre.error != null || cajaTelefono.error != null || cajaCampus.error != null) return@setOnClickListener
        modelo.guardarDatos(
            nombre = if (conNombre) nombre.text.toString() else usuario.name,
            telefono = ReglasCuenta.soloDigitos(telefono.text.toString()),
            carreraId = if (conNombre) null else usuario.carreraId,
            campusId = if (campus != null) campusElegido?.id else null,
        )
    }
}

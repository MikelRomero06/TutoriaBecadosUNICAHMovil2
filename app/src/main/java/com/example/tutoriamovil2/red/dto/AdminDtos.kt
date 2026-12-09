package com.example.tutoriamovil2.red.dto

import com.google.gson.annotations.SerializedName

/** Contadores de `GET admin/resumen`. */
data class AdminContadoresDto(
    @SerializedName("tutorias_hoy") val tutoriasHoy: Int = 0,
    @SerializedName("no_realizadas_sin_revisar") val noRealizadasSinRevisar: Int = 0,
    @SerializedName("eventos_sin_revisar") val eventosSinRevisar: Int = 0,
    @SerializedName("postulaciones_pendientes") val postulacionesPendientes: Int = 0,
    @SerializedName("fotos_pendientes") val fotosPendientes: Int = 0,
    @SerializedName("aprobaciones_pendientes") val aprobacionesPendientes: Int = 0,
    @SerializedName("sugerencias_sin_responder") val sugerenciasSinResponder: Int = 0,
    @SerializedName("estudiantes_registrados") val estudiantesRegistrados: Int = 0,
    @SerializedName("tutores_registrados") val tutoresRegistrados: Int = 0,
)

/** `GET admin/resumen`: fecha, contadores y las tutorías de hoy (mismo formato que `TutoriaDto`). */
data class AdminResumenDto(
    val fecha: String? = null,
    val contadores: AdminContadoresDto = AdminContadoresDto(),
    @SerializedName("tutorias_hoy") val tutoriasHoy: List<TutoriaDto> = emptyList(),
    val graficas: AdminGraficasDto? = null,
)

/** Cantidad por nombre (estado, materia, carrera) de las gráficas del resumen. */
data class PuntoNombreDto(val nombre: String? = null, val total: Int = 0)

/** Cantidad por semana (`semana` llega como "dd/MM"). */
data class PuntoSemanaDto(val semana: String? = null, val total: Int = 0)

/** `graficas` de `admin/resumen` y `admin/programa`. */
data class AdminGraficasDto(
    val estados: List<PuntoNombreDto> = emptyList(),
    val semanales: List<PuntoSemanaDto> = emptyList(),
    val materias: List<PuntoNombreDto> = emptyList(),
    val carreras: List<PuntoNombreDto> = emptyList(),
    val facultades: List<String> = emptyList(),
)

data class AdminResumenRespuesta(val data: AdminResumenDto)

data class UsuarioAdminDto(
    val id: Long,
    val name: String,
    val email: String,
    @SerializedName("foto_url") val fotoUrl: String? = null,
    val carrera: CarreraUsuarioAdminDto? = null,
    val materias: List<MateriaUsuarioAdminDto> = emptyList(),
    @SerializedName("tutorias_completadas") val tutoriasCompletadas: Int? = null,
)

data class CarreraUsuarioAdminDto(val id: Long, val codigo: String?, val nombre: String)
data class MateriaUsuarioAdminDto(val id: Long, val codigo: String?, val nombre: String)
data class TutorPorClaseDto(val materia: MateriaUsuarioAdminDto, val completadas: Int)
data class TutorCompletadasDto(
    @SerializedName("tutor_id") val tutorId: Long,
    val completadas: Int,
    val horas: Int,
    @SerializedName("ultima_completada") val ultimaCompletada: String?,
    @SerializedName("por_clase") val porClase: List<TutorPorClaseDto> = emptyList(),
    @SerializedName("por_mes") val porMes: List<TutorMesDto> = emptyList(),
    @SerializedName("por_estado") val porEstado: List<PuntoNombreDto> = emptyList(),
    @SerializedName("por_resultado") val porResultado: List<PuntoNombreDto> = emptyList(),
)
/** Completadas de un mes (`mes` llega como "2026-07"). */
data class TutorMesDto(val mes: String? = null, val total: Int = 0)

data class ListaUsuariosAdminRespuesta(val data: List<UsuarioAdminDto>, val meta: MetaPaginacion?)
data class UsuarioCompletadasRespuesta(val data: TutorCompletadasDto)

data class ConsultaUsuariosAdmin(val tipo: String, val buscar: String? = null, val pagina: Int = 1) {
    fun query(): Map<String, String> = buildMap {
        put("tipo", tipo)
        buscar?.trim()?.takeIf(String::isNotEmpty)?.let { put("buscar", it) }
        put("page", pagina.coerceAtLeast(1).toString())
    }
}

/** Postulación a tutor pendiente de revisión (`GET admin/postulaciones`). El postulante viene en `postulante`. */
data class PostulacionDto(
    val id: Long,
    val postulante: EstudianteResumenDto?,
    val materias: List<MateriaDto>?,
    val bio: String? = null,
)

data class ListaPostulacionesRespuesta(val data: List<PostulacionDto>, val meta: MetaPaginacion? = null)

/** Cambio de foto de perfil pendiente de revisión (`GET admin/fotos`). */
data class UsuarioFotoDto(
    val id: Long,
    val name: String?,
    val email: String?,
    @SerializedName("foto_actual_url") val fotoActualUrl: String?,
)

data class CambioFotoDto(
    val id: Long,
    val usuario: UsuarioFotoDto?,
    @SerializedName("foto_nueva_url") val fotoNuevaUrl: String?,
) {
    val fotoAnteriorUrl: String? get() = usuario?.fotoActualUrl
}

data class CambioFotoRespuesta(val data: CambioFotoDto)

data class ListaCambiosFotoRespuesta(val data: List<CambioFotoDto>, val meta: MetaPaginacion?)

/** Rechazo de una postulación (motivo obligatorio) o de una foto (motivo obligatorio). */
data class RechazoPeticion(val motivo: String?)

/** Persona mínima que devuelven los reportes y la bitácora (`id` y `name`). */
data class PersonaResumenDto(
    val id: Long,
    val name: String?,
    val rol: String? = null,
)

/** `GET admin/no-realizadas` (paginado). `tipo`: CANCELADA_TUTOR, CANCELADA_ESTUDIANTE, NO_ASISTIO_ESTUDIANTE, NO_ASISTIO_TUTOR o SIN_CONFIRMAR. */
data class NoRealizadaDto(
    val id: Long,
    val tipo: String?,
    @SerializedName("categoria_motivo") val categoriaMotivo: String?,
    @SerializedName("motivo_para_admin") val motivoParaAdmin: String?,
    @SerializedName("motivo_para_contraparte") val motivoParaContraparte: String?,
    @SerializedName("reportado_por") val reportadoPor: PersonaResumenDto?,
    val revisado: Boolean = false,
    @SerializedName("revisado_at") val revisadoAt: String? = null,
    val tutoria: TutoriaDto?,
    @SerializedName("created_at") val creadaEn: String?,
)

data class NoRealizadaRespuesta(val data: NoRealizadaDto)

data class ListaNoRealizadasRespuesta(
    val data: List<NoRealizadaDto>,
    val meta: MetaPaginacion?,
)

/** `GET admin/bitacora` (paginado). `actor` es null si lo generó el sistema. */
data class BitacoraDto(
    val id: Long,
    @SerializedName("tipo_evento") val tipoEvento: String?,
    val entidad: String?,
    @SerializedName("entidad_id") val entidadId: Long?,
    val detalle: String?,
    val actor: PersonaResumenDto?,
    @SerializedName("requiere_atencion") val requiereAtencion: Boolean = false,
    val revisado: Boolean = false,
    @SerializedName("revisado_at") val revisadoAt: String? = null,
    @SerializedName("created_at") val creadaEn: String?,
)

data class ListaBitacoraRespuesta(
    val data: List<BitacoraDto>,
    val meta: MetaPaginacion?,
)

/** `POST admin/citaciones`. `fecha_cita` es opcional y debe ser futura (`Y-m-d H:i:s`). */
data class CitacionPeticion(
    @SerializedName("user_id") val userId: Long,
    val mensaje: String,
    @SerializedName("fecha_cita") val fechaCita: String? = null,
    @SerializedName("tutoria_id") val tutoriaId: Long? = null,
    @SerializedName("bitacora_id") val bitacoraId: Long? = null,
)

/** Respuesta 201 de `POST admin/citaciones`. */
data class CitacionCreadaDto(
    val id: Long,
    val mensaje: String?,
    @SerializedName("fecha_cita") val fechaCita: String?,
    @SerializedName("tutoria_id") val tutoriaId: Long?,
    @SerializedName("bitacora_id") val bitacoraId: Long?,
    val citado: PersonaResumenDto?,
    val enterado: Boolean = false,
)

data class CitacionCreadaRespuesta(val data: CitacionCreadaDto)


data class ProgramaTotalesDto(val estudiantes: Int = 0, val tutores: Int = 0)
data class ProgramaCampusDto(val id: Long, val nombre: String, val estudiantes: Int, val tutores: Int)
data class ProgramaContadoresDto(
    val totales: ProgramaTotalesDto,
    @SerializedName("becados_por_campus") val porCampus: List<ProgramaCampusDto>,
    val graficas: AdminGraficasDto? = null,
)
data class ProgramaContadoresRespuesta(val data: ProgramaContadoresDto)

/** Campus completo de `admin/campus` (solo admin principal). */
data class CampusAdminDto(
    val id: Long,
    val nombre: String,
    val ciudad: String? = null,
    val direccion: String? = null,
    val telefono: String? = null,
    val activo: Boolean = true,
    @SerializedName("usuarios_activos") val usuariosActivos: Int? = null,
)
data class ListaCampusAdminRespuesta(val data: List<CampusAdminDto> = emptyList())
data class CampusAdminRespuesta(val data: CampusAdminDto)

/** Cuerpo de `POST admin/campus` y `PUT admin/campus/{id}`. */
data class CampusPeticion(
    val nombre: String,
    val ciudad: String,
    val direccion: String,
    val telefono: String? = null,
    val activo: Boolean = true,
)

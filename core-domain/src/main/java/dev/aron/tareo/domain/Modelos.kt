package dev.aron.tareo.domain

import java.time.LocalDate
import java.time.LocalDateTime

enum class TipoDocumento(val etiqueta: String) {
    DNI("DNI"),
    CARNET_EXTRANJERIA("Carné de extranjería"),
}

/** Quita espacios y pasa a mayúsculas. [tipo] queda en la firma por si se agregan reglas por tipo. */
@Suppress("UNUSED_PARAMETER")
fun normalizarDocumento(tipo: TipoDocumento, numero: String): String = numero.trim().uppercase()

sealed interface ResultadoRegistro {
    data class Ok(val id: Long) : ResultadoRegistro
    data object DocumentoDuplicado : ResultadoRegistro
}

enum class Rango { AYUDANTE, OFICIAL, OPERARIO, CAPATAZ }

object Especialidades {
    val TODAS = listOf(
        "Obras civiles",
        "Instalaciones eléctricas",
        "Instalaciones sanitarias",
        "Drywall",
        "Pintura",
        "Carpintería",
        "Estructuras metálicas",
        "Instalaciones de aire acondicionado y ventilación",
        "Instalaciones de agua contra incendios",
        "Comunicaciones y data",
        "Otras especialidades",
    )
}

enum class EstadoRegistro(val etiqueta: String) {
    CONFIRMADO("Registro completo"),
    PROVISIONAL("Registro provisional — pendiente de completar"),
}

enum class Movimiento { INGRESO, SALIDA }

data class Trabajador(
    val id: Long = 0,
    val codigo: String,
    val apellidos: String,
    val nombres: String,
    val tipoDocumento: TipoDocumento,
    val numeroDocumento: String,
    val celular: String,
    val celularWhatsapp: Boolean,
    val correo: String,
    val especialidad: String,
    val rango: Rango?,
    val estado: EstadoRegistro,
)

data class Asistencia(
    val id: Long = 0,
    val trabajadorId: Long,
    val obra: String,
    val fechaIngreso: LocalDate,
    val ingresoReal: LocalDateTime,
    val salidaReal: LocalDateTime? = null,
    val evidenciaIngreso: String? = null,
    val evidenciaSalida: String? = null,
    /** Null mientras el turno siga abierto. */
    val computo: Computo? = null,
)

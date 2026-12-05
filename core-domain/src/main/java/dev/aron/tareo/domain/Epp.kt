package dev.aron.tareo.domain

enum class ElementoEpp { CASCO, MANGA_LARGA, CALZADO }

enum class EstadoEpp(val etiqueta: String) {
    DETECTADO("Detectado"),
    /** Solo indica que la detección no vio el elemento: NO es un incumplimiento. */
    NO_DETECTADO("No detectado"),
    PENDIENTE_MANUAL("Pendiente de verificación manual"),
    INCUMPLIMIENTO_CONFIRMADO("Incumplimiento confirmado"),
}

data class VerificacionEpp(
    val asistenciaId: Long,
    val elemento: ElementoEpp,
    val estado: EstadoEpp,
    val nota: String? = null,
)

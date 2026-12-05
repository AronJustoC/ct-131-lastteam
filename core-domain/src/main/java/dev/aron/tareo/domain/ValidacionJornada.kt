package dev.aron.tareo.domain

import java.time.Duration
import java.time.LocalTime
import java.util.Locale

/**
 * Reglas puras (JVM, sin Android) para validar la configuración de jornada.
 * El objetivo del issue es que cada modalidad sume exactamente 48 h semanales.
 */
object ValidacionJornada {

    const val HORAS_SEMANALES_OBJETIVO = 48.0
    private const val MINUTOS_POR_DIA = 24L * 60L
    private const val MINUTOS_SEMANALES_OBJETIVO = 48L * 60L

    /** Un tramo de la semana: cuántos días se repite una jornada. */
    data class BloqueSemanal(val jornada: Jornada, val dias: Int)

    /** Resultado de una validación: válido, total calculado y mensaje (null si es válido). */
    data class Resultado(
        val valido: Boolean,
        val minutosSemanales: Long,
        val horasSemanales: Double,
        val mensaje: String?,
    )

    /** Minutos efectivos de una jornada (descuenta refrigerio y soporta cruzar medianoche). */
    fun minutosEfectivos(jornada: Jornada): Long {
        var bruto = Duration.between(jornada.inicio, jornada.fin).toMinutes()
        if (bruto <= 0L) bruto += MINUTOS_POR_DIA
        return (bruto - minutosRefrigerio(jornada)).coerceAtLeast(0L)
    }

    private fun minutosRefrigerio(jornada: Jornada): Long {
        val ini = jornada.refrigerioInicio ?: return 0L
        val fin = jornada.refrigerioFin ?: return 0L
        var min = Duration.between(ini, fin).toMinutes()
        if (min <= 0L) min += MINUTOS_POR_DIA
        return min
    }

    /** Valida una semana compuesta por uno o más bloques (p. ej. lun–vie + sábado). */
    fun validarSemana(vararg bloques: BloqueSemanal): Resultado =
        validarSemana(bloques.toList())

    fun validarSemana(bloques: List<BloqueSemanal>): Resultado {
        if (bloques.isEmpty()) {
            return Resultado(false, 0L, 0.0, "Configura al menos un día de jornada")
        }
        if (bloques.any { it.dias <= 0 }) {
            return Resultado(false, 0L, 0.0, "Los días de la semana deben ser mayores que cero")
        }
        if (bloques.any { minutosEfectivos(it.jornada) <= 0L }) {
            return Resultado(false, 0L, 0.0, "La jornada no tiene horas efectivas")
        }
        val total = bloques.sumOf { minutosEfectivos(it.jornada) * it.dias }
        return resultado(total)
    }

    /** Valida una jornada única repetida [diasSemana] días (p. ej. nocturna 8 h × 6). */
    fun validar(jornada: Jornada, diasSemana: Int): Resultado =
        validarSemana(BloqueSemanal(jornada, diasSemana))

    /**
     * Valida una configuración capturada en formulario, donde los campos pueden venir vacíos (null).
     * La tolerancia no altera el total semanal: solo afecta el cómputo de asistencias.
     */
    fun validarConfiguracion(
        inicio: LocalTime?,
        fin: LocalTime?,
        diasSemana: Int?,
        refrigerioInicio: LocalTime? = null,
        refrigerioFin: LocalTime? = null,
        toleranciaMin: Long? = null,
    ): Resultado {
        if (inicio == null || fin == null) {
            return Resultado(false, 0L, 0.0, "Configura la hora de inicio y fin de la jornada")
        }
        if (toleranciaMin != null && toleranciaMin < 0L) {
            return Resultado(false, 0L, 0.0, "La tolerancia no puede ser negativa")
        }
        if (diasSemana == null || diasSemana <= 0) {
            return Resultado(false, 0L, 0.0, "Selecciona al menos un día de la semana")
        }
        val jornada = Jornada(
            nombre = "Configurada",
            inicio = inicio,
            fin = fin,
            refrigerioInicio = refrigerioInicio,
            refrigerioFin = refrigerioFin,
            toleranciaMin = toleranciaMin ?: 5L,
        )
        return validar(jornada, diasSemana)
    }

    private fun resultado(totalMinutos: Long): Resultado {
        val horas = totalMinutos / 60.0
        return if (totalMinutos == MINUTOS_SEMANALES_OBJETIVO) {
            Resultado(true, totalMinutos, horas, null)
        } else {
            val texto = String.format(Locale.US, "%.1f", horas)
            Resultado(
                false,
                totalMinutos,
                horas,
                "El total semanal debe ser 48.0 h (actual: $texto h)",
            )
        }
    }
}

package dev.aron.tareo.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Resumen de un trabajador en una semana (lunes a sábado). Los minutos se convierten a decimal solo al final. */
data class FilaConsolidado(
    val trabajador: Trabajador,
    /** Minutos ordinarios por día (6 posiciones, lunes primero). Null = sin turno cerrado ese día. */
    val ordinariosPorDia: List<Long?>,
    val diasTrabajados: Int,
    val ordinariosMin: Long,
    val extraMin: Long,
    val tardanzaMin: Long,
) {
    val ordinariosDecimal: BigDecimal get() = decimal(ordinariosMin)
    val extraDecimal: BigDecimal get() = decimal(extraMin)
    fun decimalDia(i: Int): BigDecimal? = ordinariosPorDia[i]?.let(::decimal)
}

object ConsolidadoSemanal {

    fun lunesDe(fecha: LocalDate): LocalDate = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** El domingo queda fuera del consolidado. Turnos abiertos (sin cómputo) no cuentan: no tienen dato, no se inventan. */
    fun agregar(
        lunes: LocalDate,
        datos: List<Pair<Trabajador, List<Asistencia>>>,
    ): List<FilaConsolidado> = datos.map { (t, asistencias) ->
        val cerradas = asistencias.filter { it.computo != null && !it.fechaIngreso.isBefore(lunes) && it.fechaIngreso < lunes.plusDays(6) }
        val porDia = MutableList<Long?>(6) { null }
        cerradas.forEach { a ->
            val i = a.fechaIngreso.dayOfWeek.value - 1
            porDia[i] = (porDia[i] ?: 0L) + a.computo!!.ordinariosMin
        }
        FilaConsolidado(
            trabajador = t,
            ordinariosPorDia = porDia,
            diasTrabajados = porDia.count { it != null },
            ordinariosMin = cerradas.sumOf { it.computo!!.ordinariosMin },
            extraMin = cerradas.sumOf { it.computo!!.extraMin + it.computo!!.horasExtraMin },
            tardanzaMin = cerradas.sumOf { it.computo!!.tardanzaMin },
        )
    }
}

private fun decimal(min: Long): BigDecimal = BigDecimal.valueOf(min).divide(BigDecimal(60), 2, RoundingMode.HALF_UP)

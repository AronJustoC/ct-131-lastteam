package dev.aron.tareo.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Jornada programada para una fecha de ingreso. Puede cruzar medianoche (nocturna). */
data class Jornada(
    val nombre: String,
    val inicio: LocalTime,
    val fin: LocalTime,
    /** Refrigerio no computable. Null = sin refrigerio. */
    val refrigerioInicio: LocalTime? = null,
    val refrigerioFin: LocalTime? = null,
    val toleranciaMin: Long = 5,
) {
    companion object {
        val DIURNA = Jornada(
            nombre = "Diurna",
            inicio = LocalTime.of(7, 30),
            fin = LocalTime.of(17, 0),
            refrigerioInicio = LocalTime.of(12, 0),
            refrigerioFin = LocalTime.of(13, 0),
        )
        val NOCTURNA_B = Jornada(
            nombre = "Nocturna B",
            inicio = LocalTime.of(23, 0),
            fin = LocalTime.of(7, 0),
        )

        fun porNombre(nombre: String): Jornada = if (nombre == NOCTURNA_B.nombre) NOCTURNA_B else DIURNA
    }
}

data class AjusteJornada(
    val tipo: TipoExcepcion,
    val minutos: Int?,
    val hora: LocalTime?,
)

/** Resultado del cómputo de un turno. La hora real nunca se modifica: solo se calcula el cómputo. */
data class Computo(
    val programadoIngreso: LocalDateTime,
    val programadoSalida: LocalDateTime,
    val computableIngreso: LocalDateTime,
    val computableSalida: LocalDateTime,
    val tardanzaMin: Long,
    val refrigerioMin: Long,
    val ordinariosMin: Long,
    val extraMin: Long = 0,
    /** Minutos de salida real por encima de la salida programada, fuera de tolerancia. */
    val horasExtraMin: Long = 0,
) {
    /** Horas decimales a dos decimales: 7 h 48 min = 7.80 (nunca 7.48). */
    val horasDecimal: BigDecimal
        get() = horas(ordinariosMin)

    /** Extra total: ajustes declarados más salida real posterior a la programada. */
    val horasExtraDecimal: BigDecimal get() = horas(extraMin + horasExtraMin)
    val horasTotalDecimal: BigDecimal get() = horas(ordinariosMin + extraMin + horasExtraMin)

    private fun horas(minutos: Long) = BigDecimal.valueOf(minutos).divide(BigDecimal(60), 2, RoundingMode.HALF_UP)
}

object Calculo {

    /** Día de inicio programado más cercano al ingreso real (hoy o ayer): cubre ingresos tras medianoche. */
    fun fechaJornadaPara(jornada: Jornada, ingresoReal: LocalDateTime): LocalDate {
        val hoy = ingresoReal.toLocalDate()
        val ayer = hoy.minusDays(1)
        fun distancia(f: LocalDate) = Duration.between(LocalDateTime.of(f, jornada.inicio), ingresoReal).abs()
        return if (distancia(ayer) < distancia(hoy)) ayer else hoy
    }

    /**
     * Calcula el cómputo de un turno.
     * - Ingreso dentro de la tolerancia (incluido temprano): se computa desde la hora programada.
     * - Ingreso tarde fuera de tolerancia: se computa desde la hora real; la diferencia es tardanza.
     * - Salida dentro de la tolerancia antes del fin, o después del fin: se computa hasta la hora programada.
     * - Salida antes del fin fuera de tolerancia: se computa hasta la hora real.
     * Los ajustes de la jornada se aplican al cómputo tras su confirmación.
     */
    fun calcular(
        jornada: Jornada,
        fechaIngreso: LocalDate,
        ingresoReal: LocalDateTime,
        salidaReal: LocalDateTime,
        ajustes: List<AjusteJornada> = emptyList(),
    ): Computo {
        val progIngreso = LocalDateTime.of(fechaIngreso, jornada.inicio)
        val progSalida = if (jornada.fin.isBefore(jornada.inicio)) {
            LocalDateTime.of(fechaIngreso.plusDays(1), jornada.fin)
        } else {
            LocalDateTime.of(fechaIngreso, jornada.fin)
        }
        val tol = Duration.ofMinutes(jornada.toleranciaMin)

        val computableIngreso = if (ingresoReal <= progIngreso + tol) progIngreso else ingresoReal
        val tardanza = if (ingresoReal > progIngreso + tol) Duration.between(progIngreso, ingresoReal).toMinutes() else 0L

        val salidaSinAjuste = if (salidaReal >= progSalida - tol) progSalida else salidaReal
        val ajustesPorTipo = ajustes.associateBy { it.tipo }
        val retiro = ajustesPorTipo[TipoExcepcion.RETIRO]?.hora?.let { hora ->
            val dia = if (jornada.fin < jornada.inicio && hora < jornada.inicio) fechaIngreso.plusDays(1) else fechaIngreso
            dia.atTime(hora)
        }
        val computableSalida = if (retiro == null) salidaSinAjuste else minOf(salidaSinAjuste, retiro)
        val bruto = Duration.between(computableIngreso, computableSalida).toMinutes().coerceAtLeast(0L)
        val refrigerioProgramado = refrigerioEnTurno(jornada, fechaIngreso, computableIngreso, computableSalida)
        val refrigerio = (ajustesPorTipo[TipoExcepcion.REFRIGERIO]?.minutos?.toLong() ?: refrigerioProgramado)
            .coerceIn(0L, bruto)
        val ausencia = ajustesPorTipo[TipoExcepcion.AUSENCIA_PARCIAL]?.minutos?.toLong() ?: 0L
        val ordinarios = (bruto - refrigerio - ausencia.coerceAtLeast(0L)).coerceAtLeast(0L)
        val extra = ajustesPorTipo[TipoExcepcion.HORAS_EXTRA]?.minutos?.toLong()?.coerceAtLeast(0L) ?: 0L
        val excesoSalida = Duration.between(progSalida, salidaReal).toMinutes()
        // Si hay ajuste HORAS_EXTRA declarado, manda: no sumar la salida tardía encima (doble conteo).
        val horasExtra = if (extra == 0L && excesoSalida > tol.toMinutes()) excesoSalida else 0L

        return Computo(
            progIngreso, progSalida, computableIngreso, computableSalida, tardanza, refrigerio, ordinarios, extra,
            horasExtra,
        )
    }

    /** Minutos de refrigerio que caen dentro del turno computado. */
    private fun refrigerioEnTurno(
        jornada: Jornada,
        fecha: LocalDate,
        desde: LocalDateTime,
        hasta: LocalDateTime,
    ): Long {
        val ini = jornada.refrigerioInicio ?: return 0L
        val fin = jornada.refrigerioFin ?: return 0L
        val rIni = LocalDateTime.of(fecha, ini)
        var rFin = LocalDateTime.of(fecha, fin)
        if (rFin.isBefore(rIni)) rFin = rFin.plusDays(1)
        val inicioSolape = if (desde > rIni) desde else rIni
        val finSolape = if (hasta < rFin) hasta else rFin
        return Duration.between(inicioSolape, finSolape).toMinutes().coerceAtLeast(0L)
    }
}

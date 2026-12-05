package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

class CalculoTest {

    private val fecha = LocalDate.of(2026, 12, 5)

    /** Caso de la spec: ingreso 05/12 23:12, salida 06/12 07:00, nocturna B. */
    @Test
    fun nocturnaConTardanzaDe12Minutos_daSiete80Horas() {
        val c = Calculo.calcular(
            Jornada.NOCTURNA_B,
            fecha,
            LocalDateTime.of(2026, 12, 5, 23, 12),
            LocalDateTime.of(2026, 12, 6, 7, 0),
        )
        assertEquals(12L, c.tardanzaMin)
        assertEquals(0L, c.refrigerioMin)
        assertEquals(468L, c.ordinariosMin)
        assertEquals(BigDecimal("7.80"), c.horasDecimal)
    }

    /** Ingreso 07:34 dentro de tolerancia: computa desde 07:30; salida 17:00; refrigerio 60 min. */
    @Test
    fun diurnaDentroDeTolerancia_computaDesdeProgramado_yDescuentaRefrigerio() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            LocalDateTime.of(2026, 12, 5, 7, 34),
            LocalDateTime.of(2026, 12, 5, 17, 0),
        )
        assertEquals(0L, c.tardanzaMin)
        assertEquals(LocalDateTime.of(2026, 12, 5, 7, 30), c.computableIngreso)
        assertEquals(60L, c.refrigerioMin)
        assertEquals(510L, c.ordinariosMin)
        assertEquals(BigDecimal("8.50"), c.horasDecimal)
    }

    @Test
    fun ingresoTemprano_noSePagaAntesDeLaJornada() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            LocalDateTime.of(2026, 12, 5, 7, 0),
            LocalDateTime.of(2026, 12, 5, 17, 0),
        )
        assertEquals(LocalDateTime.of(2026, 12, 5, 7, 30), c.computableIngreso)
        assertEquals(510L, c.ordinariosMin)
    }

    @Test
    fun salidaAntesDelFinFueraDeTolerancia_computaHastaLaSalidaReal() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            LocalDateTime.of(2026, 12, 5, 7, 30),
            LocalDateTime.of(2026, 12, 5, 15, 0),
        )
        assertEquals(LocalDateTime.of(2026, 12, 5, 15, 0), c.computableSalida)
        assertEquals(390L, c.ordinariosMin) // 7 h 30 min - 60 min de refrigerio
    }

    @Test
    fun saliendoDespuesDelFin_computaHastaElFinProgramado() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            LocalDateTime.of(2026, 12, 5, 7, 30),
            LocalDateTime.of(2026, 12, 5, 19, 0),
        )
        assertEquals(LocalDateTime.of(2026, 12, 5, 17, 0), c.computableSalida)
        assertEquals(510L, c.ordinariosMin)
    }

    @Test
    fun acumuladoSemanalSumaHorasPrevias() {
        val hoy = Calculo.calcular(
            Jornada.NOCTURNA_B,
            fecha,
            LocalDateTime.of(2026, 12, 5, 23, 12),
            LocalDateTime.of(2026, 12, 6, 7, 0),
        ).horasDecimal
        assertEquals(BigDecimal("37.80"), BigDecimal("30.00").add(hoy))
    }

    @Test
    fun nocturnaConIngresoTrasMedianoche_usaFechaDeInicioDeJornada() {
        val ingreso = LocalDateTime.of(2026, 12, 6, 0, 20)
        val f = Calculo.fechaJornadaPara(Jornada.NOCTURNA_B, ingreso)
        assertEquals(LocalDate.of(2026, 12, 5), f)
        val c = Calculo.calcular(Jornada.NOCTURNA_B, f, ingreso, LocalDateTime.of(2026, 12, 6, 7, 0))
        assertEquals(80L, c.tardanzaMin) // programado 23:00 del 05/12, ingreso 00:20: 80 min
        assertEquals(400L, c.ordinariosMin)
    }

    @Test
    fun nocturnaConIngresoAntesDeMedianoche_mantieneElDia() {
        val f = Calculo.fechaJornadaPara(Jornada.NOCTURNA_B, LocalDateTime.of(2026, 12, 5, 23, 12))
        assertEquals(LocalDate.of(2026, 12, 5), f)
    }
}

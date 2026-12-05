package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

class CalculoBordesTest {

    private val fecha = LocalDate.of(2026, 12, 5)

    private fun diurna(ingreso: LocalDateTime, salida: LocalDateTime) =
        Calculo.calcular(Jornada.DIURNA, fecha, ingreso, salida)

    private fun dt(h: Int, m: Int) = LocalDateTime.of(fecha, java.time.LocalTime.of(h, m))

    // --- Tolerancia al ingreso: límite +5 y un minuto después ---

    @Test
    fun ingresoExactoEnElLimiteDeTolerancia_noEsTardanza() {
        val c = diurna(dt(7, 35), dt(17, 0))
        assertEquals(0L, c.tardanzaMin)
        assertEquals(dt(7, 30), c.computableIngreso)
        assertEquals(510L, c.ordinariosMin)
    }

    @Test
    fun ingresoUnMinutoDespuesDelLimite_esTardanza() {
        val c = diurna(dt(7, 36), dt(17, 0))
        assertEquals(6L, c.tardanzaMin)
        assertEquals(dt(7, 36), c.computableIngreso)
        assertEquals(504L, c.ordinariosMin) // 7:36-17:00 = 564 - 60
    }

    @Test
    fun ingresoJustoEnLaHoraProgramada_esToleradoSinTardanza() {
        val c = diurna(dt(7, 30), dt(17, 0))
        assertEquals(0L, c.tardanzaMin)
        assertEquals(dt(7, 30), c.computableIngreso)
    }

    // --- Tolerancia a la salida: límite -5 y un minuto después ---

    @Test
    fun salidaExactaEnElLimiteDeTolerancia_computaHastaElFin() {
        val c = diurna(dt(7, 30), dt(16, 55))
        assertEquals(dt(17, 0), c.computableSalida)
        assertEquals(510L, c.ordinariosMin)
    }

    @Test
    fun salidaUnMinutoDespuesDelLimite_computaHastaLaSalidaReal() {
        val c = diurna(dt(7, 30), dt(16, 54))
        assertEquals(dt(16, 54), c.computableSalida)
        assertEquals(504L, c.ordinariosMin) // 7:30-16:54 = 564 - 60
    }

    // --- Refrigerio: solape dentro de la ventana 12:00-13:00 y fuera ---

    @Test
    fun salidaDentroDeLaVentanaDeRefrigerio_descuentaSoloElSolape() {
        val c = diurna(dt(7, 30), dt(12, 30))
        assertEquals(dt(12, 30), c.computableSalida)
        assertEquals(30L, c.refrigerioMin) // 12:00-12:30
        assertEquals(270L, c.ordinariosMin) // 300 - 30
    }

    @Test
    fun ingresoDentroDeLaVentanaDeRefrigerio_descuentaSoloElSolape() {
        val c = diurna(dt(12, 30), dt(17, 0))
        assertEquals(dt(12, 30), c.computableIngreso)
        assertEquals(300L, c.tardanzaMin)
        assertEquals(30L, c.refrigerioMin) // 12:30-13:00
        assertEquals(240L, c.ordinariosMin) // 270 - 30
    }

    @Test
    fun salidaAntesDeLaVentanaDeRefrigerio_noDescuentaRefrigerio() {
        val c = diurna(dt(7, 30), dt(11, 0))
        assertEquals(0L, c.refrigerioMin)
        assertEquals(210L, c.ordinariosMin)
    }

    @Test
    fun turnoQueNoTocaLaVentanaDeRefrigerio_noDescuentaRefrigerio() {
        val c = diurna(dt(13, 30), dt(17, 0))
        assertEquals(0L, c.refrigerioMin)
        assertEquals(210L, c.ordinariosMin)
    }

    // --- Hora extra: salida por encima de la jornada programada ---

    @Test
    fun salidaDespuesDelFin_noSumaExtraAlCómputoOrdinario() {
        val c = diurna(dt(7, 30), dt(19, 0))
        assertEquals(dt(17, 0), c.computableSalida)
        assertEquals(510L, c.ordinariosMin)
        assertEquals(BigDecimal("8.50"), c.horasDecimal)
    }

    @Test
    fun nocturnaConTardanza_valorDecimalEsSieteOchenta() {
        val c = Calculo.calcular(
            Jornada.NOCTURNA_B,
            fecha,
            LocalDateTime.of(2026, 12, 5, 23, 12),
            LocalDateTime.of(2026, 12, 6, 7, 0),
        )
        assertEquals(468L, c.ordinariosMin) // 7 h 48 min
        assertEquals(BigDecimal("7.80"), c.horasDecimal)
    }

    // --- Jornada nocturna cruzando medianoche ---

    @Test
    fun nocturnaCompletaCruzandoMedianoche_daOchoHoras() {
        val c = Calculo.calcular(
            Jornada.NOCTURNA_B,
            fecha,
            LocalDateTime.of(2026, 12, 5, 23, 0),
            LocalDateTime.of(2026, 12, 6, 7, 0),
        )
        assertEquals(LocalDateTime.of(2026, 12, 6, 7, 0), c.programadoSalida)
        assertEquals(480L, c.ordinariosMin)
        assertEquals(BigDecimal("8.00"), c.horasDecimal)
    }

    @Test
    fun nocturnaSalidaJustoAntesDelFinDentroDeTolerancia_computaHastaElFin() {
        val c = Calculo.calcular(
            Jornada.NOCTURNA_B,
            fecha,
            LocalDateTime.of(2026, 12, 5, 23, 0),
            LocalDateTime.of(2026, 12, 6, 6, 55),
        )
        assertEquals(LocalDateTime.of(2026, 12, 6, 7, 0), c.computableSalida)
        assertEquals(480L, c.ordinariosMin)
    }

    // --- Jornada vacía o salida anterior al ingreso ---

    @Test
    fun salidaAnteriorAlIngreso_daCeroSinError() {
        val c = diurna(dt(17, 0), dt(8, 0))
        assertEquals(0L, c.ordinariosMin)
        assertEquals(0L, c.refrigerioMin)
    }

    @Test
    fun jornadaVacia_daCeroSinError() {
        val c = diurna(dt(8, 0), dt(8, 0))
        assertEquals(0L, c.ordinariosMin)
        assertEquals(0L, c.refrigerioMin)
    }
}

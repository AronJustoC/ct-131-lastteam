package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

class CalculoExtraTest {

    private val fecha = LocalDate.of(2026, 1, 5)

    private fun ingreso(dia: LocalDate = fecha, hora: Int, minuto: Int = 0) =
        LocalDateTime.of(dia, java.time.LocalTime.of(hora, minuto))

    @Test
    fun `salida dentro de la tolerancia no genera extra`() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            ingreso(hora = 7, minuto = 30),
            ingreso(hora = 17, minuto = 5),
        )
        assertEquals(0L, c.horasExtraMin)
        assertEquals(0, BigDecimal("0.00").compareTo(c.horasExtraDecimal))
    }

    @Test
    fun `sesenta minutos exactos de extra equivalen a 1_00`() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            ingreso(hora = 7, minuto = 30),
            ingreso(hora = 18, minuto = 0),
        )
        assertEquals(60L, c.horasExtraMin)
        assertEquals(0, BigDecimal("1.00").compareTo(c.horasExtraDecimal))
    }

    @Test
    fun `turno nocturno que cruza medianoche acumula extra`() {
        val c = Calculo.calcular(
            Jornada.NOCTURNA_B,
            fecha,
            ingreso(hora = 23, minuto = 0),
            ingreso(fecha.plusDays(1), hora = 8, minuto = 0),
        )
        assertEquals(60L, c.horasExtraMin)
        assertEquals(0, BigDecimal("1.00").compareTo(c.horasExtraDecimal))
    }

    @Test
    fun `tardanza no cambia al calcular extra`() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            ingreso(hora = 7, minuto = 36),
            ingreso(hora = 17, minuto = 0),
        )
        assertEquals(6L, c.tardanzaMin)
        assertEquals(0L, c.horasExtraMin)
    }

    @Test
    fun `ajuste HORAS_EXTRA declarado no se suma a la salida tardia`() {
        val c = Calculo.calcular(
            Jornada.DIURNA,
            fecha,
            ingreso(hora = 7, minuto = 30),
            ingreso(hora = 19, minuto = 0),
            listOf(AjusteJornada(TipoExcepcion.HORAS_EXTRA, 30, null)),
        )
        assertEquals(0L, c.horasExtraMin)
        assertEquals(30L, c.extraMin)
        assertEquals(0, BigDecimal("0.50").compareTo(c.horasExtraDecimal))
    }
}

package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AjustesTurnoTest {
    private val fecha = LocalDate.of(2026, 12, 5)
    private val ingreso = fecha.atTime(23, 0)
    private val salida = fecha.plusDays(1).atTime(9, 0)

    @Test
    fun descuentaRefrigerioYSeparaExtraSinCambiarLaMarcaReal() {
        val ajustes = listOf(
            AjusteJornada(TipoExcepcion.REFRIGERIO, 45, null),
            AjusteJornada(TipoExcepcion.HORAS_EXTRA, 120, null),
        )

        val calculo = Calculo.calcular(Jornada.NOCTURNA_B, fecha, ingreso, salida, ajustes)

        assertEquals(435L, calculo.ordinariosMin)
        assertEquals(120L, calculo.extraMin)
        assertEquals("9.25", calculo.horasTotalDecimal.toPlainString())
        assertEquals(fecha.plusDays(1).atTime(7, 0), calculo.computableSalida)
        assertEquals(fecha.plusDays(1).atTime(9, 0), salida)
    }

    @Test
    fun aplicaRetiroTrasMedianocheYLaUltimaCorreccionPorTipo() {
        val ajustes = listOf(
            AjusteJornada(TipoExcepcion.RETIRO, null, LocalTime.of(5, 30)),
            AjusteJornada(TipoExcepcion.REFRIGERIO, 30, null),
            AjusteJornada(TipoExcepcion.REFRIGERIO, 45, null),
        )

        val calculo = Calculo.calcular(Jornada.NOCTURNA_B, fecha, ingreso, salida, ajustes)

        assertEquals(345L, calculo.ordinariosMin)
        assertEquals(45L, calculo.refrigerioMin)
        assertEquals(fecha.plusDays(1).atTime(5, 30), calculo.computableSalida)
    }
}

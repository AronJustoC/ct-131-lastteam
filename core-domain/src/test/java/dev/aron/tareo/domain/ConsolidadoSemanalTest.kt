package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ConsolidadoSemanalTest {
    private val lunes = LocalDate.of(2026, 11, 30)
    private val t = Trabajador(
        id = 1, codigo = "TR-0001", apellidos = "Torres", nombres = "Ana", tipoDocumento = TipoDocumento.DNI,
        numeroDocumento = "12345678", celular = "", celularWhatsapp = false, correo = "",
        especialidad = "Civil", rango = null, estado = EstadoRegistro.CONFIRMADO,
    )

    private fun asist(fecha: LocalDate, ord: Long, extra: Long = 0, tard: Long = 0, cerrado: Boolean = true): Asistencia {
        val ini = fecha.atTime(7, 30)
        val computo = if (cerrado) Computo(ini, ini, ini, ini, tard, 0, ord, extra) else null
        return Asistencia(1, 1, "Obra", fecha, LocalDateTime.of(fecha, java.time.LocalTime.of(7, 30)), computo = computo)
    }

    @Test fun sumaDiasHorasYTardanzas() {
        val f = ConsolidadoSemanal.agregar(
            lunes,
            listOf(t to listOf(asist(lunes, 468, tard = 10), asist(lunes.plusDays(1), 510, extra = 30), asist(lunes.plusDays(1), 30))),
        ).single()
        assertEquals(2, f.diasTrabajados)
        assertEquals(1008L, f.ordinariosMin)
        assertEquals("16.80", f.ordinariosDecimal.toPlainString())
        assertEquals("0.50", f.extraDecimal.toPlainString())
        assertEquals(10L, f.tardanzaMin)
        assertEquals("7.80", f.decimalDia(0)!!.toPlainString())
        assertEquals("9.00", f.decimalDia(1)!!.toPlainString())
    }

    @Test fun diaSinDatoEsNulo() {
        val f = ConsolidadoSemanal.agregar(lunes, listOf(t to listOf(asist(lunes.plusDays(2), 480)))).single()
        assertNull(f.decimalDia(0))
        assertEquals("8.00", f.decimalDia(2)!!.toPlainString())
    }

    @Test fun ignoraTurnoAbiertoYFueraDeSemana() {
        val f = ConsolidadoSemanal.agregar(
            lunes,
            listOf(t to listOf(asist(lunes, 480, cerrado = false), asist(lunes.minusDays(1), 480), asist(lunes.plusDays(6), 480), asist(lunes.plusDays(7), 480))),
        ).single()
        assertEquals(0, f.diasTrabajados)
        assertEquals(0L, f.ordinariosMin)
        assertEquals(6, f.ordinariosPorDia.size)
    }

    @Test fun lunesDeCualquierDia() {
        assertEquals(lunes, ConsolidadoSemanal.lunesDe(LocalDate.of(2026, 12, 6)))
        assertEquals(lunes, ConsolidadoSemanal.lunesDe(lunes))
    }
}

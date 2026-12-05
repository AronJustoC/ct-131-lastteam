package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ValidacionJornadaTest {

    private val sabado = Jornada(
        nombre = "Sábado",
        inicio = LocalTime.of(7, 30),
        fin = LocalTime.of(13, 0),
    )

    @Test
    fun diurnaConSabadoSumaExactamente48Horas() {
        val resultado = ValidacionJornada.validarSemana(
            ValidacionJornada.BloqueSemanal(Jornada.DIURNA, 5),
            ValidacionJornada.BloqueSemanal(sabado, 1),
        )
        assertTrue(resultado.valido)
        assertEquals(2880L, resultado.minutosSemanales)
        assertEquals(48.0, resultado.horasSemanales, 0.0001)
        assertNull(resultado.mensaje)
    }

    @Test
    fun totalMayorA48HorasEsInvalido() {
        val sabadoLargo = sabado.copy(fin = LocalTime.of(13, 30))
        val resultado = ValidacionJornada.validarSemana(
            ValidacionJornada.BloqueSemanal(Jornada.DIURNA, 5),
            ValidacionJornada.BloqueSemanal(sabadoLargo, 1),
        )
        assertFalse(resultado.valido)
        assertEquals(2910L, resultado.minutosSemanales)
        assertEquals(48.5, resultado.horasSemanales, 0.0001)
        assertNotNull(resultado.mensaje)
    }

    @Test
    fun nocturnaQueCruzaMedianocheSuma48Horas() {
        val nocturnaA = Jornada(
            nombre = "Nocturna A",
            inicio = LocalTime.of(22, 0),
            fin = LocalTime.of(6, 0),
        )
        assertEquals(480L, ValidacionJornada.minutosEfectivos(nocturnaA))

        val resultado = ValidacionJornada.validar(nocturnaA, 6)
        assertTrue(resultado.valido)
        assertEquals(2880L, resultado.minutosSemanales)

        val nocturnaB = Jornada(
            nombre = "Nocturna B",
            inicio = LocalTime.of(23, 0),
            fin = LocalTime.of(7, 0),
        )
        assertTrue(ValidacionJornada.validar(nocturnaB, 6).valido)
    }

    @Test
    fun valoresVaciosSonInvalidos() {
        val sinHorario = ValidacionJornada.validarConfiguracion(
            inicio = null,
            fin = null,
            diasSemana = 6,
        )
        assertFalse(sinHorario.valido)
        assertNotNull(sinHorario.mensaje)

        val sinDias = ValidacionJornada.validarConfiguracion(
            inicio = LocalTime.of(22, 0),
            fin = LocalTime.of(6, 0),
            diasSemana = 0,
        )
        assertFalse(sinDias.valido)
        assertNotNull(sinDias.mensaje)

        val sinBloques = ValidacionJornada.validarSemana(emptyList())
        assertFalse(sinBloques.valido)
        assertNotNull(sinBloques.mensaje)
    }

    @Test
    fun toleranciaNoAlteraElTotalSemanal() {
        val base = ValidacionJornada.validarConfiguracion(
            inicio = LocalTime.of(22, 0),
            fin = LocalTime.of(6, 0),
            diasSemana = 6,
            toleranciaMin = 5,
        )
        val amplia = ValidacionJornada.validarConfiguracion(
            inicio = LocalTime.of(22, 0),
            fin = LocalTime.of(6, 0),
            diasSemana = 6,
            toleranciaMin = 30,
        )
        assertTrue(base.valido)
        assertTrue(amplia.valido)
        assertEquals(base.minutosSemanales, amplia.minutosSemanales)
    }
}

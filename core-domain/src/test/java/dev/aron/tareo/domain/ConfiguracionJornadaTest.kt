package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfiguracionJornadaTest {
    @Test
    fun porDefectoSuma48Horas() {
        val r = ConfiguracionJornada().validar()
        assertTrue(r.valido)
        assertEquals(2880L, r.minutosSemanales)
    }

    @Test
    fun excederLas48HorasMuestraMensaje() {
        val r = ConfiguracionJornada(sabadoFin = "13:30").validar()
        assertFalse(r.valido)
        assertEquals(2910L, r.minutosSemanales)
        assertNotNull(r.mensaje)
    }

    @Test
    fun horaInvalidaOToleranciaInvalidaSonErrores() {
        assertFalse(ConfiguracionJornada(inicio = "7h").validar().valido)
        assertFalse(ConfiguracionJornada(refrigerioFin = "").validar().valido)
        assertFalse(ConfiguracionJornada(toleranciaMin = "-1").validar().valido)
        assertFalse(ConfiguracionJornada(sabadoInicio = "xx").validar().valido)
    }

    @Test
    fun sinSabadoNoLlegaA48() {
        val r = ConfiguracionJornada(sabadoInicio = "", sabadoFin = "").validar()
        assertFalse(r.valido)
        assertEquals(2550L, r.minutosSemanales)
    }
}

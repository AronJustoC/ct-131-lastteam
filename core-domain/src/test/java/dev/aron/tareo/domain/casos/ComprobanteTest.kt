package dev.aron.tareo.domain.casos

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComprobanteTest {
    @Test fun generaTextoConDatosDeAsistencia() {
        val comprobante = Comprobante.generar(trabajador(), "Obra Norte", hora(7, 30), hora(17), "8.50", null)
        assertTrue(comprobante.texto.contains("Trabajador: Perez, Juan"))
        assertTrue(comprobante.texto.contains("Obra: Obra Norte"))
        assertTrue(comprobante.texto.contains("Hora de ingreso: 2026-03-10 07:30:00"))
        assertTrue(comprobante.texto.contains("Hora de salida: 2026-03-10 17:00:00"))
        assertTrue(comprobante.texto.contains("Horas: 8.50"))
        assertTrue(comprobante.texto.contains("Evidencia: FOTO_PENDIENTE"))
    }

    @Test fun trabajadorSinWhatsappNoTieneEnvioDisponible() {
        val comprobante = Comprobante.generar(trabajador(whatsapp = false), "Obra", hora(7, 30))
        assertFalse(comprobante.whatsappDisponible)
        assertFalse(comprobante.seEnviara)
        assertTrue(comprobante.mensaje == Comprobante.SIN_ENVIO)
    }
}

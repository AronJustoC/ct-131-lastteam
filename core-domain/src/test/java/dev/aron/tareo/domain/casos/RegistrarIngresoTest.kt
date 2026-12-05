package dev.aron.tareo.domain.casos

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RegistrarIngresoTest {
    private val asist = FakeAsistencias()
    private val uc = RegistrarIngreso(asist)

    @Test fun sinIdentificacionSeRechaza() = runBlocking {
        assertEquals(Resultado.Fallo(ErrorTareo.IngresoSinIdentificacion), uc(null, "Obra", hora(7, 30)))
        assertTrue(asist.datos.isEmpty())
    }

    @Test fun guardaHoraRealSinModificar() = runBlocking {
        val r = uc(Identificacion(trabajador()), "Obra", hora(7, 33))
        assertTrue(r is Resultado.Ok)
        assertEquals(hora(7, 33), asist.datos.single().ingresoReal)
    }

    @Test fun ingresoDobleSeRechaza() = runBlocking {
        val i = Identificacion(trabajador())
        uc(i, "Obra", hora(7, 30))
        assertEquals(Resultado.Fallo(ErrorTareo.IngresoYaAbierto), uc(i, "Obra", hora(8)))
    }

    @Test fun sinWhatsappNoSeEnviaComprobante() = runBlocking {
        val r = uc(Identificacion(trabajador(whatsapp = false)), "Obra", hora(7, 30)) as Resultado.Ok
        assertFalse(r.valor.comprobante.seEnviara)
        assertEquals("No se enviará comprobante", r.valor.comprobante.mensaje)
    }

    @Test fun conWhatsappSeEnviaComprobante() = runBlocking {
        val r = uc(Identificacion(trabajador()), "Obra", hora(7, 30)) as Resultado.Ok
        assertTrue(r.valor.comprobante.seEnviara)
    }
}

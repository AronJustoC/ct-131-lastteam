package dev.aron.tareo.domain.casos

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class RegistrarSalidaTest {
    private val asist = FakeAsistencias()
    private val ingreso = RegistrarIngreso(asist)
    private val uc = RegistrarSalida(asist)
    private val ident = Identificacion(trabajador())

    @Test fun sinIngresoSeRechaza() = runBlocking {
        assertEquals(Resultado.Fallo(ErrorTareo.SalidaSinIngresoDelDia), uc(ident, hora(17)))
    }

    @Test fun ingresoDeOtroDiaSeRechaza() = runBlocking {
        ingreso(ident, "Obra", hora(7, 30, LocalDate.of(2026, 3, 9)))
        assertEquals(Resultado.Fallo(ErrorTareo.SalidaSinIngresoDelDia), uc(ident, hora(17)))
    }

    @Test fun salidaDelMismoDiaGuardaHoraReal() = runBlocking {
        ingreso(ident, "Obra", hora(7, 30))
        assertTrue(uc(ident, hora(16, 40)) is Resultado.Ok)
        assertEquals(hora(16, 40), asist.datos.single().salidaReal)
    }

    @Test fun sinIdentificacionSeRechaza() = runBlocking {
        assertEquals(Resultado.Fallo(ErrorTareo.IngresoSinIdentificacion), uc(null, hora(17)))
    }

    @Test fun sinWhatsappMarcaSinComprobante() = runBlocking {
        val i = Identificacion(trabajador(whatsapp = false))
        ingreso(i, "Obra", hora(7, 30))
        val r = uc(i, hora(17)) as Resultado.Ok
        assertFalse(r.valor.comprobante.seEnviara)
    }
}

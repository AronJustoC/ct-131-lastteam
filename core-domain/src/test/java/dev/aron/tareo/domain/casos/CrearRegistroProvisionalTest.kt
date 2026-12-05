package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.TipoDocumento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CrearRegistroProvisionalTest {
    private val trab = FakeTrabajadores(trabajador(1))
    private val asist = FakeAsistencias()
    private val uc = CrearRegistroProvisional(trab, RegistrarIngreso(asist))

    @Test fun creaProvisionalYGuardaAsistenciaIgual() = runBlocking {
        val r = uc(TipoDocumento.DNI, "87654321", "Obra", hora(7, 40)) as Resultado.Ok
        assertEquals(EstadoRegistro.PROVISIONAL, trab.datos.getValue(r.valor.trabajadorId).estado)
        assertEquals(hora(7, 40), asist.datos.single().ingresoReal)
    }

    @Test fun sinWhatsappNoSeEnviaComprobante() = runBlocking {
        val r = uc(TipoDocumento.DNI, "87654321", "Obra", hora(7, 40)) as Resultado.Ok
        assertFalse(r.valor.ingreso.comprobante.seEnviara)
    }

    @Test fun documentoInvalidoSeRechaza() = runBlocking {
        assertTrue((uc(TipoDocumento.DNI, "123", "Obra", hora(7)) as Resultado.Fallo).error is ErrorTareo.DatoInvalido)
        assertTrue(asist.datos.isEmpty())
    }

    @Test fun documentoDuplicado() = runBlocking {
        assertEquals(Resultado.Fallo(ErrorTareo.DocumentoDuplicado), uc(TipoDocumento.DNI, "12345671", "Obra", hora(7)))
    }
}

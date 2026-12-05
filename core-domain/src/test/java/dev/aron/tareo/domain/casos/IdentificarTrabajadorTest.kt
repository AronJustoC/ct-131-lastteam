package dev.aron.tareo.domain.casos

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class IdentificarTrabajadorTest {
    private val uc = IdentificarTrabajador(FakeTrabajadores(trabajador(1)))

    @Test fun buscaPorNombre() = runBlocking { assertEquals(1, uc.buscar("juan").size) }
    @Test fun textoVacioNoDevuelveNada() = runBlocking { assertTrue(uc.buscar("  ").isEmpty()) }
    @Test fun confirmaExistente() = runBlocking { assertTrue(uc.confirmar(1) is Resultado.Ok) }
    @Test fun confirmarInexistenteFalla() = runBlocking {
        assertEquals(Resultado.Fallo(ErrorTareo.TrabajadorNoEncontrado), uc.confirmar(99))
    }
}

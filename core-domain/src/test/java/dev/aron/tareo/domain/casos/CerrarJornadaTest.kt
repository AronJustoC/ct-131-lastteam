package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CerrarJornadaTest {
    private val trab = FakeTrabajadores(trabajador(1), trabajador(2, estado = EstadoRegistro.PROVISIONAL))
    private val asist = FakeAsistencias()
    private val epp = FakeEpp()
    private val uc = CerrarJornada(asist, trab, epp)
    private val ingreso = RegistrarIngreso(asist)
    private val salida = RegistrarSalida(asist)

    @Test fun conTurnoAbiertoSeRechaza() = runBlocking {
        ingreso(Identificacion(trabajador(1)), "Obra", hora(7, 30))
        val r = uc(DIA) as Resultado.Fallo
        assertEquals(ErrorTareo.SalidasPendientes(DIA, listOf(1L)), r.error)
    }

    @Test fun provisionalNoBloqueaYSeCuenta() = runBlocking {
        val a = Identificacion(trabajador(1)); val b = Identificacion(trab.datos.getValue(2))
        ingreso(a, "Obra", hora(7, 30)); ingreso(b, "Obra", hora(7, 30))
        salida(a, hora(17)); salida(b, hora(17))
        epp.guardar(listOf(VerificacionEpp(1, ElementoEpp.CASCO, EstadoEpp.INCUMPLIMIENTO_CONFIRMADO)))
        val r = (uc(DIA) as Resultado.Ok).valor
        assertEquals(ResumenJornada(DIA, 2, 1, 1), r)
    }
}

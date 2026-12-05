package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.ElementoEpp
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.domain.VerificacionEpp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class GuardarVerificacionEppTest {
    private val asist = FakeAsistencias()
    private val epp = FakeEpp()
    private val uc = GuardarVerificacionEpp(asist, epp)

    @Test fun noDetectadoNoCambiaLaHoraNiEsIncumplimiento() = runBlocking {
        val id = (RegistrarIngreso(asist)(Identificacion(trabajador()), "Obra", hora(7, 41)) as Resultado.Ok).valor.asistenciaId
        val antes = asist.datos.toList()
        uc(id, listOf(VerificacionEpp(id, ElementoEpp.CASCO, EstadoEpp.NO_DETECTADO)))
        assertEquals(antes, asist.datos)
        assertEquals(EstadoEpp.NO_DETECTADO, epp.datos.single().estado)
        assertNotEquals(EstadoEpp.INCUMPLIMIENTO_CONFIRMADO, epp.datos.single().estado)
    }

    @Test fun guardaLosCuatroEstados() = runBlocking {
        val id = (RegistrarIngreso(asist)(Identificacion(trabajador()), "Obra", hora(7, 30)) as Resultado.Ok).valor.asistenciaId
        uc(id, EstadoEpp.entries.map { VerificacionEpp(0, ElementoEpp.CASCO, it) })
        assertEquals(EstadoEpp.entries, epp.porAsistencia(id).map { it.estado })
    }

    @Test fun asistenciaInexistenteFalla() = runBlocking {
        assertEquals(Resultado.Fallo(ErrorTareo.AsistenciaNoEncontrada), uc(99, emptyList()))
    }
}

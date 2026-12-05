package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CoincidenciaTest {
    private val base = floatArrayOf(1f, 2f, 3f)

    @Test fun mismoVectorEs100() = assertEquals(100, Coincidencia.porcentaje(base, base))

    @Test fun ortogonalEs0() = assertEquals(0, Coincidencia.porcentaje(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f)))

    @Test fun opuestoSeAcotaA0() = assertEquals(0, Coincidencia.porcentaje(base, floatArrayOf(-1f, -2f, -3f)))

    @Test fun rankingOrdenaTop3() {
        val c = listOf(
            1L to floatArrayOf(1f, 1f), 2L to floatArrayOf(1f, 0.2f), 3L to floatArrayOf(1f, 0.5f),
            4L to floatArrayOf(1f, 0.1f), 5L to floatArrayOf(0f, 1f),
        )
        val r = Coincidencia.ranking(floatArrayOf(1f, 0f), c, umbral = 0)
        assertEquals(listOf(4L, 2L, 3L), r.map { it.trabajadorId })
        assertEquals(true, r.zipWithNext().all { (a, b) -> a.porcentaje >= b.porcentaje })
    }

    @Test fun umbralFiltra() {
        val c = listOf(1L to floatArrayOf(1f, 0f), 2L to floatArrayOf(1f, 2f))
        assertEquals(listOf(1L), Coincidencia.ranking(floatArrayOf(1f, 0f), c).map { it.trabajadorId })
        assertEquals(2, Coincidencia.ranking(floatArrayOf(1f, 0f), c, umbral = 40).size)
    }
}

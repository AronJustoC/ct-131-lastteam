package dev.aron.tareo.rostro

import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.ReconocedorRostro
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.Rostro
import dev.aron.tareo.domain.RostroRepositorio
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.TipoRostro
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.TrabajadorRepositorio
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ServicioRostrosTest {
    private fun t(id: Long) = Trabajador(id, "C$id", "A", "N", TipoDocumento.DNI, "$id", "", false, "", "", null, EstadoRegistro.CONFIRMADO)

    private class Trabs(val lista: List<Trabajador>) : TrabajadorRepositorio {
        override suspend fun buscar(texto: String) = lista
        override suspend fun obtener(id: Long) = lista.firstOrNull { it.id == id }
        override suspend fun registrar(trabajador: Trabajador): ResultadoRegistro = error("no")
    }

    private class Rost : RostroRepositorio {
        val datos = mutableListOf<Rostro>()
        override suspend fun guardar(rostro: Rostro) { datos += rostro }
        override suspend fun porTrabajador(trabajadorId: Long) = datos.filter { it.trabajadorId == trabajadorId }
    }

    private fun rec(emb: FloatArray?) = object : ReconocedorRostro {
        override suspend fun embedding(imagen: ByteArray) = emb
    }

    @Test fun top1EsElMasParecido() = runTest {
        val r = Rost().apply {
            datos += Rostro(1, 1, TipoRostro.FRONTAL, "x", floatArrayOf(1f, 0f))
            datos += Rostro(2, 2, TipoRostro.FRONTAL, "x", floatArrayOf(0f, 1f))
        }
        val s = ServicioRostros(rec(floatArrayOf(1f, 0.1f)), r, Trabs(listOf(t(1), t(2))), dir()).sugerir(ByteArray(1))
        assertEquals(1, s.size)
        assertEquals(1L, s[0].trabajador.id)
    }

    @Test fun sinEmbeddingNoSugiere() = runTest {
        assertTrue(ServicioRostros(rec(null), Rost(), Trabs(listOf(t(1))), dir()).sugerir(ByteArray(1)).isEmpty())
    }

    @Test fun enrolarGuardaEmbeddingYTolerarArchivoFaltante() = runTest {
        val f = File.createTempFile("rostro", ".jpg").apply { writeBytes(byteArrayOf(1)); deleteOnExit() }
        val r = Rost()
        val emb = floatArrayOf(1f)
        ServicioRostros(rec(emb), r, Trabs(emptyList()), dir()).enrolar(
            listOf(Rostro(0, 1, TipoRostro.FRONTAL, f.path), Rostro(0, 1, TipoRostro.PERFIL_DERECHO, "/no/existe")),
        )
        assertEquals(emb, r.datos[0].embedding)
        assertNull(r.datos[1].embedding)
        assertEquals(2, r.datos.size)
    }

    @Test fun guardarCaraReemplazaElFrontalYGuardaLaFoto() = runTest {
        val r = Rost().apply { datos += Rostro(1, 7, TipoRostro.FRONTAL, "viejo", floatArrayOf(0f, 1f)) }
        val nuevo = floatArrayOf(1f, 0f)
        ServicioRostros(rec(null), r, Trabs(listOf(t(7))), dir()).guardarCara(7, nuevo, byteArrayOf(9))
        val frontal = r.datos.last()
        assertEquals(7L, frontal.trabajadorId)
        assertEquals(TipoRostro.FRONTAL, frontal.tipo)
        assertEquals(nuevo.toList(), frontal.embedding?.toList())
        assertTrue(File(frontal.ruta).readBytes().contentEquals(byteArrayOf(9)))
    }

    private fun dir() = DirectorioRostros(java.nio.file.Files.createTempDirectory("rostros").toFile())
}

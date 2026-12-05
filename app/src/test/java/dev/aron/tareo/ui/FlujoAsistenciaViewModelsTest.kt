package dev.aron.tareo.ui

import androidx.lifecycle.SavedStateHandle
import dev.aron.tareo.BuildConfig
import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.ElementoEpp
import dev.aron.tareo.domain.EppRepositorio
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.TrabajadorRepositorio
import dev.aron.tareo.domain.VerificacionEpp
import dev.aron.tareo.ui.pantallas.destinoEnmascarado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Flujo completo de ingreso con identificación manual, sobre repositorios falsos.
 * La prueba instrumentada (Compose UI en dispositivo) queda pendiente: el repo no tiene androidTest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FlujoAsistenciaViewModelsTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private val prueba = Trabajador(
        id = 1, codigo = "TR-PRUEBA", apellidos = "Prueba", nombres = "Ana", tipoDocumento = TipoDocumento.DNI,
        numeroDocumento = "00000001", celular = "999999218", celularWhatsapp = true, correo = "",
        especialidad = "Obras civiles", rango = null, estado = EstadoRegistro.CONFIRMADO,
    )

    private class FakeTrabajadores(val lista: MutableList<Trabajador>) : TrabajadorRepositorio {
        override suspend fun buscar(texto: String) =
            lista.filter { it.nombres.contains(texto, true) || it.codigo.contains(texto, true) }
        override suspend fun obtener(id: Long) = lista.find { it.id == id }
        override suspend fun registrar(trabajador: Trabajador): ResultadoRegistro {
            if (lista.any { it.numeroDocumento == trabajador.numeroDocumento }) return ResultadoRegistro.DocumentoDuplicado
            val id = lista.size + 1L
            lista += trabajador.copy(id = id)
            return ResultadoRegistro.Ok(id)
        }
    }

    private class FakeAsistencias : AsistenciaRepositorio {
        val datos = mutableListOf<Asistencia>()
        override suspend fun abierta(trabajadorId: Long) = datos.find { it.trabajadorId == trabajadorId && it.salidaReal == null }
        override suspend fun obtener(id: Long) = datos.find { it.id == id }
        override suspend fun porFecha(fecha: LocalDate) = datos.filter { it.fechaIngreso == fecha }
        override suspend fun registrarIngreso(
            trabajadorId: Long, obra: String, ingresoReal: LocalDateTime, jornada: Jornada, evidencia: String?,
        ): Long {
            val id = datos.size + 1L
            datos += Asistencia(id, trabajadorId, obra, ingresoReal.toLocalDate(), ingresoReal, evidenciaIngreso = evidencia)
            return id
        }
        override suspend fun registrarSalida(asistenciaId: Long, salidaReal: LocalDateTime, evidencia: String?) {
            val i = datos.indexOfFirst { it.id == asistenciaId }
            datos[i] = datos[i].copy(salidaReal = salidaReal, evidenciaSalida = evidencia)
        }
    }

    private class FakeEpp : EppRepositorio {
        val datos = mutableListOf<VerificacionEpp>()
        override suspend fun guardar(verificaciones: List<VerificacionEpp>) { datos.clear(); datos += verificaciones }
        override suspend fun porAsistencia(asistenciaId: Long) = datos.filter { it.asistenciaId == asistenciaId }
    }

    private val jornadaPrueba = if (BuildConfig.DEMO_MODE) Jornada.NOCTURNA_B else Jornada.DIURNA
    private val ingresoProgramado = LocalDate.of(2026, 12, 5).atTime(jornadaPrueba.inicio)
    private val ingresoReal = ingresoProgramado.plusMinutes(4).plusSeconds(12)
    private val zona = ZoneId.systemDefault()
    private val reloj = Clock.fixed(ingresoReal.atZone(zona).toInstant(), zona)

    @Test fun flujoIngresoManualHastaEpp() = runTest(UnconfinedTestDispatcher()) {
        val trabajadores = FakeTrabajadores(mutableListOf(prueba))
        val asistencias = FakeAsistencias()
        val epp = FakeEpp()

        val ident = IdentificacionViewModel(trabajadores, object : ReconocedorRostro { override suspend fun sugerir(foto: android.graphics.Bitmap) = emptyList<Sugerencia>() })
        ident.buscar("TR-PRU")
        val lista = (ident.resultados.first { it is UiEstado.Success && it.datos.isNotEmpty() } as UiEstado.Success).datos
        assertEquals(listOf(prueba), lista)
        ident.seleccionar(lista.first())

        val captura = CapturaViewModel(
            SavedStateHandle(mapOf("movimiento" to "INGRESO", "trabajadorId" to ident.seleccionado.value!!.id)),
            trabajadores, asistencias, reloj,
        )
        val d = (captura.estado.value as UiEstado.Success).datos
        assertEquals(ingresoProgramado, d.computable)
        assertEquals(ingresoReal, d.real)

        captura.guardar() // sin obra: la validación del dominio lo rechaza
        assertNotNull((captura.estado.value as UiEstado.Success).datos.error)
        assertTrue(asistencias.datos.isEmpty())

        captura.cambiarObra("Obra de prueba")
        captura.cambiarResponsable("Responsable de prueba")
        captura.guardar()
        assertNotNull((captura.estado.value as UiEstado.Success).datos.error)
        assertTrue(asistencias.datos.isEmpty())

        val evidencia = File.createTempFile("ev-demo-", ".jpg")
        try {
            captura.fijarCaptura(captura.horaDisparo()) { obra, responsable ->
                assertEquals("Obra de prueba", obra)
                assertEquals("Responsable de prueba", responsable)
                evidencia
            }
            captura.guardar()
            assertEquals(evidencia.name, asistencias.datos.single().evidenciaIngreso)
            assertEquals(captura.horaDisparo(), asistencias.datos.single().ingresoReal)
        } finally {
            evidencia.delete()
        }
        val id = (captura.estado.value as UiEstado.Success).datos.asistenciaId!!

        val vmEpp = EppViewModel(SavedStateHandle(mapOf("asistenciaId" to id)), trabajadores, asistencias, epp)
        val e = (vmEpp.estado.value as UiEstado.Success).datos
        assertTrue(e.estados.values.all { it == EstadoEpp.PENDIENTE_MANUAL })
        vmEpp.elegir(ElementoEpp.CASCO, EstadoEpp.DETECTADO)
        vmEpp.guardar()
        assertTrue((vmEpp.estado.value as UiEstado.Success).datos.guardado)
        assertEquals(3, epp.datos.size)
        assertEquals(EstadoEpp.DETECTADO, epp.datos.first { it.elemento == ElementoEpp.CASCO }.estado)
        assertNull(asistencias.datos.single().salidaReal)
    }

    @Test fun salidaSinIngresoEsError() {
        val vm = CapturaViewModel(
            SavedStateHandle(mapOf("movimiento" to "SALIDA", "trabajadorId" to 1L)),
            FakeTrabajadores(mutableListOf(prueba)), FakeAsistencias(), reloj,
        )
        assertTrue(vm.estado.value is UiEstado.Error)
    }

    @Test fun provisionalCreaTrabajadorEIngreso() {
        val trabajadores = FakeTrabajadores(mutableListOf())
        val asistencias = FakeAsistencias()
        val vm = ProvisionalViewModel(trabajadores, asistencias, reloj)
        vm.editar { it.copy(documento = "12345678", obra = "Obra de prueba") }
        vm.guardar()
        assertNotNull((vm.estado.value as UiEstado.Success).datos.asistenciaId)
        assertEquals(EstadoRegistro.PROVISIONAL, trabajadores.lista.single().estado)
    }

    @Test fun destinoWhatsappEnmascarado() {
        assertEquals("+51 9•• ••• 218", destinoEnmascarado(prueba))
        assertNull(destinoEnmascarado(prueba.copy(celularWhatsapp = false)))
    }
}

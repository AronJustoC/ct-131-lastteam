package dev.aron.tareo.ui

import dev.aron.tareo.data.WorkerRepository
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.Trabajador
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConteoTrabajadoresViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private class FakeRepo(private val lista: List<Trabajador>) : WorkerRepository {
        override fun todos(): Flow<List<Trabajador>> = flowOf(lista)
        override fun buscar(texto: String): Flow<List<Trabajador>> = flowOf(emptyList())
        override suspend fun obtener(id: Long): Trabajador? = null
        override suspend fun registrar(trabajador: Trabajador): ResultadoRegistro = ResultadoRegistro.Ok(1)
        override suspend fun actualizar(trabajador: Trabajador) = Unit
    }

    @Test fun exponeConteoDelRepositorio() = runTest {
        val t = Trabajador(
            codigo = "TR-0001", apellidos = "A", nombres = "B", tipoDocumento = TipoDocumento.DNI,
            numeroDocumento = "12345678", celular = "999999999", celularWhatsapp = false,
            correo = "", especialidad = "", rango = null, estado = EstadoRegistro.PROVISIONAL,
        )
        val vm = ConteoTrabajadoresViewModel(FakeRepo(listOf(t, t.copy(id = 2))))
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { vm.conteo.collect {} }
        assertEquals(2, vm.conteo.value)
        job.cancel()
    }
}

package dev.aron.tareo.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.aron.tareo.domain.EstadoAlerta
import dev.aron.tareo.domain.MotivoDisconformidad
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class DisconformidadTest {
    @Test
    fun registraLaAlertaYSuHistorialSinEditarLaAsistencia() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, TareoDatabase::class.java).build()
        try {
            val trabajador = db.workerDao().insert(
                WorkerEntity(
                    codigo = "DEMO-QA", apellidos = "Prueba", nombres = "Ana", tipoDocumento = "DNI",
                    numeroDocumento = "QA-01", celular = "", celularWhatsapp = false, correo = "",
                    especialidad = "Obras civiles", rango = null, estado = "CONFIRMADO",
                ),
            )
            val entrada = LocalDateTime.of(2026, 12, 5, 7, 30)
            val repoAsistencias = AttendanceRepository(db.attendanceDao(), db.excepcionDao())
            val id = repoAsistencias.registrarIngreso(trabajador, "Obra de prueba", entrada)
            repoAsistencias.registrarSalida(id, entrada.plusHours(8))
            val antes = repoAsistencias.porFecha(entrada.toLocalDate()).first().single()

            val reportes = DisconformidadRepository(db.disconformidadDao())
            val reporte = entrada.plusHours(9)
            reportes.reportar(id, MotivoDisconformidad.INGRESO, "Revisar la marca", reporte)
            val alerta = reportes.observar().first().single()
            val revision = reporte.plusMinutes(20)
            reportes.cambiarEstado(alerta.id, EstadoAlerta.EN_REVISION, "Encargada de prueba", revision)

            val guardada = reportes.observar().first().single()
            assertEquals(EstadoAlerta.EN_REVISION, guardada.estado)
            assertEquals(
                CambioAlerta(EstadoAlerta.REPORTADA, EstadoAlerta.EN_REVISION, "Encargada de prueba", revision),
                guardada.historial.single(),
            )
            assertEquals(antes, repoAsistencias.porFecha(entrada.toLocalDate()).first().single())
        } finally {
            db.close()
        }
    }
}

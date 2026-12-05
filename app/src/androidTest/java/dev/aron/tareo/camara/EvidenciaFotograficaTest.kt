package dev.aron.tareo.camara

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.aron.tareo.data.AttendanceEntity
import dev.aron.tareo.data.TareoDatabase
import dev.aron.tareo.data.WorkerEntity
import dev.aron.tareo.domain.Movimiento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class EvidenciaFotograficaTest {
    @Test
    fun conservaLaHoraRealEnRoomYGeneraJpegPrivadoOrientado() = runBlocking {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val directorio = Files.createTempDirectory(contexto.filesDir.toPath(), "ev-test-").toFile()
        val db = Room.inMemoryDatabaseBuilder(contexto, TareoDatabase::class.java).build()
        val original = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val bytes = ByteArrayOutputStream().also { original.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val orientada = EvidenciaFotografica.orientar(bytes.toByteArray(), 90)
        try {
            assertEquals(480, orientada.width)
            assertEquals(640, orientada.height)
            val horaReal = LocalDateTime.of(2026, 12, 5, 7, 33, 27)
            val archivo = EvidenciaFotografica.guardar(
                directorio, FotoCapturada(orientada, horaReal), "Obra de prueba",
                Movimiento.INGRESO, "Demo", Rect(20, 20, 420, 620),
            )
            assertTrue(archivo.canonicalPath.startsWith(contexto.filesDir.canonicalPath + "/"))
            assertTrue(archivo.length() in 1L..LIMITE_EVIDENCIA_BYTES.toLong())
            val resultado = BitmapFactory.decodeFile(archivo.path)
            assertNotNull(resultado)
            checkNotNull(resultado)
            try {
                assertEquals(400, resultado.width)
                assertEquals(600, resultado.height)
                assertTrue(Color.red(resultado.getPixel(1, resultado.height - 2)) < 60)
            } finally {
                resultado.recycle()
            }

            val id = db.workerDao().insert(
                WorkerEntity(
                    codigo = "DEMO-1", apellidos = "Demo", nombres = "Ana", tipoDocumento = "DNI",
                    numeroDocumento = "FICTICIO-1", celular = "", celularWhatsapp = false, correo = "",
                    especialidad = "", rango = null, estado = "PROVISIONAL",
                ),
            )
            val dao = db.attendanceDao()
            val asistenciaId = dao.insert(
                AttendanceEntity(
                    trabajadorId = id,
                    obra = "Obra de prueba",
                    fechaIngreso = horaReal.toLocalDate(),
                    ingresoReal = horaReal,
                    salidaReal = null,
                    evidenciaIngreso = archivo.name,
                    evidenciaSalida = null,
                ),
            )
            val salidaReal = horaReal.plusHours(8)
            dao.actualizarSalida(asistenciaId, salidaReal, archivo.name)
            val marca = dao.getByTrabajadorEntre(id, horaReal.toLocalDate(), horaReal.toLocalDate()).single()
            assertEquals(horaReal, marca.ingresoReal)
            assertEquals(salidaReal, marca.salidaReal)
            assertEquals(archivo.name, marca.evidenciaIngreso)
            assertEquals(archivo.name, marca.evidenciaSalida)
        } finally {
            db.close()
            original.recycle()
            orientada.recycle()
            directorio.listFiles()?.forEach { it.delete() }
            directorio.delete()
        }
    }
}

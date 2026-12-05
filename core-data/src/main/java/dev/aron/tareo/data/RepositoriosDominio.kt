package dev.aron.tareo.data

import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.ElementoEpp
import dev.aron.tareo.domain.EppRepositorio
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.Rostro
import dev.aron.tareo.domain.RostroRepositorio
import dev.aron.tareo.domain.TipoRostro
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.TrabajadorRepositorio
import dev.aron.tareo.domain.VerificacionEpp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

/** Adaptadores Room de las interfaces de core-domain. Todo el acceso a Room corre en [io]. */
class RoomTrabajadorRepositorio(
    private val repo: WorkerRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : TrabajadorRepositorio {
    override suspend fun buscar(texto: String): List<Trabajador> = withContext(io) { repo.buscar(texto).first() }
    override suspend fun obtener(id: Long): Trabajador? = withContext(io) { repo.obtener(id) }
    override suspend fun registrar(trabajador: Trabajador): ResultadoRegistro = withContext(io) { repo.registrar(trabajador) }
}

class RoomAsistenciaRepositorio(
    private val repo: AttendanceRepository,
    private val dao: AttendanceDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : AsistenciaRepositorio {
    override suspend fun abierta(trabajadorId: Long): Asistencia? = withContext(io) { repo.abierta(trabajadorId) }
    override suspend fun obtener(id: Long): Asistencia? = withContext(io) { dao.getById(id)?.let { repo.aDominio(it) } }
    override suspend fun porFecha(fecha: LocalDate): List<Asistencia> =
        withContext(io) { dao.getByFechaOnce(fecha).map { repo.aDominio(it) } }

    override suspend fun registrarIngreso(
        trabajadorId: Long, obra: String, ingresoReal: LocalDateTime, jornada: Jornada, evidencia: String?,
    ): Long = withContext(io) { repo.registrarIngreso(trabajadorId, obra, ingresoReal, evidencia, jornada) }

    override suspend fun registrarSalida(asistenciaId: Long, salidaReal: LocalDateTime, evidencia: String?) =
        withContext(io) { repo.registrarSalida(asistenciaId, salidaReal, evidencia) }
}

class RoomEppRepositorio(
    private val dao: EppDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : EppRepositorio {
    override suspend fun guardar(verificaciones: List<VerificacionEpp>) = withContext(io) {
        dao.insertAll(verificaciones.map { EppIncidentEntity(asistenciaId = it.asistenciaId, elemento = it.elemento.name, estado = it.estado.name, nota = it.nota) })
    }

    override suspend fun porAsistencia(asistenciaId: Long): List<VerificacionEpp> = withContext(io) {
        dao.porAsistencia(asistenciaId).map {
            VerificacionEpp(it.asistenciaId, ElementoEpp.valueOf(it.elemento), EstadoEpp.valueOf(it.estado), it.nota)
        }
    }
}

class RoomRostroRepositorio(
    private val dao: RostroDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : RostroRepositorio {
    override suspend fun guardar(rostro: Rostro) = withContext(io) {
        dao.upsert(RostroEntity(rostro.id, rostro.trabajadorId, rostro.tipo.name, rostro.ruta, rostro.embedding?.let(::aBytes)))
    }

    override suspend fun porTrabajador(trabajadorId: Long): List<Rostro> = withContext(io) {
        dao.porTrabajador(trabajadorId).map {
            Rostro(it.id, it.trabajadorId, TipoRostro.valueOf(it.tipo), it.ruta, it.embedding?.let(::aFloats))
        }
    }

    private fun aBytes(v: FloatArray): ByteArray =
        java.nio.ByteBuffer.allocate(v.size * 4).apply { asFloatBuffer().put(v) }.array()

    private fun aFloats(b: ByteArray): FloatArray =
        FloatArray(b.size / 4).also { java.nio.ByteBuffer.wrap(b).asFloatBuffer().get(it) }
}

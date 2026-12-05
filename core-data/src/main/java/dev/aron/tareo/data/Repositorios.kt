package dev.aron.tareo.data

import android.database.sqlite.SQLiteConstraintException
import dev.aron.tareo.domain.AjusteJornada
import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.Calculo
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.Rango
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.normalizarDocumento
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.Trabajador
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

interface WorkerRepository {
    fun todos(): Flow<List<Trabajador>>
    fun buscar(texto: String): Flow<List<Trabajador>>
    suspend fun obtener(id: Long): Trabajador?
    suspend fun registrar(trabajador: Trabajador): ResultadoRegistro
    suspend fun actualizar(trabajador: Trabajador)
}

class RoomWorkerRepository(private val dao: WorkerDao) : WorkerRepository {

    override fun todos(): Flow<List<Trabajador>> = dao.getAll().map { l -> l.map { it.toDomain() } }

    override fun buscar(texto: String): Flow<List<Trabajador>> = dao.buscar(texto.trim().uppercase()).map { l -> l.map { it.toDomain() } }

    override suspend fun obtener(id: Long): Trabajador? = dao.getById(id)?.toDomain()

    override suspend fun registrar(trabajador: Trabajador): ResultadoRegistro =
        try {
            ResultadoRegistro.Ok(dao.insert(trabajador.normalizado().toEntity()))
        } catch (e: SQLiteConstraintException) {
            ResultadoRegistro.DocumentoDuplicado
        }

    override suspend fun actualizar(trabajador: Trabajador) = dao.update(trabajador.normalizado().toEntity())

    private fun Trabajador.normalizado() =
        copy(numeroDocumento = normalizarDocumento(tipoDocumento, numeroDocumento))
}

class AttendanceRepository(private val dao: AttendanceDao, private val excepciones: ExcepcionDao) {

    fun porFecha(fecha: LocalDate): Flow<List<Asistencia>> =
        combine(dao.getByFecha(fecha), excepciones.observarConfirmadas(fecha)) { filas, ajustes ->
            val porAsistencia = ajustes.groupBy { it.asistenciaId }
            filas.map { fila -> fila.toDomain(porAsistencia[fila.id].orEmpty().mapNotNull(ExceptionEntity::ajuste)) }
        }

    suspend fun abierta(trabajadorId: Long): Asistencia? =
        dao.getAbiertaPorTrabajador(trabajadorId)?.toDomain()

    suspend fun entre(trabajadorId: Long, desde: LocalDate, hasta: LocalDate): List<Asistencia> {
        val porAsistencia = excepciones.confirmadasEntre(desde, hasta).groupBy { it.asistenciaId }
        return dao.getByTrabajadorEntre(trabajadorId, desde, hasta).map { fila ->
            fila.toDomain(porAsistencia[fila.id].orEmpty().mapNotNull(ExceptionEntity::ajuste))
        }
    }

    /** La fecha de ingreso es el día de inicio de la jornada, no el día calendario del ingreso real. */
    suspend fun registrarIngreso(
        trabajadorId: Long,
        obra: String,
        ingresoReal: LocalDateTime,
        evidencia: String? = null,
        jornada: Jornada = Jornada.DIURNA,
    ): Long = dao.insert(
        AttendanceEntity(
            trabajadorId = trabajadorId,
            obra = obra,
            fechaIngreso = Calculo.fechaJornadaPara(jornada, ingresoReal),
            ingresoReal = ingresoReal,
            salidaReal = null,
            evidenciaIngreso = evidencia,
            evidenciaSalida = null,
            jornadaNombre = jornada.nombre,
        ),
    )

    suspend fun registrarSalida(asistenciaId: Long, salidaReal: LocalDateTime, evidencia: String? = null) =
        dao.actualizarSalida(asistenciaId, salidaReal, evidencia)

    fun aDominio(e: AttendanceEntity): Asistencia = e.toDomain()

    private fun AttendanceEntity.toDomain(ajustes: List<AjusteJornada> = emptyList()) = Asistencia(
        id = id,
        trabajadorId = trabajadorId,
        obra = obra,
        fechaIngreso = fechaIngreso,
        ingresoReal = ingresoReal,
        salidaReal = salidaReal,
        evidenciaIngreso = evidenciaIngreso,
        evidenciaSalida = evidenciaSalida,
        computo = salidaReal?.let { Calculo.calcular(Jornada.porNombre(jornadaNombre), fechaIngreso, ingresoReal, it, ajustes) },
    )
}

private fun WorkerEntity.toDomain() = Trabajador(
    id = id,
    codigo = codigo,
    apellidos = apellidos,
    nombres = nombres,
    tipoDocumento = TipoDocumento.valueOf(tipoDocumento),
    numeroDocumento = numeroDocumento,
    celular = celular,
    celularWhatsapp = celularWhatsapp,
    correo = correo,
    especialidad = especialidad,
    rango = rango?.let(Rango::valueOf),
    estado = EstadoRegistro.valueOf(estado),
)

private fun Trabajador.toEntity() = WorkerEntity(
    id = id,
    codigo = codigo,
    apellidos = apellidos,
    nombres = nombres,
    tipoDocumento = tipoDocumento.name,
    numeroDocumento = numeroDocumento,
    celular = celular,
    celularWhatsapp = celularWhatsapp,
    correo = correo,
    especialidad = especialidad,
    rango = rango?.name,
    estado = estado.name,
)

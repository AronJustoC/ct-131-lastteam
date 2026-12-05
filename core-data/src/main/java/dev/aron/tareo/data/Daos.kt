package dev.aron.tareo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime

@Dao
interface WorkerDao {
    @Insert
    suspend fun insert(worker: WorkerEntity): Long

    @Update
    suspend fun update(worker: WorkerEntity)

    @Query("SELECT * FROM trabajadores ORDER BY apellidos, nombres")
    fun getAll(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM trabajadores WHERE id = :id")
    suspend fun getById(id: Long): WorkerEntity?

    @Query(
        "SELECT * FROM trabajadores WHERE nombres LIKE '%' || :texto || '%' " +
            "OR apellidos LIKE '%' || :texto || '%' OR numeroDocumento LIKE '%' || :texto || '%' OR codigo LIKE '%' || :texto || '%' " +
            "ORDER BY apellidos, nombres",
    )
    fun buscar(texto: String): Flow<List<WorkerEntity>>
}

@Dao
interface AttendanceDao {
    @Insert
    suspend fun insert(attendance: AttendanceEntity): Long

    @Query("UPDATE asistencias SET salidaReal = :salida, evidenciaSalida = :evidencia WHERE id = :id")
    suspend fun actualizarSalida(id: Long, salida: LocalDateTime, evidencia: String?)

    @Query("SELECT * FROM asistencias WHERE fechaIngreso = :fecha ORDER BY ingresoReal")
    fun getByFecha(fecha: LocalDate): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM asistencias WHERE id = :id")
    suspend fun getById(id: Long): AttendanceEntity?

    @Query("SELECT * FROM asistencias WHERE fechaIngreso = :fecha ORDER BY ingresoReal")
    suspend fun getByFechaOnce(fecha: LocalDate): List<AttendanceEntity>

    /** Turno sin salida registrada. */
    @Query(
        "SELECT * FROM asistencias WHERE trabajadorId = :trabajadorId AND salidaReal IS NULL " +
            "ORDER BY ingresoReal DESC LIMIT 1",
    )
    suspend fun getAbiertaPorTrabajador(trabajadorId: Long): AttendanceEntity?

    @Query(
        "SELECT * FROM asistencias WHERE trabajadorId = :trabajadorId " +
            "AND fechaIngreso BETWEEN :desde AND :hasta ORDER BY fechaIngreso",
    )
    suspend fun getByTrabajadorEntre(trabajadorId: Long, desde: LocalDate, hasta: LocalDate): List<AttendanceEntity>
}

@Dao
interface EppDao {
    @Insert
    suspend fun insertAll(items: List<EppIncidentEntity>)

    @Query("SELECT * FROM incidencias_epp WHERE asistenciaId = :asistenciaId")
    suspend fun porAsistencia(asistenciaId: Long): List<EppIncidentEntity>
}

@Dao
interface RostroDao {
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsert(rostro: RostroEntity)

    @Query("SELECT * FROM rostros WHERE trabajadorId = :trabajadorId ORDER BY id")
    suspend fun porTrabajador(trabajadorId: Long): List<RostroEntity>
}

package dev.aron.tareo.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import dev.aron.tareo.domain.EstadoAlerta
import dev.aron.tareo.domain.MAX_COMENTARIO_DISCONFORMIDAD
import dev.aron.tareo.domain.MotivoDisconformidad
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDateTime

@Entity(
    tableName = "disconformidades",
    foreignKeys = [
        ForeignKey(
            entity = AttendanceEntity::class,
            parentColumns = ["id"],
            childColumns = ["asistenciaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("asistenciaId")],
)
data class DisconformidadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val asistenciaId: Long,
    val motivo: String,
    val comentario: String,
    val fecha: LocalDateTime,
    val estado: String,
)

@Entity(
    tableName = "historial_alertas",
    foreignKeys = [
        ForeignKey(
            entity = DisconformidadEntity::class,
            parentColumns = ["id"],
            childColumns = ["alertaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("alertaId")],
)
data class CambioAlertaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alertaId: Long,
    val anterior: String,
    val nuevo: String,
    val responsable: String,
    val fecha: LocalDateTime,
)

data class FilaDisconformidad(
    val id: Long,
    val persona: String,
    val motivo: String,
    val comentario: String,
    val fecha: LocalDateTime,
    val estado: String,
)

data class Alerta(
    val id: Long,
    val persona: String,
    val motivo: MotivoDisconformidad,
    val comentario: String,
    val fecha: LocalDateTime,
    val estado: EstadoAlerta,
    val historial: List<CambioAlerta>,
)

data class CambioAlerta(
    val anterior: EstadoAlerta,
    val nuevo: EstadoAlerta,
    val responsable: String,
    val fecha: LocalDateTime,
)

@Dao
abstract class DisconformidadDao {
    @Query(
        """
        SELECT d.id, t.nombres || ' ' || t.apellidos AS persona, d.motivo,
               d.comentario, d.fecha, d.estado
        FROM disconformidades d
        INNER JOIN asistencias a ON a.id = d.asistenciaId
        INNER JOIN trabajadores t ON t.id = a.trabajadorId
        ORDER BY d.fecha DESC, d.id DESC
        """,
    )
    abstract fun observar(): Flow<List<FilaDisconformidad>>

    @Query("SELECT * FROM historial_alertas ORDER BY fecha DESC, id DESC")
    abstract fun observarHistorial(): Flow<List<CambioAlertaEntity>>

    @Insert
    abstract suspend fun insertar(entidad: DisconformidadEntity): Long

    @Query("SELECT estado FROM disconformidades WHERE id = :id")
    protected abstract suspend fun estado(id: Long): String?

    @Query("UPDATE disconformidades SET estado = :estado WHERE id = :id")
    protected abstract suspend fun actualizar(id: Long, estado: String)

    @Insert
    protected abstract suspend fun registrarCambio(cambio: CambioAlertaEntity)

    @Transaction
    open suspend fun cambiarEstado(id: Long, nuevo: String, responsable: String, fecha: LocalDateTime) {
        val anterior = estado(id) ?: return
        if (anterior == nuevo) return
        actualizar(id, nuevo)
        registrarCambio(
            CambioAlertaEntity(
                alertaId = id,
                anterior = anterior,
                nuevo = nuevo,
                responsable = responsable,
                fecha = fecha,
            ),
        )
    }
}

class DisconformidadRepository(private val dao: DisconformidadDao) {
    fun observar(): Flow<List<Alerta>> = combine(dao.observar(), dao.observarHistorial()) { filas, cambios ->
        val historialPorAlerta = cambios.groupBy { it.alertaId }
        filas.map { fila ->
            Alerta(
                fila.id,
                fila.persona,
                MotivoDisconformidad.valueOf(fila.motivo),
                fila.comentario,
                fila.fecha,
                EstadoAlerta.valueOf(fila.estado),
                historialPorAlerta[fila.id].orEmpty().map { cambio ->
                    CambioAlerta(
                        EstadoAlerta.valueOf(cambio.anterior),
                        EstadoAlerta.valueOf(cambio.nuevo),
                        cambio.responsable,
                        cambio.fecha,
                    )
                },
            )
        }
    }

    suspend fun reportar(
        asistenciaId: Long,
        motivo: MotivoDisconformidad,
        comentario: String,
        fecha: LocalDateTime,
    ) {
        require(comentario.length <= MAX_COMENTARIO_DISCONFORMIDAD)
        dao.insertar(
            DisconformidadEntity(
                asistenciaId = asistenciaId,
                motivo = motivo.name,
                comentario = comentario.trim(),
                fecha = fecha,
                estado = EstadoAlerta.REPORTADA.name,
            ),
        )
    }

    suspend fun cambiarEstado(id: Long, estado: EstadoAlerta, responsable: String, fecha: LocalDateTime) {
        require(responsable.isNotBlank())
        dao.cambiarEstado(id, estado.name, responsable.trim(), fecha)
    }
}

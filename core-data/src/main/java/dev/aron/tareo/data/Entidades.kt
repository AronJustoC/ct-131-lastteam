package dev.aron.tareo.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "trabajadores",
    indices = [Index(value = ["tipoDocumento", "numeroDocumento"], unique = true)],
)
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val apellidos: String,
    val nombres: String,
    val tipoDocumento: String,
    val numeroDocumento: String,
    val celular: String,
    val celularWhatsapp: Boolean,
    val correo: String,
    val especialidad: String,
    val rango: String?,
    val estado: String,
)

@Entity(
    tableName = "asistencias",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trabajadorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("fechaIngreso"), Index(value = ["trabajadorId", "salidaReal"])],
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val obra: String,
    val fechaIngreso: LocalDate,
    val ingresoReal: LocalDateTime,
    val salidaReal: LocalDateTime?,
    val evidenciaIngreso: String?,
    val evidenciaSalida: String?,
    @ColumnInfo(defaultValue = "Diurna") val jornadaNombre: String = "Diurna",
    /** Hora programada (referencia); la hora real nunca se modifica. */
    val ingresoProgramado: LocalDateTime? = null,
    val salidaProgramada: LocalDateTime? = null,
    /** CONFIRMADO | PROVISIONAL | OBSERVADO. */
    @ColumnInfo(defaultValue = "CONFIRMADO") val estado: String = "CONFIRMADO",
)

/** Verificación de EPP de un movimiento: CASCO | MANGA_LARGA | CALZADO. */
@Entity(
    tableName = "incidencias_epp",
    foreignKeys = [
        ForeignKey(
            entity = AttendanceEntity::class,
            parentColumns = ["id"],
            childColumns = ["asistenciaId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("asistenciaId")],
)
data class EppIncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val asistenciaId: Long,
    val elemento: String,
    /** DETECTADO | NO_DETECTADO | PENDIENTE_MANUAL | INCUMPLIMIENTO_CONFIRMADO. */
    val estado: String,
    val nota: String?,
)

/** Excepción dictada (refrigerio, retiro, horas extra). Ambigua = PENDIENTE, no se aplica sola. */
@Entity(
    tableName = "excepciones",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trabajadorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = AttendanceEntity::class,
            parentColumns = ["id"],
            childColumns = ["asistenciaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["trabajadorId", "fecha"]), Index("asistenciaId"), Index("fecha")],
)
data class ExceptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long?,
    val fecha: LocalDate,
    val textoOriginal: String,
    val interpretacion: String?,
    /** PROPUESTA | PENDIENTE | APLICADA | DESCARTADA. */
    @ColumnInfo(defaultValue = "PENDIENTE") val estado: String = "PENDIENTE",
    val asistenciaId: Long? = null,
    @ColumnInfo(defaultValue = "") val persona: String = "",
    val creada: LocalDateTime? = null,
    val tipo: String? = null,
    val minutos: Int? = null,
    val hora: String? = null,
)

@Entity(
    tableName = "rostros",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trabajadorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["trabajadorId", "tipo"], unique = true)],
)
data class RostroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val tipo: String,
    val ruta: String,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val embedding: ByteArray? = null,
)

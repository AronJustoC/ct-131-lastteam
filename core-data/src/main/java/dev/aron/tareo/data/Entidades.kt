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
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trabajadorId")],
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
)

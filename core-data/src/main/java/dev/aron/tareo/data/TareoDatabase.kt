package dev.aron.tareo.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        WorkerEntity::class, AttendanceEntity::class, EppIncidentEntity::class, RostroEntity::class,
        ExceptionEntity::class, DisconformidadEntity::class, CambioAlertaEntity::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class TareoDatabase : RoomDatabase() {
    abstract fun workerDao(): WorkerDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun eppDao(): EppDao
    abstract fun disconformidadDao(): DisconformidadDao
    abstract fun excepcionDao(): ExcepcionDao
    abstract fun rostroDao(): RostroDao
}

package dev.aron.tareo.data.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.DisconformidadRepository
import dev.aron.tareo.data.ExcepcionRepository
import dev.aron.tareo.data.MIGRATION_2_3
import dev.aron.tareo.data.MIGRATION_3_4
import dev.aron.tareo.data.MIGRATION_4_5
import dev.aron.tareo.data.RoomRostroRepositorio
import dev.aron.tareo.domain.RostroRepositorio
import dev.aron.tareo.data.RoomAsistenciaRepositorio
import dev.aron.tareo.data.RoomEppRepositorio
import dev.aron.tareo.data.RoomTrabajadorRepositorio
import dev.aron.tareo.data.RoomWorkerRepository
import dev.aron.tareo.data.TareoDatabase
import dev.aron.tareo.data.WorkerRepository
import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.EppRepositorio
import dev.aron.tareo.domain.TrabajadorRepositorio
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): TareoDatabase =
        Room.databaseBuilder(context, TareoDatabase::class.java, "tareo.db")
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()

    @Provides @Singleton
    fun workerRepository(db: TareoDatabase): WorkerRepository = RoomWorkerRepository(db.workerDao())

    @Provides @Singleton
    fun attendanceRepository(db: TareoDatabase): AttendanceRepository =
        AttendanceRepository(db.attendanceDao(), db.excepcionDao())

    @Provides @Singleton
    fun excepcionRepository(db: TareoDatabase): ExcepcionRepository = ExcepcionRepository(db.excepcionDao())

    @Provides @Singleton
    fun disconformidadRepository(db: TareoDatabase): DisconformidadRepository =
        DisconformidadRepository(db.disconformidadDao())

    @Provides @Singleton
    fun trabajadorRepositorio(repo: WorkerRepository): TrabajadorRepositorio = RoomTrabajadorRepositorio(repo)

    @Provides @Singleton
    fun asistenciaRepositorio(repo: AttendanceRepository, db: TareoDatabase): AsistenciaRepositorio =
        RoomAsistenciaRepositorio(repo, db.attendanceDao())

    @Provides @Singleton
    fun eppRepositorio(db: TareoDatabase): EppRepositorio = RoomEppRepositorio(db.eppDao())

    @Provides @Singleton
    fun rostroRepositorio(db: TareoDatabase): RostroRepositorio = RoomRostroRepositorio(db.rostroDao())
}

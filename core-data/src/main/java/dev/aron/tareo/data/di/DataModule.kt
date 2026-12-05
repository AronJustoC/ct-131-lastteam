package dev.aron.tareo.data.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.MIGRATION_2_3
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
            // App de demo sin datos reales: se recrea la base al subir de versión.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides @Singleton
    fun workerRepository(db: TareoDatabase): WorkerRepository = RoomWorkerRepository(db.workerDao())

    @Provides @Singleton
    fun attendanceRepository(db: TareoDatabase): AttendanceRepository = AttendanceRepository(db.attendanceDao())

    @Provides @Singleton
    fun trabajadorRepositorio(repo: WorkerRepository): TrabajadorRepositorio = RoomTrabajadorRepositorio(repo)

    @Provides @Singleton
    fun asistenciaRepositorio(repo: AttendanceRepository, db: TareoDatabase): AsistenciaRepositorio =
        RoomAsistenciaRepositorio(repo, db.attendanceDao())

    @Provides @Singleton
    fun eppRepositorio(db: TareoDatabase): EppRepositorio = RoomEppRepositorio(db.eppDao())
}

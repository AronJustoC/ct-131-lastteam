package dev.aron.tareo

import android.app.Application
import android.content.Context
import androidx.room.Room
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.TareoDatabase
import dev.aron.tareo.data.WorkerRepository

class AppContainer(context: Context) {
    private val db = Room.databaseBuilder(context, TareoDatabase::class.java, "tareo.db")
        // App de demo sin datos reales: se recrea la base al subir de versión.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
    val trabajadores = WorkerRepository(db.workerDao())
    val asistencias = AttendanceRepository(db.attendanceDao())
}

class TareoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

package dev.aron.tareo

import android.app.Application
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.SyncClient
import dev.aron.tareo.data.SyncPreferencias
import dev.aron.tareo.data.TareoDatabase
import dev.aron.tareo.data.WorkerRepository
import dev.aron.tareo.ui.FilaCierre
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltAndroidApp
class TareoApp : Application() {
    @Inject lateinit var db: Lazy<TareoDatabase>
    @Inject lateinit var workerRepository: WorkerRepository
    @Inject lateinit var attendanceRepository: AttendanceRepository

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEMO_MODE) {
            CoroutineScope(Dispatchers.IO).launch { DemoSeed.sembrarUnaVez(this@TareoApp, db.get()) }
        }
        iniciarAutoSincronizacionBot()
    }

    /**
     * Observa cambios en Room y sincroniza silenciosamente con la API del bot de Telegram
     * siempre que haya una URL configurada y conexión disponible (sin afectar el modo offline).
     */
    private fun iniciarAutoSincronizacionBot() {
        val hoy = if (BuildConfig.DEMO_MODE) LocalDate.of(2026, 12, 5) else LocalDate.now()
        syncScope.launch {
            combine(
                workerRepository.todos(),
                attendanceRepository.porFecha(hoy),
            ) { trabajadores, asistencias ->
                asistencias.mapNotNull { a ->
                    trabajadores.find { it.id == a.trabajadorId }?.let { FilaCierre(it, a) }
                }
            }.collectLatest { filas ->
                if (filas.isEmpty()) return@collectLatest
                val url = SyncPreferencias.obtenerUrl(this@TareoApp)
                if (url.isBlank()) return@collectLatest
                delay(1_200)
                SyncClient.subirCierreAlBot(
                    baseUrl = url,
                    fecha = hoy.toString(),
                    filas = filas,
                    apiKey = SyncPreferencias.obtenerApiKey(this@TareoApp),
                    notificarTelegram = false,
                )
            }
        }
    }
}

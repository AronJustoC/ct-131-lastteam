package dev.aron.tareo.demo

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.room.withTransaction
import dagger.hilt.android.AndroidEntryPoint
import dev.aron.tareo.data.AttendanceEntity
import dev.aron.tareo.data.TareoDatabase
import dev.aron.tareo.data.WorkerEntity
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.Rango
import dev.aron.tareo.domain.TipoDocumento
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class ReinicioDemoReceiver : BroadcastReceiver() {
    @Inject lateinit var db: TareoDatabase

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "dev.aron.tareo.demo.REINICIAR") return
        val resultado = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reiniciar()
                resultado.resultCode = Activity.RESULT_OK
            } catch (_: Exception) {
                resultado.resultCode = Activity.RESULT_CANCELED
            } finally {
                resultado.finish()
            }
        }
    }

    private suspend fun reiniciar() = db.withTransaction {
        val sql = db.openHelper.writableDatabase
        sql.execSQL("DELETE FROM excepciones")
        sql.execSQL("DELETE FROM incidencias_epp")
        sql.execSQL("DELETE FROM asistencias")
        sql.execSQL("DELETE FROM trabajadores")
        val trabajadores = db.workerDao()
        val ana = trabajadores.insert(persona(1, "Ana", "Torres", "Obras civiles", Rango.OFICIAL))
        trabajadores.insert(persona(2, "Luis", "Ramos", "Drywall", Rango.AYUDANTE))
        trabajadores.insert(persona(3, "César", "Quispe", "Carpintería", Rango.OPERARIO))
        trabajadores.insert(persona(4, "Marco", "Díaz", "Pintura", Rango.OFICIAL))
        val comienzo = LocalDate.of(2026, 11, 30)
        val jornada = Jornada.NOCTURNA_B
        // Tres turnos de ocho horas y uno de seis dejan las 30 h previas de Ana.
        listOf(8L, 8L, 8L, 6L).forEachIndexed { indice, horas ->
            val fecha = comienzo.plusDays(indice.toLong())
            val ingreso = fecha.atTime(jornada.inicio)
            db.attendanceDao().insert(
                AttendanceEntity(
                    trabajadorId = ana,
                    obra = "Tai Loy",
                    fechaIngreso = fecha,
                    ingresoReal = ingreso,
                    salidaReal = ingreso.plusHours(horas),
                    evidenciaIngreso = null,
                    evidenciaSalida = null,
                    jornadaNombre = jornada.nombre,
                ),
            )
        }
    }

    private fun persona(n: Int, nombre: String, apellido: String, especialidad: String, rango: Rango) =
        WorkerEntity(
            codigo = "DEMO-$n",
            apellidos = apellido,
            nombres = nombre,
            tipoDocumento = TipoDocumento.CARNET_EXTRANJERIA.name,
            numeroDocumento = "DEMO00$n",
            celular = "",
            celularWhatsapp = false,
            correo = "",
            especialidad = especialidad,
            rango = rango.name,
            estado = EstadoRegistro.CONFIRMADO.name,
        )
}

package dev.aron.tareo

import android.content.Context
import androidx.room.withTransaction
import dev.aron.tareo.data.AttendanceEntity
import dev.aron.tareo.data.ExceptionEntity
import dev.aron.tareo.data.TareoDatabase
import dev.aron.tareo.data.WorkerEntity
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.Rango
import dev.aron.tareo.domain.TipoDocumento
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Datos 100 % ficticios del flavor demo. Solo corre una vez (marca en SharedPreferences). Sin rostros. */
object DemoSeed {
    private const val OBRA = "Obra Demo"
    private val HOY = LocalDate.of(2026, 12, 5)

    suspend fun sembrarUnaVez(context: Context, db: TareoDatabase) {
        val prefs = context.getSharedPreferences("demo", Context.MODE_PRIVATE)
        if (prefs.getBoolean("sembrado", false)) return
        db.withTransaction {
            val ids = TRABAJADORES.mapIndexed { i, t ->
                db.workerDao().insert(
                    WorkerEntity(
                        codigo = "DEMO-${i + 1}", apellidos = t.apellidos, nombres = t.nombres,
                        tipoDocumento = TipoDocumento.DNI.name, numeroDocumento = "9000000${i + 1}",
                        celular = "90000000${i + 1}", celularWhatsapp = i % 2 == 0, correo = "",
                        especialidad = t.especialidad, rango = t.rango.name,
                        estado = if (t.provisional) EstadoRegistro.PROVISIONAL.name else EstadoRegistro.CONFIRMADO.name,
                    ),
                )
            }
            suspend fun turno(i: Int, fecha: LocalDate, ingreso: String, salida: String?): Long =
                db.attendanceDao().insert(
                    AttendanceEntity(
                        trabajadorId = ids[i], obra = OBRA, fechaIngreso = fecha,
                        ingresoReal = fecha.atTime(LocalTime.parse(ingreso)),
                        salidaReal = salida?.let { fecha.atTime(LocalTime.parse(it)) },
                        evidenciaIngreso = null, evidenciaSalida = null, jornadaNombre = Jornada.DIURNA.nombre,
                    ),
                )
            suspend fun excepcion(i: Int, asistencia: Long?, estado: String, texto: String, tipo: String?, min: Int?) =
                db.excepcionDao().poner(
                    listOf(
                        ExceptionEntity(
                            trabajadorId = ids[i], fecha = HOY, textoOriginal = texto, interpretacion = texto,
                            estado = estado, asistenciaId = asistencia, persona = TRABAJADORES[i].nombres,
                            creada = LocalDateTime.of(HOY, LocalTime.of(17, 30)), tipo = tipo, minutos = min,
                        ),
                    ),
                )

            // Semana en curso (lun 30-nov a vie 4-dic): Ana y Luis. El miércoles de Ana son 7 h 48 min = 7.80 h.
            for (d in 0L..4L) {
                val f = LocalDate.of(2026, 11, 30).plusDays(d)
                turno(0, f, "07:28", if (d == 2L) "16:18" else "17:00")
                turno(1, f, "07:30", "17:02")
            }
            // Hoy, sábado 5-dic.
            turno(0, HOY, "07:29", "17:00") // completa
            turno(1, HOY, "07:45", "17:00") // tardanza (15 min)
            turno(2, HOY, "07:30", null) // abierta
            val refri = turno(3, HOY, "07:30", "17:00")
            excepcion(3, refri, "APLICADA", "Refrigerio de 45 minutos", "REFRIGERIO", 45)
            val extra = turno(4, HOY, "07:30", "19:00")
            excepcion(4, extra, "APLICADA", "Dos horas extra", "HORAS_EXTRA", 120)
            turno(5, HOY, "07:32", "17:03")
            turno(6, HOY, "07:30", "17:00")
            excepcion(6, null, "PENDIENTE", "Salió un rato más temprano, confirmar cuánto", null, null)
        }
        prefs.edit().putBoolean("sembrado", true).apply()
    }

    private class T(val nombres: String, val apellidos: String, val especialidad: String, val rango: Rango, val provisional: Boolean = false)

    private val TRABAJADORES = listOf(
        T("Ana", "Torres Demo", "Obras civiles", Rango.OFICIAL),
        T("Luis", "Ramos Demo", "Drywall", Rango.AYUDANTE),
        T("César", "Quispe Demo", "Pintura", Rango.OPERARIO),
        T("Marco", "Díaz Demo", "Instalaciones eléctricas", Rango.CAPATAZ),
        T("Rosa", "Vega Demo", "Obras civiles", Rango.OPERARIO),
        T("Julio", "Paredes Demo", "Drywall", Rango.OFICIAL),
        T("Elena", "Cruz Demo", "Pintura", Rango.AYUDANTE, provisional = true),
    )
}

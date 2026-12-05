package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.EppRepositorio
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.TrabajadorRepositorio
import java.time.LocalDate

data class ResumenJornada(
    val fecha: LocalDate,
    val asistencias: Int,
    /** Registros provisionales: se cuentan, no bloquean el cierre. */
    val provisionales: Int,
    val incumplimientosEpp: Int,
)

/** Cierra el día solo si todos los turnos tienen salida. No inventa horas de salida. */
class CerrarJornada(
    private val asistencias: AsistenciaRepositorio,
    private val trabajadores: TrabajadorRepositorio,
    private val epp: EppRepositorio,
) {
    // ponytail: el cierre no se persiste (no hay tabla); solo valida y resume. Agregar estado de cierre si se necesita bloquear ediciones.
    suspend operator fun invoke(fecha: LocalDate): Resultado<ResumenJornada> {
        val dia = asistencias.porFecha(fecha)
        val abiertas = dia.filter { it.salidaReal == null }
        if (abiertas.isNotEmpty()) return fallo(ErrorTareo.SalidasPendientes(fecha, abiertas.map { it.id }))
        val provisionales = dia.count { trabajadores.obtener(it.trabajadorId)?.estado == EstadoRegistro.PROVISIONAL }
        val incumplimientos = dia.sumOf { a ->
            epp.porAsistencia(a.id).count { it.estado == EstadoEpp.INCUMPLIMIENTO_CONFIRMADO }
        }
        return Resultado.Ok(ResumenJornada(fecha, dia.size, provisionales, incumplimientos))
    }
}

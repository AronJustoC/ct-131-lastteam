package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.EppRepositorio
import dev.aron.tareo.domain.VerificacionEpp

/** Solo guarda estados de EPP. No toca la asistencia: ni horas ni cómputo cambian, sea cual sea el estado. */
class GuardarVerificacionEpp(
    private val asistencias: AsistenciaRepositorio,
    private val epp: EppRepositorio,
) {
    suspend operator fun invoke(asistenciaId: Long, verificaciones: List<VerificacionEpp>): Resultado<Unit> {
        if (asistencias.obtener(asistenciaId) == null) return fallo(ErrorTareo.AsistenciaNoEncontrada)
        epp.guardar(verificaciones.map { it.copy(asistenciaId = asistenciaId) })
        return Resultado.Ok(Unit)
    }
}

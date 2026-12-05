package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.Jornada
import java.time.LocalDateTime

data class IngresoRegistrado(val asistenciaId: Long, val comprobante: Comprobante)

class RegistrarIngreso(private val asistencias: AsistenciaRepositorio) {
    /** [identificacion] null = nadie confirmado: se rechaza. La hora real se guarda tal cual. */
    suspend operator fun invoke(
        identificacion: Identificacion?,
        obra: String,
        ingresoReal: LocalDateTime,
        jornada: Jornada = Jornada.DIURNA,
        evidencia: String? = null,
    ): Resultado<IngresoRegistrado> {
        identificacion ?: return fallo(ErrorTareo.IngresoSinIdentificacion)
        val t = identificacion.trabajador
        if (asistencias.abierta(t.id) != null) return fallo(ErrorTareo.IngresoYaAbierto)
        val id = asistencias.registrarIngreso(t.id, obra, ingresoReal, jornada, evidencia)
        return Resultado.Ok(IngresoRegistrado(id, Comprobante.generar(t, obra, ingresoReal, evidencia = evidencia)))
    }
}

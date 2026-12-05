package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.Jornada
import java.time.LocalDateTime

data class SalidaRegistrada(val asistenciaId: Long, val comprobante: Comprobante)

class RegistrarSalida(private val asistencias: AsistenciaRepositorio) {
    /** Exige un ingreso abierto del mismo día (o del día anterior si la jornada cruza medianoche). */
    suspend operator fun invoke(
        identificacion: Identificacion?,
        salidaReal: LocalDateTime,
        jornada: Jornada = Jornada.DIURNA,
        evidencia: String? = null,
    ): Resultado<SalidaRegistrada> {
        identificacion ?: return fallo(ErrorTareo.IngresoSinIdentificacion)
        val t = identificacion.trabajador
        val abierta = asistencias.abierta(t.id) ?: return fallo(ErrorTareo.SalidaSinIngresoDelDia)
        val hoy = salidaReal.toLocalDate()
        val cruzaMedianoche = jornada.fin.isBefore(jornada.inicio)
        val mismoDia = abierta.fechaIngreso == hoy || (cruzaMedianoche && abierta.fechaIngreso == hoy.minusDays(1))
        if (!mismoDia) return fallo(ErrorTareo.SalidaSinIngresoDelDia)
        asistencias.registrarSalida(abierta.id, salidaReal, evidencia)
        val computo = dev.aron.tareo.domain.Calculo.calcular(jornada, abierta.fechaIngreso, abierta.ingresoReal, salidaReal)
        return Resultado.Ok(
            SalidaRegistrada(
                abierta.id,
                Comprobante.generar(t, abierta.obra, abierta.ingresoReal, salidaReal, computo.horasDecimal.toPlainString(), evidencia),
            ),
        )
    }
}

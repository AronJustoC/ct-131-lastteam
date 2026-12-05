package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.TrabajadorRepositorio
import dev.aron.tareo.domain.Validadores
import dev.aron.tareo.domain.normalizarDocumento
import java.time.LocalDateTime

data class RegistroProvisional(val trabajadorId: Long, val ingreso: IngresoRegistrado)

/** Crea al trabajador con datos mínimos y registra su ingreso en el mismo paso: el tareo no se detiene. */
class CrearRegistroProvisional(
    private val trabajadores: TrabajadorRepositorio,
    private val registrarIngreso: RegistrarIngreso,
) {
    suspend operator fun invoke(
        tipoDocumento: TipoDocumento,
        numeroDocumento: String,
        obra: String,
        ingresoReal: LocalDateTime,
        nombres: String = "",
        jornada: Jornada = Jornada.DIURNA,
        evidencia: String? = null,
    ): Resultado<RegistroProvisional> {
        Validadores.documento(tipoDocumento, numeroDocumento)?.let { return fallo(ErrorTareo.DatoInvalido(it)) }
        val doc = normalizarDocumento(tipoDocumento, numeroDocumento)
        val nuevo = Trabajador(
            codigo = "PROV-$doc", apellidos = "", nombres = nombres.trim(),
            tipoDocumento = tipoDocumento, numeroDocumento = doc,
            celular = "", celularWhatsapp = false, correo = "", especialidad = "", rango = null,
            estado = EstadoRegistro.PROVISIONAL,
        )
        val id = when (val r = trabajadores.registrar(nuevo)) {
            is ResultadoRegistro.Ok -> r.id
            ResultadoRegistro.DocumentoDuplicado -> return fallo(ErrorTareo.DocumentoDuplicado)
        }
        val ident = Identificacion(nuevo.copy(id = id))
        return when (val ing = registrarIngreso(ident, obra, ingresoReal, jornada, evidencia)) {
            is Resultado.Ok -> Resultado.Ok(RegistroProvisional(id, ing.valor))
            is Resultado.Fallo -> ing
        }
    }
}

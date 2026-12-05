package dev.aron.tareo.domain.casos

import java.time.LocalDate

sealed class ErrorTareo(val mensaje: String) {
    data object IngresoSinIdentificacion : ErrorTareo("Confirma la identidad del trabajador antes de registrar el ingreso")
    data object SalidaSinIngresoDelDia : ErrorTareo("No hay un ingreso del mismo día para registrar la salida")
    data object IngresoYaAbierto : ErrorTareo("El trabajador ya tiene un ingreso sin salida")
    data object TrabajadorNoEncontrado : ErrorTareo("Trabajador no encontrado")
    data object AsistenciaNoEncontrada : ErrorTareo("Asistencia no encontrada")
    data object DocumentoDuplicado : ErrorTareo("Ya existe un trabajador con ese documento")
    data class DatoInvalido(val detalle: String) : ErrorTareo(detalle)
    data class SalidasPendientes(val fecha: LocalDate, val asistenciaIds: List<Long>) :
        ErrorTareo("Hay ${asistenciaIds.size} turno(s) sin salida el $fecha")
}

sealed interface Resultado<out T> {
    data class Ok<T>(val valor: T) : Resultado<T>
    data class Fallo(val error: ErrorTareo) : Resultado<Nothing>
}

internal fun fallo(e: ErrorTareo) = Resultado.Fallo(e)

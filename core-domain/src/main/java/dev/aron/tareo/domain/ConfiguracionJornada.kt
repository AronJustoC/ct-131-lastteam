package dev.aron.tareo.domain

import java.time.LocalTime
import java.time.format.DateTimeParseException

/** Campos de texto del formulario "Configuración de jornada" (HH:mm; refrigerio y sábado opcionales). */
data class ConfiguracionJornada(
    val inicio: String = "07:30",
    val fin: String = "17:00",
    val refrigerioInicio: String = "12:00",
    val refrigerioFin: String = "13:00",
    val sabadoInicio: String = "07:30",
    val sabadoFin: String = "13:00",
    val toleranciaMin: String = "5",
) {
    /** Reutiliza [ValidacionJornada]: lun–vie (5 días) + sábado opcional deben sumar 48 h. */
    fun validar(): ValidacionJornada.Resultado {
        fun hora(s: String): LocalTime? = try { LocalTime.parse(s.trim()) } catch (e: DateTimeParseException) { null }
        fun invalido(msg: String) = ValidacionJornada.Resultado(false, 0L, 0.0, msg)

        val ini = hora(inicio); val fi = hora(fin)
        if (ini == null || fi == null) return invalido("Usa el formato HH:mm en inicio y fin de jornada")
        val ri = hora(refrigerioInicio); val rf = hora(refrigerioFin)
        if ((refrigerioInicio.isNotBlank() || refrigerioFin.isNotBlank()) && (ri == null || rf == null)) {
            return invalido("Usa el formato HH:mm en el refrigerio o déjalo vacío")
        }
        val tol = toleranciaMin.trim().toLongOrNull()
        if (tol == null || tol < 0L) return invalido("La tolerancia debe ser un número de minutos")

        val semana = Jornada("Lun–vie", ini, fi, ri, rf, tol)
        val bloques = mutableListOf(ValidacionJornada.BloqueSemanal(semana, 5))
        if (sabadoInicio.isNotBlank() || sabadoFin.isNotBlank()) {
            val si = hora(sabadoInicio); val sf = hora(sabadoFin)
            if (si == null || sf == null) return invalido("Usa el formato HH:mm en el horario del sábado o déjalo vacío")
            bloques += ValidacionJornada.BloqueSemanal(Jornada("Sábado", si, sf, toleranciaMin = tol), 1)
        }
        return ValidacionJornada.validarSemana(bloques)
    }
}

package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.Trabajador
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

/** Datos y texto que la persona puede revisar antes de compartir un comprobante. */
data class Comprobante(
    val texto: String,
    val trabajador: Trabajador,
    val correo: String,
    val whatsappDisponible: Boolean,
) {
    val seEnviara: Boolean get() = whatsappDisponible
    val mensaje: String get() = if (whatsappDisponible) "Comprobante listo para enviar" else SIN_ENVIO

    companion object {
        const val SIN_ENVIO = "No se enviará comprobante"
        const val FOTO_PENDIENTE = "FOTO_PENDIENTE"

        /** Función pura: no guarda datos ni inicia ningún envío. */
        fun generar(
            trabajador: Trabajador,
            obra: String,
            ingreso: LocalDateTime?,
            salida: LocalDateTime? = null,
            horas: String? = null,
            evidencia: String? = null,
        ): Comprobante {
            val texto = buildString {
                appendLine("COMPROBANTE DE ASISTENCIA")
                appendLine("Trabajador: ${trabajador.apellidos}, ${trabajador.nombres}")
                appendLine("Obra: $obra")
                appendLine("Fecha: ${ingreso?.toLocalDate() ?: salida?.toLocalDate() ?: "Pendiente"}")
                appendLine("Hora de ingreso: ${ingreso?.format(FECHA_HORA) ?: "Pendiente"}")
                appendLine("Hora de salida: ${salida?.format(FECHA_HORA) ?: "Pendiente"}")
                appendLine("Horas: ${horas ?: "Pendiente"}")
                append("Evidencia: ${evidencia ?: FOTO_PENDIENTE}")
            }
            return Comprobante(texto, trabajador, trabajador.correo, trabajador.celularWhatsapp)
        }

        fun para(trabajador: Trabajador): Comprobante = generar(trabajador, "Pendiente", null)
    }
}

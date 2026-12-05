package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.Trabajador

/** Sin WhatsApp verificado no hay envío: el comprobante lo marca explícitamente. */
data class Comprobante(val seEnviara: Boolean, val mensaje: String) {
    companion object {
        const val SIN_ENVIO = "No se enviará comprobante"

        fun para(t: Trabajador) =
            if (t.celularWhatsapp) Comprobante(true, "Comprobante a ${t.celular}") else Comprobante(false, SIN_ENVIO)
    }
}

package dev.aron.tareo.domain

/** Cada validador devuelve null si el valor es válido; si no, el mensaje de error. */
object Validadores {
    private val DNI = Regex("^\\d{8}$")
    // Longitud pendiente de confirmar: se asume 9 alfanuméricos.
    private val CARNET = Regex("^[A-Za-z0-9]{9}$")
    private val CELULAR = Regex("^9\\d{8}$")
    private val CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun documento(tipo: TipoDocumento, numero: String): String? {
        val n = numero.trim()
        return when (tipo) {
            TipoDocumento.DNI ->
                if (DNI.matches(n)) null else "El DNI debe tener 8 dígitos"
            TipoDocumento.CARNET_EXTRANJERIA ->
                if (CARNET.matches(n)) null else "El carné de extranjería debe tener 9 caracteres alfanuméricos"
        }
    }

    fun celular(numero: String): String? =
        if (CELULAR.matches(numero.trim())) null else "El celular debe tener 9 dígitos y empezar con 9"

    fun correo(correo: String): String? =
        if (CORREO.matches(correo.trim())) null else "Ingresa un correo válido"

    fun textoRequerido(valor: String): String? =
        if (valor.isBlank()) "Este campo es obligatorio" else null
}

package dev.aron.tareo.domain

enum class MotivoDisconformidad(val etiqueta: String) {
    INGRESO("Hora de ingreso incorrecta"),
    SALIDA("Hora de salida incorrecta"),
    TARDANZA("Tardanza incorrecta"),
    REFRIGERIO("Refrigerio incorrecto"),
    HORAS_EXTRA("Horas extra no registradas"),
    TOTAL("Total de horas incorrecto"),
    EVIDENCIA("Evidencia fotográfica incorrecta"),
    IDENTIDAD("Identidad incorrecta"),
    OTRO("Otro"),
}

enum class EstadoAlerta(val etiqueta: String) {
    SIN_OBSERVACIONES("Sin observaciones"),
    REPORTADA("Disconformidad reportada"),
    EN_REVISION("En revisión"),
    REGISTRO_CORREGIDO("Registro corregido"),
    OBSERVACION_ATENDIDA("Observación atendida"),
}

const val MAX_COMENTARIO_DISCONFORMIDAD = 300

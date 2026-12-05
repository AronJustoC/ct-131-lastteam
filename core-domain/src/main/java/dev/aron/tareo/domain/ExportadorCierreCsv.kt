package dev.aron.tareo.domain

import java.time.LocalDate

/** Una fila del cierre lista para exportar. Pura: no depende de Android. */
data class FilaCierreCsv(
    val fecha: LocalDate,
    val trabajador: Trabajador,
    val asistencia: Asistencia,
)

/** Genera el CSV de cierre con horas en decimal (7 h 48 min = 7.80) y separador decimal punto. */
object ExportadorCierreCsv {

    const val ENCABEZADO =
        "fecha,trabajador,documento,especialidad,rango,ingreso,salida,horas_decimal,tardanza_min,estado"

    fun generar(filas: List<FilaCierreCsv>): String = buildString {
        append(ENCABEZADO).append('\n')
        filas.forEach { f ->
            val a = f.asistencia
            val campos = listOf(
                f.fecha.toString(),
                "${f.trabajador.apellidos}, ${f.trabajador.nombres}",
                f.trabajador.numeroDocumento,
                f.trabajador.especialidad,
                f.trabajador.rango?.name ?: "",
                a.ingresoReal.toString(),
                a.salidaReal?.toString() ?: "",
                a.computo?.horasDecimal?.toPlainString() ?: "",
                a.computo?.tardanzaMin?.toString() ?: "",
                if (f.trabajador.estado == EstadoRegistro.CONFIRMADO) "completo" else "provisional",
            )
            append(campos.joinToString(",") { escapar(it) }).append('\n')
        }
    }

    fun nombreArchivo(fecha: LocalDate): String = "cierre-$fecha.csv"

    /** RFC 4180: comillas dobles y se duplican las comillas internas. */
    private fun escapar(valor: String): String = "\"" + valor.replace("\"", "\"\"") + "\""
}

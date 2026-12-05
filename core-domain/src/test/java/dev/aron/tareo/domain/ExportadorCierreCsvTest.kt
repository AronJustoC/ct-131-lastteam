package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ExportadorCierreCsvTest {

    private val fecha = LocalDate.of(2026, 12, 5)

    private fun trabajador(
        apellidos: String = "Pérez",
        nombres: String = "Ana",
        estado: EstadoRegistro = EstadoRegistro.CONFIRMADO,
    ) = Trabajador(
        codigo = "TR-0001",
        apellidos = apellidos,
        nombres = nombres,
        tipoDocumento = TipoDocumento.DNI,
        numeroDocumento = "12345678",
        celular = "999999999",
        celularWhatsapp = false,
        correo = "ana@example.com",
        especialidad = "Obras civiles",
        rango = Rango.OPERARIO,
        estado = estado,
    )

    private fun computo(minutos: Long, tardanza: Long = 0): Computo {
        val base = LocalDateTime.of(2026, 12, 5, 7, 30)
        return Computo(
            programadoIngreso = base,
            programadoSalida = base.plusHours(9),
            computableIngreso = base,
            computableSalida = base.plusMinutes(minutos),
            tardanzaMin = tardanza,
            refrigerioMin = 0,
            ordinariosMin = minutos,
        )
    }

    private fun asistencia(salida: LocalDateTime?, c: Computo?) = Asistencia(
        trabajadorId = 1,
        obra = "Obra Norte",
        fechaIngreso = fecha,
        ingresoReal = LocalDateTime.of(2026, 12, 5, 7, 30),
        salidaReal = salida,
        computo = c,
    )

    @Test
    fun horasEnDecimal_468MinutosEsSiete80() {
        val csv = ExportadorCierreCsv.generar(
            listOf(
                FilaCierreCsv(
                    fecha,
                    trabajador(),
                    asistencia(LocalDateTime.of(2026, 12, 5, 15, 18), computo(468)),
                ),
            ),
        )
        assertTrue(csv.contains("\"7.80\""))
        assertTrue(!csv.contains("7.48"))
    }

    @Test
    fun nombresConComa_seEscapanEntreComillas() {
        val csv = ExportadorCierreCsv.generar(
            listOf(
                FilaCierreCsv(
                    fecha,
                    trabajador(apellidos = "Pérez, Rojas", nombres = "Ana \"la jefa\""),
                    asistencia(LocalDateTime.of(2026, 12, 5, 17, 0), computo(510)),
                ),
            ),
        )
        assertTrue(csv.contains("\"Pérez, Rojas, Ana \"\"la jefa\"\"\""))
    }

    @Test
    fun filaSinSalida_dejaSalidaHorasYTardanzaVacios() {
        val csv = ExportadorCierreCsv.generar(
            listOf(
                FilaCierreCsv(
                    fecha,
                    trabajador(estado = EstadoRegistro.PROVISIONAL),
                    asistencia(salida = null, c = null),
                ),
            ),
        )
        val linea = csv.lines()[1]
        assertTrue(linea.endsWith("\"\",\"\",\"\",\"provisional\""))
    }

    @Test
    fun nombreArchivoIncluyeLaFecha() {
        assertEquals("cierre-2026-12-05.csv", ExportadorCierreCsv.nombreArchivo(fecha))
    }
}

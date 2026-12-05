package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class ExportadorCierreXlsxTest {

    private val fecha = LocalDate.of(2026, 12, 5)

    private fun fila(apellidos: String = "Pérez"): FilaCierreCsv {
        val base = LocalDateTime.of(2026, 12, 5, 7, 30)
        val t = Trabajador(
            codigo = "TR-0001", apellidos = apellidos, nombres = "Ana",
            tipoDocumento = TipoDocumento.DNI, numeroDocumento = "12345678",
            celular = "999999999", celularWhatsapp = false, correo = "a@b.c",
            especialidad = "Obras", rango = Rango.OPERARIO, estado = EstadoRegistro.CONFIRMADO,
        )
        val c = Computo(
            programadoIngreso = base, programadoSalida = base.plusHours(9),
            computableIngreso = base, computableSalida = base.plusMinutes(468),
            tardanzaMin = 0, refrigerioMin = 0, ordinariosMin = 468,
        )
        val a = Asistencia(
            trabajadorId = 1, obra = "Obra", fechaIngreso = fecha,
            ingresoReal = base, salidaReal = base.plusMinutes(468), computo = c,
        )
        return FilaCierreCsv(fecha, t, a)
    }

    private fun entradas(bytes: ByteArray): Map<String, String> {
        val m = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            generateSequence { z.nextEntry }.forEach { m[it.name] = z.readBytes().toString(Charsets.UTF_8) }
        }
        return m
    }

    private fun parsear(xml: String) =
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

    @Test
    fun zipTieneEntradasRequeridasYXmlBienFormado() {
        val e = entradas(ExportadorCierreXlsx.generar(listOf(fila("Pérez <&> \"R\""))))
        val req = listOf(
            "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels", "xl/worksheets/sheet1.xml",
        )
        req.forEach { assertTrue("falta $it", it in e) }
        e.values.forEach { parsear(it) }
        assertTrue(e.getValue("xl/worksheets/sheet1.xml").contains("Pérez &lt;&amp;&gt; &quot;R&quot;"))
    }

    @Test
    fun horaSiete80EsNumero() {
        val doc = parsear(entradas(ExportadorCierreXlsx.generar(listOf(fila()))).getValue("xl/worksheets/sheet1.xml"))
        val celdas = doc.getElementsByTagName("row").item(1).childNodes
        val celda = celdas.item(7) as org.w3c.dom.Element
        assertEquals("", celda.getAttribute("t"))
        assertEquals(7.8, celda.textContent.toDouble(), 0.0)
    }
}

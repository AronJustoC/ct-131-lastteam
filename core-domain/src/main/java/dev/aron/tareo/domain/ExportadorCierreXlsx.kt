package dev.aron.tareo.domain

import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** XLSX mínimo (ZIP + XML) con las mismas columnas que el CSV. Puro: sin Apache POI. */
object ExportadorCierreXlsx {

    const val MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun nombreArchivo(fecha: LocalDate): String = "cierre-$fecha.xlsx"

    fun generar(filas: List<FilaCierreCsv>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun entrada(nombre: String, xml: String) {
                zip.putNextEntry(ZipEntry(nombre))
                zip.write(("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" + xml).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entrada(
                "[Content_Types].xml",
                """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
                    """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
                    """<Default Extension="xml" ContentType="application/xml"/>""" +
                    """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
                    """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
                    "</Types>",
            )
            entrada(
                "_rels/.rels",
                """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
                    "</Relationships>",
            )
            entrada(
                "xl/workbook.xml",
                """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
                    """<sheets><sheet name="Cierre" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            )
            entrada(
                "xl/_rels/workbook.xml.rels",
                """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""" +
                    "</Relationships>",
            )
            entrada("xl/worksheets/sheet1.xml", hoja(filas))
        }
        return out.toByteArray()
    }

    private fun hoja(filas: List<FilaCierreCsv>): String = buildString {
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        fila(ExportadorCierreCsv.ENCABEZADO.split(',').map { texto(it) })
        filas.forEach { f ->
            val a = f.asistencia
            fila(
                listOf(
                    texto(f.fecha.toString()),
                    texto("${f.trabajador.apellidos}, ${f.trabajador.nombres}"),
                    texto(f.trabajador.numeroDocumento),
                    texto(f.trabajador.especialidad),
                    texto(f.trabajador.rango?.name ?: ""),
                    texto(a.ingresoReal.toString()),
                    texto(a.salidaReal?.toString() ?: ""),
                    numero(a.computo?.horasDecimal?.toPlainString()),
                    numero(a.computo?.tardanzaMin?.toString()),
                    texto(if (f.trabajador.estado == EstadoRegistro.CONFIRMADO) "completo" else "provisional"),
                ),
            )
        }
        append("</sheetData></worksheet>")
    }

    private fun StringBuilder.fila(celdas: List<String>) {
        append("<row>").append(celdas.joinToString("")).append("</row>")
    }

    private fun texto(v: String) = """<c t="inlineStr"><is><t>${xml(v)}</t></is></c>"""

    private fun numero(v: String?) = if (v == null) "<c/>" else "<c><v>$v</v></c>"

    private fun xml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}

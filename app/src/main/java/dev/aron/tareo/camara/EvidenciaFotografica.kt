package dev.aron.tareo.camara

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import dev.aron.tareo.domain.Movimiento
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

internal const val LIMITE_EVIDENCIA_BYTES = 1_000_000
internal data class FotoCapturada(val imagen: Bitmap, val horaReal: LocalDateTime)

internal object EvidenciaFotografica {
    private val fechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    private val calidades = listOf(90, 78, 65, 52)

    fun orientar(jpeg: ByteArray, grados: Int): Bitmap {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, limites)
        require(limites.outWidth > 0 && limites.outHeight > 0) { "Imagen inválida" }
        val opciones = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (maxOf(limites.outWidth, limites.outHeight) / inSampleSize > 3200) inSampleSize *= 2
        }
        val original = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, opciones)
            ?: throw IOException("No fue posible leer la fotografía")
        return Bitmap.createBitmap(
            original, 0, 0, original.width, original.height,
            Matrix().apply { postRotate(grados.toFloat()) }, true,
        ).also { if (it !== original) original.recycle() }
    }

    fun guardar(
        directorio: File,
        foto: FotoCapturada,
        obra: String,
        movimiento: Movimiento,
        responsable: String,
        recorteIndividual: Rect? = null,
    ): File {
        if (!directorio.isDirectory && !directorio.mkdirs()) {
            throw IOException("No se pudo abrir el directorio de evidencias")
        }
        val id = "EV-" + UUID.randomUUID()
        val archivo = File(directorio, "$id.jpg")
        val lineas = listOf(
            "Obra: $obra",
            foto.horaReal.format(fechaHora) + " · " + movimiento.name,
            "Responsable: $responsable",
            "Evidencia: $id",
        )
        // #5 entrega el rectángulo en píxeles de la imagen orientada. Sin región, se conserva la toma individual.
        val imagen = recorteIndividual?.let { recortar(foto.imagen, it) } ?: foto.imagen
        val bytes = try {
            comprimir(imagen, lineas)
        } finally {
            if (imagen !== foto.imagen) imagen.recycle()
        }
        val temporal = File.createTempFile("ev-", ".tmp", directorio)
        try {
            temporal.writeBytes(bytes)
            if (!temporal.renameTo(archivo)) throw IOException("No se pudo guardar la evidencia privada")
        } finally {
            temporal.delete()
        }
        return archivo
    }

    private fun recortar(imagen: Bitmap, region: Rect): Bitmap {
        require(
            !region.isEmpty && region.left >= 0 && region.top >= 0 &&
                region.right <= imagen.width && region.bottom <= imagen.height,
        ) { "El recorte individual está fuera de la imagen" }
        return Bitmap.createBitmap(imagen, region.left, region.top, region.width(), region.height())
    }

    private fun comprimir(foto: Bitmap, lineas: List<String>): ByteArray {
        val mayor = maxOf(foto.width, foto.height)
        var lado = minOf(1600, mayor)
        val bytes = ByteArrayOutputStream()
        while (true) {
            val proporcion = lado.toFloat() / mayor
            val escalada = Bitmap.createScaledBitmap(
                foto, maxOf(1, (foto.width * proporcion).toInt()), maxOf(1, (foto.height * proporcion).toInt()), true,
            )
            val imagen = checkNotNull(escalada.copy(Bitmap.Config.ARGB_8888, true))
            if (escalada !== foto) escalada.recycle()
            try {
                marcar(imagen, lineas)
                for (calidad in calidades) {
                    bytes.reset()
                    if (imagen.compress(Bitmap.CompressFormat.JPEG, calidad, bytes) &&
                        bytes.size() in 1..LIMITE_EVIDENCIA_BYTES
                    ) return bytes.toByteArray()
                }
            } finally {
                imagen.recycle()
            }
            if (lado <= 320) throw IOException("La evidencia supera el límite de 1 MB")
            lado = maxOf(320, lado * 3 / 4)
        }
    }

    private fun marcar(imagen: Bitmap, lineas: List<String>) {
        val canvas = Canvas(imagen)
        val margen = imagen.width * 0.03f
        val tam = minOf(imagen.width / 24f, imagen.height / 9f)
        val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = tam }
        val fondo = Paint().apply { color = Color.rgb(18, 35, 58) }
        val longitud = lineas.maxOf { texto.measureText(it) }
        texto.textSize = tam * minOf(1f, (imagen.width - 2 * margen) / longitud)
        val interlineado = tam * 1.35f
        val inicio = imagen.height - interlineado * lineas.size - tam * 0.45f
        canvas.drawRect(0f, inicio, imagen.width.toFloat(), imagen.height.toFloat(), fondo)
        lineas.forEachIndexed { indice, linea ->
            canvas.drawText(linea, margen, inicio + interlineado * (indice + 1), texto)
        }
    }
}

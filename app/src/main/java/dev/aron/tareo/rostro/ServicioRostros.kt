package dev.aron.tareo.rostro

import android.graphics.Bitmap
import android.graphics.Rect
import dev.aron.tareo.domain.Coincidencia
import dev.aron.tareo.domain.Rostro
import dev.aron.tareo.domain.RostroRepositorio
import dev.aron.tareo.domain.TipoRostro
import dev.aron.tareo.domain.TrabajadorRepositorio
import dev.aron.tareo.ui.CaraFoto
import dev.aron.tareo.ui.Sugerencia
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import dev.aron.tareo.domain.ReconocedorRostro as Embeddings
import dev.aron.tareo.ui.ReconocedorRostro as Sugeridor

/** Carpeta raíz donde se guardan las fotos de rostro (`rostros/<trabajadorId>/…`). */
class DirectorioRostros(val raiz: File)

/** Une el modelo de embeddings con los rostros guardados. Cualquier fallo del modelo = sin sugerencia. */
class ServicioRostros @Inject constructor(
    private val reconocedor: Embeddings,
    private val rostros: RostroRepositorio,
    private val trabajadores: TrabajadorRepositorio,
    private val directorio: DirectorioRostros,
) : Sugeridor {

    override suspend fun sugerir(foto: Bitmap): List<Sugerencia> = sugerir(aJpeg(foto))

    override suspend fun caras(foto: Bitmap): List<CaraFoto> =
        runCatching { reconocedor.caras(aJpeg(foto)) }.getOrDefault(emptyList())
            .map { CaraFoto(Rect(it.izquierda, it.arriba, it.derecha, it.abajo), it.embedding) }

    /** Guarda la cara elegida a mano como rostro frontal del trabajador. Sin embedding no guarda nada. */
    override suspend fun asignar(trabajadorId: Long, cara: CaraFoto, foto: Bitmap) {
        val embedding = cara.embedding ?: return
        val x = cara.caja.left.coerceIn(0, foto.width - 1)
        val y = cara.caja.top.coerceIn(0, foto.height - 1)
        val recorte = Bitmap.createBitmap(
            foto, x, y,
            cara.caja.width().coerceIn(1, foto.width - x),
            cara.caja.height().coerceIn(1, foto.height - y),
        )
        guardarCara(trabajadorId, embedding, aJpeg(recorte))
    }

    internal suspend fun guardarCara(trabajadorId: Long, embedding: FloatArray, jpeg: ByteArray) {
        val dir = File(directorio.raiz, "rostros/$trabajadorId")
        if (!dir.isDirectory && !dir.mkdirs()) error("No se pudo crear el directorio de rostros")
        val archivo = File(dir, "${TipoRostro.FRONTAL.name.lowercase()}.jpg").apply { writeBytes(jpeg) }
        rostros.guardar(Rostro(trabajadorId = trabajadorId, tipo = TipoRostro.FRONTAL, ruta = archivo.absolutePath, embedding = embedding))
    }

    private fun aJpeg(foto: Bitmap): ByteArray =
        ByteArrayOutputStream().also { foto.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()

    internal suspend fun sugerir(bytes: ByteArray): List<Sugerencia> {
        val consulta = runCatching { reconocedor.embedding(bytes) }.getOrNull() ?: return emptyList()
        // ponytail: recorre todos los trabajadores en cada foto; indexar en memoria si pasan de unos cientos.
        val candidatos = trabajadores.buscar("").flatMap { t ->
            rostros.porTrabajador(t.id).mapNotNull { r -> r.embedding?.let { t.id to it } }
        }
        return Coincidencia.ranking(consulta, candidatos, max = 3).mapNotNull { c ->
            trabajadores.obtener(c.trabajadorId)?.let { Sugerencia(it, c.porcentaje) }
        }
    }

    suspend fun enrolar(lista: List<Rostro>) {
        lista.forEach { r ->
            val emb = runCatching { reconocedor.embedding(File(r.ruta).readBytes()) }.getOrNull()
            rostros.guardar(r.copy(embedding = emb ?: r.embedding))
        }
    }
}

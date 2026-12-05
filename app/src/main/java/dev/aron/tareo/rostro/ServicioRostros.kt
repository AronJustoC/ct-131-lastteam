package dev.aron.tareo.rostro

import android.graphics.Bitmap
import dev.aron.tareo.domain.Coincidencia
import dev.aron.tareo.domain.Rostro
import dev.aron.tareo.domain.RostroRepositorio
import dev.aron.tareo.domain.TrabajadorRepositorio
import dev.aron.tareo.ui.Sugerencia
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import dev.aron.tareo.domain.ReconocedorRostro as Embeddings
import dev.aron.tareo.ui.ReconocedorRostro as Sugeridor

/** Une el modelo de embeddings con los rostros guardados. Cualquier fallo del modelo = sin sugerencia. */
class ServicioRostros @Inject constructor(
    private val reconocedor: Embeddings,
    private val rostros: RostroRepositorio,
    private val trabajadores: TrabajadorRepositorio,
) : Sugeridor {

    override suspend fun sugerir(foto: Bitmap): List<Sugerencia> {
        val bytes = ByteArrayOutputStream().also { foto.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        return sugerir(bytes)
    }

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

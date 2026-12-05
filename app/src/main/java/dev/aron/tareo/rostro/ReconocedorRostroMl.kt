package dev.aron.tareo.rostro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import dev.aron.tareo.domain.CaraDetectada
import dev.aron.tareo.domain.ReconocedorRostro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.sqrt

/**
 * ML Kit detecta el rostro más grande; MobileFaceNet (TFLite, entrada 1x112x112x3 float RGB
 * normalizada (p-127.5)/128, salida 128 floats) calcula el embedding, que se devuelve L2-normalizado.
 */
class ReconocedorRostroMl(private val contexto: Context) : ReconocedorRostro {

    private val detector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .build(),
        )
    }

    private val interprete by lazy { Interpreter(cargarModelo()) }

    private fun cargarModelo(): MappedByteBuffer = try {
        contexto.assets.openFd(MODELO).use { fd ->
            fd.createInputStream().channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    } catch (e: FileNotFoundException) {
        throw IllegalStateException("Falta el modelo de rostro assets/$MODELO", e)
    }

    override suspend fun embedding(imagen: ByteArray): FloatArray? = withContext(Dispatchers.Default) {
        val bitmap = decodificar(imagen)
        val caja = detectarCaras(bitmap).maxByOrNull { it.width() * it.height() } ?: return@withContext null
        embeddingDe(bitmap, caja)
    }

    override suspend fun caras(imagen: ByteArray): List<CaraDetectada> = withContext(Dispatchers.Default) {
        val bitmap = decodificar(imagen)
        detectarCaras(bitmap).map { caja ->
            CaraDetectada(caja.left, caja.top, caja.right, caja.bottom, embeddingDe(bitmap, caja))
        }
    }

    private fun decodificar(imagen: ByteArray): Bitmap =
        BitmapFactory.decodeByteArray(imagen, 0, imagen.size) ?: throw IllegalArgumentException("Imagen no decodificable")

    private fun embeddingDe(bitmap: Bitmap, caja: Rect): FloatArray {
        interprete // falla pronto y claro si el modelo no existe
        val x = caja.left.coerceIn(0, bitmap.width - 1)
        val y = caja.top.coerceIn(0, bitmap.height - 1)
        val ancho = (caja.right.coerceAtMost(bitmap.width) - x).coerceAtLeast(1)
        val alto = (caja.bottom.coerceAtMost(bitmap.height) - y).coerceAtLeast(1)
        val recorte = Bitmap.createScaledBitmap(Bitmap.createBitmap(bitmap, x, y, ancho, alto), TAM, TAM, true)
        val pixeles = IntArray(TAM * TAM).also { recorte.getPixels(it, 0, TAM, 0, 0, TAM, TAM) }
        val entrada = ByteBuffer.allocateDirect(TAM * TAM * 3 * 4).order(ByteOrder.nativeOrder())
        for (p in pixeles) {
            entrada.putFloat((((p shr 16) and 0xFF) - 127.5f) / 128f)
            entrada.putFloat((((p shr 8) and 0xFF) - 127.5f) / 128f)
            entrada.putFloat(((p and 0xFF) - 127.5f) / 128f)
        }
        entrada.rewind()
        val salida = Array(1) { FloatArray(DIM) }
        synchronized(interprete) { interprete.run(entrada, salida) }
        val v = salida[0]
        val norma = sqrt(v.sumOf { (it * it).toDouble() }).toFloat()
        return if (norma > 0f) FloatArray(DIM) { v[it] / norma } else v
    }

    private suspend fun detectarCaras(bitmap: Bitmap): List<Rect> = suspendCancellableCoroutine { cont ->
        detector.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { caras -> cont.resume(caras.map { it.boundingBox }) }
            .addOnFailureListener { cont.resumeWithException(it) }
    }

    private companion object {
        const val MODELO = "mobilefacenet.tflite"
        const val TAM = 112
        const val DIM = 128
    }
}

package dev.aron.tareo.domain

/** Cara detectada en una foto: recuadro en píxeles de la imagen y su embedding (`null` si no se pudo calcular). */
data class CaraDetectada(
    val izquierda: Int,
    val arriba: Int,
    val derecha: Int,
    val abajo: Int,
    val embedding: FloatArray?,
)

/** Calcula el embedding facial de una foto (JPEG/PNG). `null` = no se detectó rostro. */
interface ReconocedorRostro {
    suspend fun embedding(imagen: ByteArray): FloatArray?

    /** Todas las caras de la foto. Por defecto, ninguna. */
    suspend fun caras(imagen: ByteArray): List<CaraDetectada> = emptyList()
}

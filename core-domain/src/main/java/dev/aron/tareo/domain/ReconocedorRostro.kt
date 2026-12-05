package dev.aron.tareo.domain

/** Calcula el embedding facial de una foto (JPEG/PNG). `null` = no se detectó rostro. */
interface ReconocedorRostro {
    suspend fun embedding(imagen: ByteArray): FloatArray?
}

package dev.aron.tareo.ui

import android.graphics.Bitmap
import android.graphics.Rect
import dev.aron.tareo.domain.Trabajador

/** Trabajador propuesto para la foto con su porcentaje de coincidencia. */
data class Sugerencia(val trabajador: Trabajador, val porcentaje: Int)

/** Cara de la foto para dibujar su recuadro (coordenadas en píxeles de la foto) y elegirla manualmente. */
data class CaraFoto(val caja: Rect, val embedding: FloatArray?)

/** Lista vacía = sin rostro o sin coincidencia. */
interface ReconocedorRostro {
    suspend fun sugerir(foto: Bitmap): List<Sugerencia>

    /** Todas las caras de la foto, para elegir una a mano cuando no hay coincidencia. */
    suspend fun caras(foto: Bitmap): List<CaraFoto> = emptyList()

    /** Asigna la cara a un trabajador: guarda su embedding para que la próxima foto sí coincida. */
    suspend fun asignar(trabajadorId: Long, cara: CaraFoto, foto: Bitmap) {}
}

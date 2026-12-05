package dev.aron.tareo.ui

import android.graphics.Bitmap
import dev.aron.tareo.domain.Trabajador

/** Trabajador propuesto para la foto con su porcentaje de coincidencia. */
data class Sugerencia(val trabajador: Trabajador, val porcentaje: Int)

/** Lista vacía = sin rostro o sin coincidencia. */
interface ReconocedorRostro {
    suspend fun sugerir(foto: Bitmap): List<Sugerencia>
}

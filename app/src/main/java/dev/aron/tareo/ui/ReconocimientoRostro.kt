package dev.aron.tareo.ui

import android.graphics.Bitmap
import dev.aron.tareo.domain.Trabajador
import javax.inject.Inject

/** Trabajador propuesto para la foto con su porcentaje de coincidencia. */
data class Sugerencia(val trabajador: Trabajador, val porcentaje: Int)

/** Lista vacía = sin rostro o sin coincidencia. La implementación real llega en la Fase 2. */
interface ReconocedorRostro {
    suspend fun sugerir(foto: Bitmap): List<Sugerencia>
}

class ReconocedorRostroFalso @Inject constructor() : ReconocedorRostro {
    override suspend fun sugerir(foto: Bitmap): List<Sugerencia> = emptyList()
}

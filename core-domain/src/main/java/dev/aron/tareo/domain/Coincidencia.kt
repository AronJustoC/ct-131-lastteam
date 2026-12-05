package dev.aron.tareo.domain

import kotlin.math.sqrt

enum class TipoRostro(val etiqueta: String) {
    FRONTAL("Frontal"), PERFIL_IZQUIERDO("Perfil izquierdo"), PERFIL_DERECHO("Perfil derecho"),
}

data class Rostro(
    val id: Long = 0,
    val trabajadorId: Long,
    val tipo: TipoRostro,
    val ruta: String,
    val embedding: FloatArray? = null,
)

interface RostroRepositorio {
    /** Reemplaza el rostro del mismo tipo para el trabajador. */
    suspend fun guardar(rostro: Rostro)
    suspend fun porTrabajador(trabajadorId: Long): List<Rostro>
}

data class Coincidencia(val trabajadorId: Long, val porcentaje: Int) {
    companion object {
        const val UMBRAL_DEFECTO = 70

        /** Similitud coseno acotada a 0..100 (negativos cuentan 0). Vector nulo o tamaños distintos: 0. */
        fun porcentaje(a: FloatArray, b: FloatArray): Int {
            if (a.size != b.size || a.isEmpty()) return 0
            var punto = 0.0; var na = 0.0; var nb = 0.0
            for (i in a.indices) { punto += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i] }
            if (na == 0.0 || nb == 0.0) return 0
            return (punto / (sqrt(na) * sqrt(nb)) * 100).coerceIn(0.0, 100.0).let { Math.round(it).toInt() }
        }

        /** Mejor similitud por trabajador entre sus embeddings; top [max] ordenado desc, solo >= [umbral]. */
        fun ranking(
            consulta: FloatArray,
            candidatos: List<Pair<Long, FloatArray>>,
            umbral: Int = UMBRAL_DEFECTO,
            max: Int = 3,
        ): List<Coincidencia> = candidatos
            .groupBy({ it.first }, { porcentaje(consulta, it.second) })
            .map { (id, ps) -> Coincidencia(id, ps.max()) }
            .filter { it.porcentaje >= umbral }
            .sortedByDescending { it.porcentaje }
            .take(max)
    }
}

package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.TrabajadorRepositorio

/** Prueba de identificación confirmada: solo se obtiene vía [IdentificarTrabajador.confirmar]. */
class Identificacion internal constructor(val trabajador: Trabajador)

/** Búsqueda manual (nombre, documento o código). Sin IA. */
class IdentificarTrabajador(private val trabajadores: TrabajadorRepositorio) {
    suspend fun buscar(texto: String): List<Trabajador> =
        if (texto.isBlank()) emptyList() else trabajadores.buscar(texto)

    suspend fun confirmar(trabajadorId: Long): Resultado<Identificacion> =
        trabajadores.obtener(trabajadorId)?.let { Resultado.Ok(Identificacion(it)) }
            ?: fallo(ErrorTareo.TrabajadorNoEncontrado)
}

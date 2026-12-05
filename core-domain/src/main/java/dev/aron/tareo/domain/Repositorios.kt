package dev.aron.tareo.domain

import java.time.LocalDate
import java.time.LocalDateTime

/** Interfaces de repositorio sin dependencias de Android. Las implementaciones viven en core-data. */
interface TrabajadorRepositorio {
    suspend fun buscar(texto: String): List<Trabajador>
    suspend fun obtener(id: Long): Trabajador?
    suspend fun registrar(trabajador: Trabajador): ResultadoRegistro
}

interface AsistenciaRepositorio {
    /** Turno del trabajador sin salida registrada. */
    suspend fun abierta(trabajadorId: Long): Asistencia?
    suspend fun obtener(id: Long): Asistencia?
    suspend fun porFecha(fecha: LocalDate): List<Asistencia>
    suspend fun registrarIngreso(
        trabajadorId: Long,
        obra: String,
        ingresoReal: LocalDateTime,
        jornada: Jornada,
        evidencia: String?,
    ): Long
    suspend fun registrarSalida(asistenciaId: Long, salidaReal: LocalDateTime, evidencia: String?)
}

interface EppRepositorio {
    suspend fun guardar(verificaciones: List<VerificacionEpp>)
    suspend fun porAsistencia(asistenciaId: Long): List<VerificacionEpp>
}

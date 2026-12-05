package dev.aron.tareo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import dev.aron.tareo.domain.AjusteJornada
import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.ExcepcionInterpretada
import dev.aron.tareo.domain.TipoExcepcion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class EstadoExcepcion { PROPUESTA, PENDIENTE, APLICADA, DESCARTADA }

fun ExceptionEntity.ajuste(): AjusteJornada? = tipo?.let {
    AjusteJornada(TipoExcepcion.valueOf(it), minutos, hora?.let(LocalTime::parse))
}
@Dao
interface ExcepcionDao {
    @Insert
    suspend fun poner(propuestas: List<ExceptionEntity>)

    @Query("SELECT * FROM excepciones WHERE fecha = :fecha ORDER BY id DESC")
    fun observar(fecha: LocalDate): Flow<List<ExceptionEntity>>

    @Query("SELECT * FROM excepciones WHERE fecha = :fecha AND estado = 'APLICADA' ORDER BY id")
    fun observarConfirmadas(fecha: LocalDate): Flow<List<ExceptionEntity>>

    @Query(
        """
        SELECT * FROM excepciones WHERE fecha BETWEEN :desde AND :hasta AND estado = 'APLICADA'
        ORDER BY id
        """,
    )
    suspend fun confirmadasEntre(desde: LocalDate, hasta: LocalDate): List<ExceptionEntity>

    @Query(
        """
        UPDATE excepciones SET estado = 'APLICADA' WHERE id = :id AND estado = 'PROPUESTA'
        AND asistenciaId IS NOT NULL AND tipo IS NOT NULL
        """,
    )
    suspend fun confirmar(id: Long)

    @Query("UPDATE excepciones SET estado = 'DESCARTADA' WHERE id = :id AND estado IN ('PROPUESTA', 'PENDIENTE')")
    suspend fun descartar(id: Long)
}

class ExcepcionRepository(private val dao: ExcepcionDao) {
    fun observar(fecha: LocalDate) = dao.observar(fecha)

    suspend fun registrar(
        propuestas: List<ExcepcionInterpretada>,
        asistencias: List<Asistencia>,
        fecha: LocalDate,
        creada: LocalDateTime,
    ) {
        val porTrabajador = asistencias.filter { it.fechaIngreso == fecha }.groupBy { it.trabajadorId }
        dao.poner(propuestas.map { propuesta ->
            val disponibles = propuesta.trabajadorId?.let { porTrabajador[it] }.orEmpty()
            val asistencia = disponibles.singleOrNull()
            val completa = when (propuesta.tipo) {
                TipoExcepcion.RETIRO -> propuesta.hora != null
                TipoExcepcion.REFRIGERIO, TipoExcepcion.HORAS_EXTRA, TipoExcepcion.AUSENCIA_PARCIAL ->
                    propuesta.minutos != null
                null -> false
            } && asistencia != null
            val contexto = when {
                propuesta.trabajadorId == null -> ""
                disponibles.isEmpty() -> " · No hay asistencia registrada para esa persona en la jornada."
                disponibles.size > 1 -> " · Hay más de una asistencia para esa persona en la jornada."
                else -> ""
            }
            ExceptionEntity(
                asistenciaId = asistencia?.id,
                trabajadorId = propuesta.trabajadorId,
                fecha = fecha,
                creada = creada,
                persona = propuesta.persona,
                tipo = propuesta.tipo?.name,
                minutos = propuesta.minutos,
                hora = propuesta.hora?.toString(),
                interpretacion = propuesta.descripcion + contexto,
                textoOriginal = propuesta.textoOriginal,
                estado = if (completa) EstadoExcepcion.PROPUESTA.name else EstadoExcepcion.PENDIENTE.name,
            )
        })
    }

    suspend fun confirmar(id: Long) = dao.confirmar(id)

    suspend fun descartar(id: Long) = dao.descartar(id)
}

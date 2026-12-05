package dev.aron.tareo.ui

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.viewModelScope
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.WorkerRepository
import dev.aron.tareo.BuildConfig
import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Rango
import dev.aron.tareo.domain.ResultadoRegistro
import dev.aron.tareo.domain.Trabajador
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

data class FilaCierre(val trabajador: Trabajador, val asistencia: Asistencia)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TareoViewModel @Inject constructor(
    private val repoTrabajadores: WorkerRepository,
    private val repoAsistencias: AttendanceRepository,
    private val repoRostros: dev.aron.tareo.domain.RostroRepositorio,
) : ViewModel() {

    val hoy: LocalDate = if (BuildConfig.DEMO_MODE) LocalDate.of(2026, 12, 5) else LocalDate.now()

    val trabajadores: StateFlow<List<Trabajador>> = repoTrabajadores.todos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val asistenciasHoy: StateFlow<List<Asistencia>> = repoAsistencias.porFecha(hoy)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val consulta = MutableStateFlow("")

    val resultados: StateFlow<List<Trabajador>> = consulta
        .flatMapLatest { repoTrabajadores.buscar(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Cierre del día: una fila por asistencia con su trabajador. */
    val cierre: StateFlow<List<FilaCierre>> = combine(trabajadores, asistenciasHoy) { ts, asist ->
        asist.mapNotNull { a -> ts.find { it.id == a.trabajadorId }?.let { FilaCierre(it, a) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Consolidado de la semana (lunes a domingo) que contiene `hoy`, con los datos de asistencia existentes. */
    suspend fun consolidadoSemana(): Pair<LocalDate, List<dev.aron.tareo.domain.FilaConsolidado>> {
        val lunes = dev.aron.tareo.domain.ConsolidadoSemanal.lunesDe(hoy)
        val datos = trabajadores.value.map { it to repoAsistencias.entre(it.id, lunes, lunes.plusDays(6)) }
        return lunes to dev.aron.tareo.domain.ConsolidadoSemanal.agregar(lunes, datos)
    }

    fun buscar(texto: String) {
        consulta.value = texto
    }

    /** Crea el trabajador como PROVISIONAL (código generado). Devuelve el id o el mensaje de error. */
    fun registrarTrabajador(base: Trabajador, onResultado: (Long?, String?) -> Unit) {
        viewModelScope.launch {
            val codigo = "TR-%04d".format(trabajadores.value.size + 1)
            when (val r = repoTrabajadores.registrar(base.copy(codigo = codigo, estado = EstadoRegistro.PROVISIONAL))) {
                is ResultadoRegistro.Ok -> onResultado(r.id, null)
                ResultadoRegistro.DocumentoDuplicado ->
                    onResultado(null, "Ya existe un trabajador con ese número de documento")
            }
        }
    }

    fun guardarRostros(rostros: List<dev.aron.tareo.domain.Rostro>) {
        viewModelScope.launch { rostros.forEach { repoRostros.guardar(it) } }
    }

    fun confirmarInformacionLaboral(id: Long, especialidad: String, rango: Rango, onListo: () -> Unit) {
        viewModelScope.launch {
            val t = repoTrabajadores.obtener(id) ?: return@launch
            repoTrabajadores.actualizar(
                t.copy(especialidad = especialidad, rango = rango, estado = EstadoRegistro.CONFIRMADO),
            )
            onListo()
        }
    }

    suspend fun abierta(trabajadorId: Long): Asistencia? = repoAsistencias.abierta(trabajadorId)

    fun registrarIngreso(
        trabajadorId: Long,
        obra: String,
        ingresoReal: LocalDateTime,
        evidencia: String?,
        onListo: () -> Unit,
    ) {
        viewModelScope.launch {
            repoAsistencias.registrarIngreso(trabajadorId, obra, ingresoReal, evidencia)
            onListo()
        }
    }

    fun registrarSalida(asistenciaId: Long, salidaReal: LocalDateTime, evidencia: String?, onListo: () -> Unit) {
        viewModelScope.launch {
            repoAsistencias.registrarSalida(asistenciaId, salidaReal, evidencia)
            onListo()
        }
    }
}

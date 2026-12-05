package dev.aron.tareo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.aron.tareo.TareoApp
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.WorkerRepository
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

data class FilaCierre(val trabajador: Trabajador, val asistencia: Asistencia)

@OptIn(ExperimentalCoroutinesApi::class)
class TareoViewModel(
    private val repoTrabajadores: WorkerRepository,
    private val repoAsistencias: AttendanceRepository,
) : ViewModel() {

    val hoy: LocalDate = LocalDate.now()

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

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TareoApp).container
                TareoViewModel(c.trabajadores, c.asistencias)
            }
        }
    }
}

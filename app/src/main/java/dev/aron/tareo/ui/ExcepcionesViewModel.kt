package dev.aron.tareo.ui

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.aron.tareo.data.AttendanceRepository
import dev.aron.tareo.data.ExcepcionRepository
import dev.aron.tareo.data.WorkerRepository
import dev.aron.tareo.domain.InterpreteExcepciones
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExcepcionesViewModel @Inject constructor(
    private val repo: ExcepcionRepository,
    private val trabajadores: WorkerRepository,
    private val asistencias: AttendanceRepository,
) : ViewModel() {
    private val fecha = MutableStateFlow<LocalDate?>(null)
    val excepciones = fecha.flatMapLatest { jornada ->
        if (jornada == null) emptyFlow() else repo.observar(jornada)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val errorActual = MutableStateFlow<String?>(null)
    val error = errorActual.asStateFlow()

    fun seleccionarFecha(fechaJornada: LocalDate) {
        fecha.value = fechaJornada
        errorActual.value = null
    }

    fun interpretar(texto: String) {
        val fechaJornada = fecha.value ?: return
        if (texto.isBlank()) return
        ejecutar {
            val resultados = InterpreteExcepciones.interpretar(texto, trabajadores.todos().first())
            repo.registrar(resultados, asistencias.porFecha(fechaJornada).first(), fechaJornada, LocalDateTime.now())
        }
    }

    fun confirmar(id: Long) = ejecutar { repo.confirmar(id) }

    fun descartar(id: Long) = ejecutar { repo.descartar(id) }

    private fun ejecutar(operacion: suspend () -> Unit) {
        viewModelScope.launch {
            errorActual.value = null
            try {
                operacion()
            } catch (_: SQLiteException) {
                errorActual.value = "No se pudo guardar la excepción."
            }
        }
    }
}

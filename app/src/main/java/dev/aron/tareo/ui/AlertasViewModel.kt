package dev.aron.tareo.ui

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.aron.tareo.data.DisconformidadRepository
import dev.aron.tareo.domain.EstadoAlerta
import dev.aron.tareo.domain.MotivoDisconformidad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class AlertasViewModel @Inject constructor(
    private val repo: DisconformidadRepository,
) : ViewModel() {
    val alertas = repo.observar().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val errorActual = MutableStateFlow<String?>(null)
    val error = errorActual.asStateFlow()

    fun reportar(id: Long, motivo: MotivoDisconformidad, comentario: String, onGuardado: () -> Unit) {
        ejecutar("No se pudo guardar el reporte. Comprueba que la asistencia sigue disponible.") {
            repo.reportar(id, motivo, comentario, LocalDateTime.now())
            onGuardado()
        }
    }

    fun cambiarEstado(id: Long, estado: EstadoAlerta, responsable: String) {
        ejecutar("No se pudo guardar el estado de la alerta.") {
            repo.cambiarEstado(id, estado, responsable, LocalDateTime.now())
        }
    }

    fun limpiarError() {
        errorActual.value = null
    }

    private fun ejecutar(mensajeError: String, operacion: suspend () -> Unit) {
        viewModelScope.launch {
            errorActual.value = null
            try {
                operacion()
            } catch (_: SQLiteException) {
                errorActual.value = mensajeError
            }
        }
    }
}

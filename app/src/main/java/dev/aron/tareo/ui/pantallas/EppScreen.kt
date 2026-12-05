package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.theme.Confirmado
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.Provisional
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.domain.ElementoEpp
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.ui.EppViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario

/** Color por token + ícono de texto: el estado nunca depende solo del color. */
private fun EstadoEpp.color() = when (this) {
    EstadoEpp.DETECTADO -> Confirmado
    EstadoEpp.NO_DETECTADO -> NavyPrimary
    EstadoEpp.PENDIENTE_MANUAL -> Provisional
    EstadoEpp.INCUMPLIMIENTO_CONFIRMADO -> Error
}

private fun EstadoEpp.conIcono() = when (this) {
    EstadoEpp.DETECTADO -> "✓ $etiqueta"
    EstadoEpp.NO_DETECTADO -> "– $etiqueta"
    EstadoEpp.PENDIENTE_MANUAL -> "! $etiqueta"
    EstadoEpp.INCUMPLIMIENTO_CONFIRMADO -> "✕ $etiqueta"
}

private fun ElementoEpp.etiqueta() = when (this) {
    ElementoEpp.CASCO -> "Casco de seguridad"
    ElementoEpp.MANGA_LARGA -> "Prenda de manga larga"
    ElementoEpp.CALZADO -> "Calzado de seguridad"
}

@Composable
fun EppScreen(onVolver: () -> Unit, onGuardado: () -> Unit, vm: EppViewModel = hiltViewModel()) {
    val estado by vm.estado.collectAsState()
    val datos = (estado as? UiEstado.Success)?.datos
    LaunchedEffect(datos?.guardado) { if (datos?.guardado == true) onGuardado() }

    PantallaBase(
        kicker = datos?.trabajador?.let { "${it.apellidos}, ${it.nombres}" } ?: "Control de EPP",
        titulo = "Verificación de EPP e indumentaria",
        onVolver = onVolver,
        cta = datos?.let { d ->
            { BotonPrimario("Confirmar verificación", habilitado = !d.guardando && !d.guardado, onClick = vm::guardar) }
        },
    ) {
        ContenidoEstado(estado) { d ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EstadoEpp.entries.forEach { EstadoChip(it.conIcono(), it.color()) }
            }
            ElementoEpp.entries.forEach { el ->
                TarjetaInfo {
                    val actual = d.estados[el] ?: EstadoEpp.PENDIENTE_MANUAL
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(el.etiqueta(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        EstadoChip(actual.conIcono(), actual.color())
                    }
                    EstadoEpp.entries.forEach { s ->
                        OpcionRadio(s.etiqueta, d.estados[el] == s) { vm.elegir(el, s) }
                    }
                }
            }
            d.error?.let { Text(it, color = Error, fontWeight = FontWeight.Bold) }
            Text("No detectado no equivale a incumplimiento. No modifica la hora de asistencia.", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
        }
    }
}

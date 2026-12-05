package dev.aron.tareo.ui.pantallas

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.domain.ElementoEpp
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.ui.EppViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.NavyPrimary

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
            ElementoEpp.entries.forEach { el ->
                TarjetaInfo {
                    Text(el.etiqueta(), style = MaterialTheme.typography.titleMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
                    EstadoEpp.entries.forEach { s ->
                        OpcionRadio(s.etiqueta, d.estados[el] == s) { vm.elegir(el, s) }
                    }
                }
            }
            d.error?.let { Text(it, color = Color.White, fontWeight = FontWeight.Bold) }
            Text("No detectado no equivale a incumplimiento. No modifica la hora de asistencia.", color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
    }
}

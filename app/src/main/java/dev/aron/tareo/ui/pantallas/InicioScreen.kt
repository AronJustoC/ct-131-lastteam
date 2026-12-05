package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import dev.aron.tareo.ui.theme.RadioTarjeta
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.Movimiento
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.ui.ConteoTrabajadoresViewModel
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.Observado
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado

@Composable
fun InicioScreen(
    vm: TareoViewModel,
    onRegistro: () -> Unit,
    onCapturar: (Movimiento) -> Unit,
    onCierre: () -> Unit,
) {
    val trabajadores by vm.trabajadores.collectAsState()
    val asistencias by vm.asistenciasHoy.collectAsState()
    val provisionales = trabajadores.count { it.estado == EstadoRegistro.PROVISIONAL }
    val abiertas = asistencias.count { it.salidaReal == null }

    PantallaBase(kicker = "Control de asistencia", titulo = "Inicio", onVolver = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val n = trabajadores.size
            EstadoChip(if (n == 1) "1 trabajador" else "$n trabajadores", VerdeAzulado)
            if (provisionales > 0) EstadoChip("$provisionales provisionales", Provisional)
            if (abiertas > 0) EstadoChip("$abiertas en obra", Observado)
        }
        Accion("Registro de personal", "Alta de trabajadores y su información laboral", onRegistro)
        Accion("Capturar asistencia — ingreso", "Foto y hora real de llegada", { onCapturar(Movimiento.INGRESO) })
        Accion("Capturar asistencia — salida", "Foto y hora real de salida", { onCapturar(Movimiento.SALIDA) })
        Accion("Cierre y consolidación de jornada", "Horas del día y exportación a CSV", onCierre)
    }
}

@Composable
private fun Accion(titulo: String, detalle: String, onClick: () -> Unit) {
    TarjetaInfo(modifier = Modifier.clip(RoundedCornerShape(RadioTarjeta)).clickable(onClick = onClick)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(detalle, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
    }
}

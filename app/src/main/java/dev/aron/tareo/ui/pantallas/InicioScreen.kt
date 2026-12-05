package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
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
import dev.aron.tareo.ui.theme.Blanco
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
    onConfiguracion: () -> Unit,
    onAlertas: () -> Unit,
    onExcepciones: () -> Unit,
) {
    val trabajadores by vm.trabajadores.collectAsState()
    val asistencias by vm.asistenciasHoy.collectAsState()
    val provisionales = trabajadores.count { it.estado == EstadoRegistro.PROVISIONAL }
    val abiertas = asistencias.count { it.salidaReal == null }

    PantallaBase(kicker = "Control de asistencia", titulo = "Inicio", onVolver = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val n = trabajadores.size
            EstadoChip(if (n == 1) "1 trabajador" else "$n trabajadores", VerdeAzulado)
            if (provisionales > 0) EstadoChip(if (provisionales == 1) "1 provisional" else "$provisionales provisionales", Provisional)
            if (abiertas > 0) EstadoChip("$abiertas en obra", Observado)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Accion("Personal", Icons.Filled.AccountBox, "Registro de personal", onRegistro, Modifier.weight(1f))
            Accion("Cierre", Icons.Filled.Lock, "Cierre de jornada", onCierre, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Accion("Ingreso", Icons.AutoMirrored.Filled.ArrowForward, "Captura de ingreso", { onCapturar(Movimiento.INGRESO) }, Modifier.weight(1f))
            Accion("Salida", Icons.AutoMirrored.Filled.ExitToApp, "Captura de salida", { onCapturar(Movimiento.SALIDA) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Accion("Excepciones", Icons.Filled.Edit, "Registro de excepciones", onExcepciones, Modifier.weight(1f))
            Accion("Alertas", Icons.Filled.Info, "Panel de alertas y observaciones", onAlertas, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Accion("Jornada", Icons.Filled.Settings, "Configuración de jornada", onConfiguracion, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Accion(etiqueta: String, icono: ImageVector, descripcion: String, onClick: () -> Unit, modifier: Modifier) {
    TarjetaInfo(modifier = modifier.clip(RoundedCornerShape(RadioTarjeta)).clickable(onClick = onClick)) {
        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(VerdeAzulado), contentAlignment = Alignment.Center) {
                Icon(icono, contentDescription = descripcion, tint = Blanco, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(etiqueta, style = MaterialTheme.typography.titleMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.ui.ConfiguracionJornadaViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.Tinta
import dev.aron.tareo.ui.theme.VerdeAzulado
import java.util.Locale

@Composable
fun ConfiguracionJornadaScreen(
    onVolver: () -> Unit,
    vm: ConfiguracionJornadaViewModel = hiltViewModel(),
) {
    val c by vm.config.collectAsState()
    val guardado by vm.guardado.collectAsState()
    val r = c.validar()

    PantallaBase(
        kicker = "Parámetros de obra",
        titulo = "Configuración de jornada",
        onVolver = onVolver,
        cta = { BotonPrimario(if (guardado) "Configuración guardada" else "Guardar configuración", habilitado = r.valido, onClick = { vm.guardar() }) },
    ) {
        TarjetaInfo {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("JORNADA DIURNA · LUN–SÁB", style = MaterialTheme.typography.labelMedium, color = VerdeAzulado, fontWeight = FontWeight.Bold)
                Par("Inicio (HH:mm)", c.inicio, { vm.editar(c.copy(inicio = it)) }, "Fin (HH:mm)", c.fin, { vm.editar(c.copy(fin = it)) })
                Par("Refrigerio desde", c.refrigerioInicio, { vm.editar(c.copy(refrigerioInicio = it)) }, "Refrigerio hasta", c.refrigerioFin, { vm.editar(c.copy(refrigerioFin = it)) })
                Text("SÁBADO", style = MaterialTheme.typography.labelMedium, color = VerdeAzulado, fontWeight = FontWeight.Bold)
                Par("Inicio (HH:mm)", c.sabadoInicio, { vm.editar(c.copy(sabadoInicio = it)) }, "Fin (HH:mm)", c.sabadoFin, { vm.editar(c.copy(sabadoFin = it)) })
                CampoConEtiqueta("Tolerancia (minutos)", c.toleranciaMin, { vm.editar(c.copy(toleranciaMin = it)) }, null)
            }
        }
        TarjetaInfo {
            Text("JORNADA NOCTURNA · 6 DÍAS", style = MaterialTheme.typography.labelMedium, color = VerdeAzulado, fontWeight = FontWeight.Bold)
            FilaDato("Modalidad A", "22:00–06:00")
            FilaDato("Modalidad B", "23:00–07:00")
            FilaDato("Refrigerio", "Sin refrigerio")
            FilaDato("Jornada", "8 h × 6 días")
            FilaDato("Total semanal", "48.0 h")
        }
        TarjetaInfo {
            val total = if (r.minutosSemanales > 0) String.format(Locale.US, "%.1f h", r.horasSemanales) else "—"
            Text("Total semanal: $total de 48.0 h", style = MaterialTheme.typography.titleMedium, color = Tinta, fontWeight = FontWeight.Bold)
            r.mensaje?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Error, modifier = Modifier.padding(top = 4.dp)) }
        }
        Text("Todo configurable por obra.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
    }
}

@Composable
private fun Par(e1: String, v1: String, o1: (String) -> Unit, e2: String, v2: String, o2: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CampoConEtiqueta(e1, v1, o1, null, Modifier.weight(1f))
        CampoConEtiqueta(e2, v2, o2, null, Modifier.weight(1f))
    }
}

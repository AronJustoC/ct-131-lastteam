package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.domain.FilaConsolidado
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado
import java.time.LocalDate

private val DIAS = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun ConsolidadoScreen(vm: TareoViewModel, onVolver: () -> Unit) {
    val trabajadores by vm.trabajadores.collectAsState()
    val datos by produceState<Pair<LocalDate, List<FilaConsolidado>>?>(null, trabajadores, vm.cierre.collectAsState().value) {
        value = vm.consolidadoSemana()
    }
    PantallaBase(
        kicker = "Horas decimales · 7 h 48 min = 7.80",
        titulo = datos?.let { "Semana del ${it.first}" } ?: "Consolidado semanal",
        onVolver = onVolver,
    ) {
        val filas = datos?.second.orEmpty()
        if (filas.isEmpty()) Text("Sin trabajadores registrados", color = Blanco)
        TarjetaInfo {
            filas.forEachIndexed { i, f ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("${f.trabajador.apellidos}, ${f.trabajador.nombres}", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    DIAS.forEachIndexed { d, nombre ->
                        Column {
                            Text(nombre, style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
                            Text(f.decimalDia(d)?.toPlainString() ?: "—", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                val sinDatos = f.diasTrabajados == 0
                Text(
                    "Días ${if (sinDatos) "—" else f.diasTrabajados} · Ord. ${if (sinDatos) "—" else f.ordinariosDecimal.toPlainString()} h · " +
                        "Extra ${if (sinDatos) "—" else f.extraDecimal.toPlainString()} h · Tardanza ${if (sinDatos) "—" else "${f.tardanzaMin} min"}",
                    style = MaterialTheme.typography.bodySmall, color = VerdeAzulado,
                )
            }
        }
    }
}

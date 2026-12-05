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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.FilaConsolidado
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado
import java.time.LocalDate

private val DIAS = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

@Composable
private fun Celda(texto: String, modifier: Modifier, negrita: Boolean = false, color: androidx.compose.ui.graphics.Color = NavyPrimary) =
    Text(texto, modifier, color = color, fontSize = 11.sp, fontWeight = if (negrita) FontWeight.ExtraBold else FontWeight.Normal, textAlign = TextAlign.End, maxLines = 1)

@Composable
private fun Conversion(entrada: String, valor: String, nota: String? = null) =
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(entrada, color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
        Text(
            if (nota == null) valor else "$valor $nota", color = NavyPrimary,
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
        )
    }

@Composable
fun ConsolidadoScreen(vm: TareoViewModel, onVolver: () -> Unit) {
    val trabajadores by vm.trabajadores.collectAsState()
    val datos by produceState<Pair<LocalDate, List<FilaConsolidado>>?>(null, trabajadores, vm.cierre.collectAsState().value) {
        value = vm.consolidadoSemana()
    }
    PantallaBase(
        kicker = "Exportación Excel · horas decimales",
        titulo = "Consolidado semanal",
        onVolver = onVolver,
    ) {
        val filas = datos?.second.orEmpty()
        if (filas.isEmpty()) Text("Sin trabajadores registrados", color = Blanco)
        TarjetaInfo {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Trabajador", Modifier.weight(2.2f), color = TextoSecundario, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                DIAS.forEach { Celda(it, Modifier.weight(1f), true, TextoSecundario) }
                Celda("Total", Modifier.weight(1.3f), true, TextoSecundario)
            }
            filas.forEach { f ->
                HorizontalDivider(color = Borde)
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(2.2f)) {
                        Text("${f.trabajador.nombres} ${f.trabajador.apellidos}", color = NavyPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (f.trabajador.estado != EstadoRegistro.CONFIRMADO) EstadoChip("Provisional", Provisional)
                    }
                    DIAS.indices.forEach { d -> Celda(f.decimalDia(d)?.toPlainString() ?: "—", Modifier.weight(1f)) }
                    Celda(if (f.diasTrabajados == 0) "—" else f.ordinariosDecimal.toPlainString(), Modifier.weight(1.3f), true)
                }
            }
        }
        TarjetaInfo {
            Text("CONVERSIÓN", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = FontWeight.Bold)
            Conversion("15 min", "0.25")
            Conversion("7 h 48 min", "7.80", "(nunca 7.48)")
            Conversion("8 h 30 min", "8.50")
        }
        TarjetaInfo {
            Text("COLUMNAS DEL EXCEL", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = FontWeight.Bold)
            Text(
                "Código · Apellidos · Nombres · Documento · Especialidad · Rango · Obra · Fecha · Entrada (programada/real/computable) · " +
                    "Salida (programada/real/computable) · Refrigerio · Tardanza · Ordinarias · Extra · Total · Acumulado semanal · " +
                    "Estado del registro personal · Origen de evidencia · Observaciones · IDs de evidencia",
                style = MaterialTheme.typography.bodySmall, color = TextoSecundario,
            )
        }
    }
}

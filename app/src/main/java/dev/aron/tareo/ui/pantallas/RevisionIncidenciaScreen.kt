package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.domain.EstadoAlerta
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.VerdeAzulado
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario

private const val SIN_DATO = "—"

/** Detalle de una alerta existente; reutiliza FilaAlertaUi y el cambio de estado del panel. */
@Composable
fun RevisionIncidenciaScreen(
    alerta: FilaAlertaUi?,
    onGuardar: (EstadoAlerta, String) -> Unit,
    onVolver: () -> Unit,
    mensajeError: String? = null,
) {
    var corregir by remember { mutableStateOf<Boolean?>(null) }
    var motivo by remember { mutableStateOf("") }
    var responsable by remember { mutableStateOf("") }
    var falta by remember { mutableStateOf(false) }

    PantallaBase(
        kicker = "Encargado de obra",
        titulo = "Revisión de incidencia",
        onVolver = onVolver,
        cta = alerta?.let {
            {
                BotonPrimario("Guardar revisión", onClick = {
                    val c = corregir
                    if (c == null || motivo.isBlank() || responsable.isBlank()) falta = true
                    else onGuardar(
                        if (c) EstadoAlerta.REGISTRO_CORREGIDO else EstadoAlerta.OBSERVACION_ATENDIDA,
                        responsable.trim(),
                    )
                })
            }
        },
    ) {
        if (alerta == null) {
            TarjetaInfo { Text("No se encontró la incidencia.", color = TextoSecundario) }
            return@PantallaBase
        }
        Text("${alerta.motivo.etiqueta} · ${alerta.persona} · ${alerta.fecha.format(FECHA_DIA)}", color = TextoSecundario)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarjetaInfo(Modifier.weight(1f)) {
                Text("VALOR PREVIO", color = TextoSecundario, style = MaterialTheme.typography.labelSmall)
                Text(SIN_DATO, color = TextoSecundario, fontWeight = FontWeight.Bold)
                Text("Se conserva en el historial", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
            }
            TarjetaInfo(Modifier.weight(1f)) {
                Text("VALOR VIGENTE", color = NavyPrimary, style = MaterialTheme.typography.labelSmall)
                Text(SIN_DATO, color = NavyPrimary, fontWeight = FontWeight.Bold)
            }
        }
        TarjetaInfo {
            FilaDato("Tipo", alerta.motivo.etiqueta)
            FilaDato("Origen", SIN_DATO)
            FilaDato("Estado", alerta.estado.etiqueta)
            FilaDato("Responsable", alerta.historial.maxByOrNull { it.fecha }?.responsable ?: SIN_DATO)
            FilaDato("Evidencia", SIN_DATO)
            if (alerta.comentario.isNotBlank()) FilaDato("Comentario", alerta.comentario)
        }
        CampoConEtiqueta("Responsable de la revisión", responsable, { responsable = it; falta = false }, null)
        OutlinedTextField(
            value = motivo,
            onValueChange = { motivo = it; falta = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Motivo de la revisión") },
            supportingText = { Text("Obligatorio", color = VerdeAzulado, fontWeight = FontWeight.Bold) },
            minLines = 2,
        )
        Text("Decisión sobre la incidencia", color = TextoSecundario, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        OpcionRadio("Confirmar corrección", corregir == true) { corregir = true; falta = false }
        OpcionRadio("Mantener registro", corregir == false) { corregir = false; falta = false }
        if (falta) Text("Indica responsable, motivo y decisión.", color = Error, style = MaterialTheme.typography.bodySmall)
        mensajeError?.let { Text(it, color = Error, style = MaterialTheme.typography.bodySmall) }
        Text("La hora original se conserva. Si cambian las horas, se avisa al trabajador.", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
    }
}

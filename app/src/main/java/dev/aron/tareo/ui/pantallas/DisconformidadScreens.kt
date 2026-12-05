package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.domain.EstadoAlerta
import dev.aron.tareo.domain.MAX_COMENTARIO_DISCONFORMIDAD
import dev.aron.tareo.domain.MotivoDisconformidad
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.VerdeAzulado
import androidx.compose.ui.Alignment
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

internal val FECHA_DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private fun colorEstado(e: EstadoAlerta) = when (e) {
    EstadoAlerta.REPORTADA -> Error
    EstadoAlerta.EN_REVISION -> Provisional
    EstadoAlerta.REGISTRO_CORREGIDO, EstadoAlerta.OBSERVACION_ATENDIDA -> VerdeAzulado
    EstadoAlerta.SIN_OBSERVACIONES -> TextoSecundario
}
internal val FECHA_ALERTA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
/** Modelo de presentación; conserva dominio separado de los controles de la pantalla. */
data class CambioAlertaUi(
    val anterior: EstadoAlerta,
    val nuevo: EstadoAlerta,
    val responsable: String,
    val fecha: LocalDateTime,
)

data class FilaAlertaUi(
    val id: Long,
    val persona: String,
    val motivo: MotivoDisconformidad,
    val comentario: String,
    val fecha: LocalDateTime,
    val estado: EstadoAlerta,
    val historial: List<CambioAlertaUi> = emptyList(),
)

@Composable
fun ReporteDisconformidadScreen(
    registro: String,
    onEnviar: (MotivoDisconformidad, String) -> Unit,
    onVolver: () -> Unit,
    mensajeError: String? = null,
) {
    var motivoElegido by remember { mutableStateOf<MotivoDisconformidad?>(null) }
    var comentario by remember { mutableStateOf("") }
    val motivos = remember { MotivoDisconformidad.entries }

    PantallaBase(
        kicker = "Vista del trabajador",
        titulo = "Reportar disconformidad",
        onVolver = onVolver,
        cta = {
            BotonPrimario(
                "Enviar reporte",
                habilitado = motivoElegido != null && comentario.length <= MAX_COMENTARIO_DISCONFORMIDAD,
                onClick = { motivoElegido?.let { onEnviar(it, comentario.trim()) } },
            )
        },
    ) {
        TarjetaInfo { FilaDato("Registro", registro) }
        TarjetaInfo {
            Text("Motivo", color = TextoSecundario, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            motivos.forEach { motivo ->
                OpcionRadio(motivo.etiqueta, motivoElegido == motivo) { motivoElegido = motivo }
            }
        }
        OutlinedTextField(
            value = comentario,
            onValueChange = { comentario = it.take(MAX_COMENTARIO_DISCONFORMIDAD) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Comentario") },
            supportingText = { Text("${comentario.length}/$MAX_COMENTARIO_DISCONFORMIDAD caracteres") },
            minLines = 3,
            maxLines = 5,
        )
        mensajeError?.let { Text(it, color = Error, style = MaterialTheme.typography.bodySmall) }
        Text("Tu reporte genera una alerta al encargado. Las horas no cambian automáticamente.", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun PanelAlertasScreen(
    alertas: List<FilaAlertaUi>,
    onCambiarEstado: (Long, EstadoAlerta, String) -> Unit,
    onVolver: () -> Unit,
    mensajeError: String? = null,
    onRevisar: ((Long) -> Unit)? = null,
) {
    var filtroEstado by remember { mutableStateOf<EstadoAlerta?>(null) }
    var alertaSeleccionada by remember { mutableStateOf<Long?>(null) }
    var estadoNuevo by remember { mutableStateOf<EstadoAlerta?>(null) }
    var responsable by remember { mutableStateOf("") }
    var errorConfirmacion by remember { mutableStateOf(false) }
    val visibles = alertas.asSequence()
        .filter { filtroEstado == null || it.estado == filtroEstado }
        .sortedByDescending { it.fecha }
        .toList()
    val seleccionada = visibles.firstOrNull { it.id == alertaSeleccionada }

    PantallaBase(kicker = "Encargado de obra", titulo = "Panel de alertas y observaciones", onVolver = onVolver) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { filtroEstado = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (filtroEstado == null) "Todos ${alertas.size} ✓" else "Todos ${alertas.size}")
            }
            EstadoAlerta.values().forEach { estado ->
                TextButton(onClick = { filtroEstado = estado }, modifier = Modifier.heightIn(min = 48.dp)) {
                    val n = alertas.count { it.estado == estado }
                    Text(if (filtroEstado == estado) "${estado.etiqueta} $n ✓" else "${estado.etiqueta} $n")
                }
            }
        }
        mensajeError?.let { Text(it, color = Error, style = MaterialTheme.typography.bodySmall) }
        if (visibles.isEmpty()) {
            TarjetaInfo { Text("No hay alertas para estos filtros.", color = TextoSecundario) }
        }
        visibles.forEach { alerta ->
            TarjetaInfo {
                Column(
                    Modifier.fillMaxWidth().clickable {
                        if (alertaSeleccionada != alerta.id) {
                            alertaSeleccionada = alerta.id
                            estadoNuevo = null
                            responsable = ""
                            errorConfirmacion = false
                        }
                    }.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(alerta.persona, color = NavyPrimary, fontWeight = FontWeight.Bold)
                            Text("${alerta.motivo.etiqueta} · ${alerta.fecha.format(FECHA_DIA)}", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
                        }
                        EstadoChip(alerta.estado.etiqueta, colorEstado(alerta.estado))
                    }
                    if (alerta.comentario.isNotBlank()) Text(alerta.comentario, color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
                    Text(if (alertaSeleccionada == alerta.id) "Seleccionada" else "Ver trazabilidad y actualizar", color = NavyPrimary, style = MaterialTheme.typography.labelSmall)
                }
                onRevisar?.let { r -> TextButton(onClick = { r(alerta.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Revisar incidencia") } }
            }
        }
        Text("Las correcciones quedan con trazabilidad; la hora original se conserva.", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
        if (seleccionada != null) {
            TarjetaInfo {
                Text("Trazabilidad de la observación", color = NavyPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                FilaDato("Reportada", seleccionada.fecha.format(FECHA_ALERTA))
                FilaDato("Estado actual", seleccionada.estado.etiqueta)
                if (seleccionada.historial.isEmpty()) {
                    Text("Sin cambios de estado registrados.", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Cambios registrados", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                    seleccionada.historial.sortedByDescending { it.fecha }.forEach { cambio ->
                        Text(
                            "${cambio.anterior.etiqueta} → ${cambio.nuevo.etiqueta}",
                            color = NavyPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "${cambio.fecha.format(FECHA_ALERTA)} · ${cambio.responsable}",
                            color = TextoSecundario,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text("El cambio quedará registrado con el responsable indicado.", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
                EstadoAlerta.entries.forEach { estado ->
                    OpcionRadio(estado.etiqueta, estadoNuevo == estado) { estadoNuevo = estado; errorConfirmacion = false }
                }
                CampoConEtiqueta("Responsable de la revisión", responsable, { responsable = it }, null)
                if (errorConfirmacion) Text("Selecciona un estado y registra al responsable.", color = Error, style = MaterialTheme.typography.bodySmall)
                BotonSecundario("Confirmar cambio de estado", onClick = {
                    val destino = estadoNuevo
                    if (destino == null || responsable.isBlank()) errorConfirmacion = true
                    else {
                        onCambiarEstado(seleccionada.id, destino, responsable.trim())
                        estadoNuevo = null
                        responsable = ""
                        errorConfirmacion = false
                    }
                })
            }
        }
    }
}

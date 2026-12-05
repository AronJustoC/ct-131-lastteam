package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.ui.CapturaViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import java.time.format.DateTimeFormatter

private val HORA = DateTimeFormatter.ofPattern("HH:mm:ss")

/** Ingreso y salida. [onGuardado] recibe el id de la asistencia ya registrada. */
@Composable
fun CapturaScreen(
    movimiento: Movimiento,
    onVolver: () -> Unit,
    onGuardado: (Long) -> Unit,
    vm: CapturaViewModel = hiltViewModel(),
) {
    val estado by vm.estado.collectAsState()
    val datos = (estado as? UiEstado.Success)?.datos
    LaunchedEffect(datos?.asistenciaId) { datos?.asistenciaId?.let(onGuardado) }
    val ingreso = movimiento == Movimiento.INGRESO

    PantallaBase(
        kicker = "Capturar asistencia",
        titulo = if (ingreso) "Ingreso" else "Salida",
        onVolver = onVolver,
        cta = datos?.let { d ->
            {
                BotonPrimario(
                    if (ingreso) "Capturar ingreso" else "Capturar salida",
                    habilitado = !d.guardando && d.asistenciaId == null,
                    onClick = vm::guardar,
                )
            }
        },
    ) {
        ContenidoEstado(estado) { d ->
            Text(
                "${d.trabajador.apellidos}, ${d.trabajador.nombres} · ${d.trabajador.codigo}",
                color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            )
            CampoConEtiqueta(
                "Obra", d.obra, vm::cambiarObra, d.error,
                nota = if (d.obraEditable) null else "De la asistencia abierta",
            )
            // Sin cámara en esta fase (issue #12): la evidencia queda marcada como pendiente.
            Box(
                Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)).background(Borde),
                contentAlignment = Alignment.Center,
            ) {
                Text("Foto pendiente", color = TextoSecundario, fontWeight = FontWeight.SemiBold)
            }
            TarjetaInfo {
                FilaDato("Hora programada", d.programada.format(HORA))
                FilaDato("Hora real de captura", d.real.format(HORA))
                FilaDato("Hora computable", d.computable.format(HORA))
                if (d.tardanzaMin > 0) FilaDato("Tardanza", "${d.tardanzaMin} min")
                Text("La hora real original no se modifica.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                Text(d.comprobante, style = MaterialTheme.typography.bodySmall, color = NavyPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

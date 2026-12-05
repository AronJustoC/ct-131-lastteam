package dev.aron.tareo.ui.pantallas

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.domain.casos.Comprobante
import dev.aron.tareo.ui.CapturaViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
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
    val ctx = LocalContext.current
    val ingreso = movimiento == Movimiento.INGRESO

    PantallaBase(
        kicker = "Capturar asistencia",
        titulo = if (ingreso) "Ingreso" else "Salida",
        onVolver = onVolver,
        cta = datos?.let { d ->
            {
                BotonPrimario(
                    if (d.asistenciaId == null) {
                        if (ingreso) "Capturar ingreso" else "Capturar salida"
                    } else "Continuar",
                    habilitado = d.asistenciaId != null || !d.guardando,
                    onClick = if (d.asistenciaId == null) vm::guardar else { { onGuardado(d.asistenciaId!!) } },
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
                Text(d.comprobante.texto, style = MaterialTheme.typography.bodySmall, color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                if (d.asistenciaId != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Revisa el comprobante y elige cómo compartirlo.", color = TextoSecundario)
                    if (!d.comprobante.whatsappDisponible) {
                        Text(Comprobante.SIN_ENVIO, color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                    } else {
                        BotonSecundario("Enviar por WhatsApp", onClick = { enviarWhatsApp(ctx, d.comprobante) })
                    }
                    if (d.comprobante.correo.isNotBlank()) {
                        BotonSecundario("Enviar por correo", onClick = { enviarCorreo(ctx, d.comprobante) })
                    }
                }
            }
        }
    }
}

private fun enviarWhatsApp(ctx: Context, comprobante: Comprobante) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, comprobante.texto)
        setPackage("com.whatsapp")
    }
    if (envio.resolveActivity(ctx.packageManager) == null) envio.setPackage(null)
    ctx.startActivity(Intent.createChooser(envio, "Enviar comprobante por WhatsApp"))
}

private fun enviarCorreo(ctx: Context, comprobante: Comprobante) {
    val envio = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${Uri.encode(comprobante.correo)}")
        putExtra(Intent.EXTRA_SUBJECT, "Comprobante de asistencia")
        putExtra(Intent.EXTRA_TEXT, comprobante.texto)
    }
    ctx.startActivity(envio)
}

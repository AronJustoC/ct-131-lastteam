package dev.aron.tareo.ui.pantallas

import dev.aron.tareo.ui.theme.RadioCampo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import dev.aron.tareo.domain.casos.Comprobante
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.camara.CamaraEvidencia
import dev.aron.tareo.camara.EvidenciaFotografica
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.ui.CapturaViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.Error
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.format.DateTimeFormatter

private val HORA = DateTimeFormatter.ofPattern("HH:mm")

/** Ingreso y salida. [onGuardado] recibe el id de la asistencia ya registrada. */
@Composable
fun CapturaScreen(
    movimiento: Movimiento,
    onVolver: () -> Unit,
    onGuardado: (Long) -> Unit,
    vm: CapturaViewModel = hiltViewModel(),
) {
    val contexto = LocalContext.current
    val archivos = contexto.applicationContext.filesDir
    val directorio = remember(archivos) { File(archivos, "evidencias") }
    var mostrarCamara by rememberSaveable { mutableStateOf(false) }
    var errorPermiso by rememberSaveable { mutableStateOf(false) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        mostrarCamara = concedido
        errorPermiso = !concedido
    }

    val estado by vm.estado.collectAsState()
    val datos = (estado as? UiEstado.Success)?.datos
    val ingreso = movimiento == Movimiento.INGRESO
    BackHandler(enabled = datos?.guardando == true) {}

    PantallaBase(
        kicker = "Evidencia fotográfica",
        titulo = if (ingreso) "Capturar asistencia — ingreso" else "Capturar asistencia — salida",
        onVolver = { if (datos?.guardando != true) onVolver() },
        cta = datos?.let { d ->
            {
                val guardado = d.asistenciaId
                if (guardado != null) {
                    BotonPrimario("Volver al inicio", onClick = { onGuardado(guardado) })
                } else {
                    BotonPrimario(
                        if (ingreso) "Capturar ingreso" else "Capturar salida",
                        habilitado = !d.guardando && !mostrarCamara,
                        onClick = vm::guardar,
                    )
                }
            }
        },
    ) {
        ContenidoEstado(estado) { d ->
            Text(
                "${d.trabajador.apellidos}, ${d.trabajador.nombres} · ${d.trabajador.codigo}",
                color = NavyPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            )
            // El único error de validación de Obra es el de texto requerido: obra vacía.
            val errorObra = d.error?.takeIf { d.obra.isBlank() }
            CampoConEtiqueta(
                "Obra", d.obra, vm::cambiarObra, errorObra,
                nota = if (d.obraEditable) null else "De la asistencia abierta",
            )
            CampoConEtiqueta("Responsable de la captura", d.responsable, vm::cambiarResponsable, null)
            Column {
                if (mostrarCamara) {
                    CamaraEvidencia(vm::horaDisparo) { foto ->
                        vm.fijarCaptura(foto.horaReal, foto.imagen) { obra, responsable ->
                            withContext(Dispatchers.IO) {
                                EvidenciaFotografica.guardar(directorio, foto, obra, movimiento, responsable)
                            }
                        }
                        mostrarCamara = false
                    }
                    BotonSecundario("Cancelar cámara", onClick = { mostrarCamara = false })
                } else {
                    Box(
                        Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(RadioCampo)).background(Borde),
                        contentAlignment = Alignment.Center,
                    ) {
                        val foto = d.foto
                        if (foto == null) {
                            Text("Foto pendiente", color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                        } else {
                            Image(
                                foto.asImageBitmap(), "Foto individual de evidencia",
                                modifier = Modifier.fillMaxWidth().height(300.dp), contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    if (!d.guardando && d.asistenciaId == null) {
                        BotonSecundario(if (d.fotoLista) "Repetir foto" else "Abrir cámara", onClick = {
                            errorPermiso = false
                            if (ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                mostrarCamara = true
                            } else {
                                permiso.launch(Manifest.permission.CAMERA)
                            }
                        })
                    }
                }
            }
            if (errorPermiso) Text("Concede permiso de cámara para tomar la evidencia.", color = Error)
            d.error?.takeIf { errorObra == null }?.let { Text(it, color = Error) }
            TarjetaInfo {
                FilaHora("Hora programada", d.programada.format(HORA))
                FilaHora("Hora real de captura", if (d.fotoLista) d.real.format(HORA) else "—")
                FilaHora("Hora computable", if (d.fotoLista) d.computable.format(HORA) else "—")
                if (d.fotoLista && d.tardanzaMin > 0) FilaHora("Tardanza", "${d.tardanzaMin} min")
            }
            Text("La hora original no se modifica.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
            TarjetaInfo {
                Text(d.comprobante, style = MaterialTheme.typography.bodySmall, color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                val envio = d.envio
                if (d.asistenciaId != null && envio != null) {
                    Spacer(Modifier.height(8.dp))
                    if (!envio.whatsappDisponible) {
                        Text(Comprobante.SIN_ENVIO, color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                    } else {
                        BotonSecundario("Enviar por WhatsApp", onClick = { enviarWhatsApp(contexto, envio) })
                    }
                    if (envio.correo.isNotBlank()) {
                        BotonSecundario("Enviar por correo", onClick = { enviarCorreo(contexto, envio) })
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

/** Como FilaDato, con cifras tabulares para que las horas se lean alineadas. */
@Composable
private fun FilaHora(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
        Text(
            valor, color = NavyPrimary, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

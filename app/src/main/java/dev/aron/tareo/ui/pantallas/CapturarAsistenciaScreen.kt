package dev.aron.tareo.ui.pantallas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.Calculo
import dev.aron.tareo.domain.Computo
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val HORA = DateTimeFormatter.ofPattern("HH:mm:ss")
private val FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")

@Composable
fun CapturarAsistenciaScreen(vm: TareoViewModel, movimiento: Movimiento, onVolver: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val jornada = Jornada.DIURNA
    val esIngreso = movimiento == Movimiento.INGRESO

    var consulta by remember { mutableStateOf("") }
    var seleccionado by remember { mutableStateOf<Trabajador?>(null) }
    var obra by remember { mutableStateOf("") }
    var abierta by remember { mutableStateOf<Asistencia?>(null) }
    var horaReal by remember { mutableStateOf<LocalDateTime?>(null) }
    var evidencia by remember { mutableStateOf<File?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var intento by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    val resultados by vm.resultados.collectAsState()
    LaunchedEffect(consulta) { vm.buscar(consulta) }
    LaunchedEffect(seleccionado) {
        abierta = seleccionado?.let { vm.abierta(it.id) }
        if (!esIngreso) obra = abierta?.obra ?: obra
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = evidencia
        if (ok && f != null) {
            horaReal = LocalDateTime.now()
            preview = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 })
        }
    }

    // Cómputo mostrado: ingreso usa turno diurno de hoy; salida usa la asistencia abierta.
    val computo: Computo? = horaReal?.let { real ->
        if (esIngreso) {
            Calculo.calcular(jornada, real.toLocalDate(), real, real.toLocalDate().atTime(jornada.fin))
        } else {
            abierta?.let { Calculo.calcular(jornada, it.fechaIngreso, it.ingresoReal, real) }
        }
    }
    val sinAbierta = !esIngreso && seleccionado != null && abierta == null

    val etiquetaCta = if (esIngreso) "Capturar ingreso" else "Capturar salida"

    PantallaBase(
        kicker = "Capturar asistencia",
        titulo = if (esIngreso) "Ingreso" else "Salida",
        onVolver = onVolver,
        cta = {
            BotonPrimario(etiquetaCta, habilitado = !guardando && !sinAbierta, onClick = {
                intento = true
                val t = seleccionado
                val real = horaReal
                val f = evidencia
                if (t == null || real == null || f == null || obra.isBlank()) return@BotonPrimario
                guardando = true
                scope.launch {
                    val idEvidencia = f.nameWithoutExtension
                    withContext(Dispatchers.IO) { marcarAgua(f, obra.trim(), real, movimiento, idEvidencia) }
                    val fin: () -> Unit = onVolver
                    if (esIngreso) {
                        vm.registrarIngreso(t.id, obra.trim(), real, f.name, fin)
                    } else {
                        abierta?.let { vm.registrarSalida(it.id, real, f.name, fin) }
                    }
                }
            })
        },
    ) {
        CampoConEtiqueta("Buscar trabajador (nombre o código)", consulta, { consulta = it; seleccionado = null }, null)
        if (seleccionado == null && consulta.isNotBlank()) {
            TarjetaInfo {
                if (resultados.isEmpty()) Text("Sin resultados", color = TextoSecundario)
                resultados.take(6).forEach { t ->
                    Text(
                        "${t.codigo} · ${t.apellidos}, ${t.nombres}",
                        color = NavyPrimary,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { seleccionado = t; consulta = "${t.apellidos}, ${t.nombres}" }
                            .padding(vertical = 12.dp),
                    )
                }
            }
        }
        if (intento && seleccionado == null) Text("Selecciona un trabajador", color = Error, style = MaterialTheme.typography.bodySmall)
        if (sinAbierta) Text("Este trabajador no tiene un ingreso abierto", color = Error, style = MaterialTheme.typography.bodySmall)

        CampoConEtiqueta("Obra", obra, { obra = it }, if (intento && obra.isBlank()) "Este campo es obligatorio" else null)

        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(Borde),
            ) {
                preview?.let {
                    Image(it.asImageBitmap(), "Foto de evidencia", Modifier.fillMaxWidth(), contentScale = ContentScale.Crop)
                }
            }
            Spacer(Modifier.height(8.dp))
            BotonSecundario(if (preview == null) "Tomar foto" else "Repetir foto", onClick = {
                val f = File(ctx.filesDir, "evidencias").apply { mkdirs() }
                    .let { File(it, "EV-${UUID.randomUUID().toString().take(8).uppercase()}.jpg") }
                evidencia = f
                val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
                camara.launch(uri)
            })
            if (intento && horaReal == null) Text("Toma la foto de evidencia", color = Error, style = MaterialTheme.typography.bodySmall)
        }

        TarjetaInfo {
            val prog = if (esIngreso) jornada.inicio.format(HORA) else jornada.fin.format(HORA)
            FilaDato("Hora programada", prog)
            FilaDato("Hora real de captura", horaReal?.format(HORA) ?: "—")
            val comp = computo?.let { if (esIngreso) it.computableIngreso else it.computableSalida }
            FilaDato("Hora computable", comp?.format(HORA) ?: "—")
        }
    }
}

/** Dibuja la marca de agua sobre el JPEG y lo reemplaza. No toca la hora real registrada. */
private fun marcarAgua(archivo: File, obra: String, real: LocalDateTime, mov: Movimiento, id: String) {
    val original = BitmapFactory.decodeFile(archivo.path) ?: return
    val bmp = original.copy(Bitmap.Config.ARGB_8888, true)
    original.recycle()
    val canvas = Canvas(bmp)
    val tam = bmp.width / 28f
    val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = tam }
    val fondo = Paint().apply { color = Color.argb(170, 18, 35, 58) }
    val lineas = listOf(
        "Obra: $obra",
        "${real.format(FECHA_HORA)} · ${mov.name}",
        "Evidencia: $id",
    )
    val alto = tam * 1.4f * lineas.size + tam * 0.6f
    canvas.drawRect(0f, bmp.height - alto, bmp.width.toFloat(), bmp.height.toFloat(), fondo)
    lineas.forEachIndexed { i, l ->
        canvas.drawText(l, tam * 0.6f, bmp.height - alto + tam * 1.4f * (i + 1), texto)
    }
    archivo.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    bmp.recycle()
}

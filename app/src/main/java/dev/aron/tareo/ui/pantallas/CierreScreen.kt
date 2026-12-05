package dev.aron.tareo.ui.pantallas

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.ExportadorCierreCsv
import dev.aron.tareo.domain.ExportadorCierreXlsx
import dev.aron.tareo.domain.FilaCierreCsv
import dev.aron.tareo.ui.FilaCierre
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.Tinta
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado
import java.io.File
import java.time.LocalDate

private fun FilaCierre.horas(): String = asistencia.computo?.horasDecimal?.toPlainString() ?: ""
private fun FilaCierre.tardanza(): String = asistencia.computo?.tardanzaMin?.toString() ?: ""
private fun FilaCierre.estado(): String =
    if (trabajador.estado == EstadoRegistro.CONFIRMADO) "completo" else "provisional"

@Composable
fun CierreScreen(vm: TareoViewModel, onReportar: (Long) -> Unit, onConsolidado: () -> Unit, onVolver: () -> Unit) {
    val ctx = LocalContext.current
    val filas by vm.cierre.collectAsState()

    PantallaBase(
        kicker = "${filas.firstOrNull()?.asistencia?.obra?.let { "$it · " } ?: ""}${vm.hoy}",
        titulo = "Cierre y consolidación de jornada",
        onVolver = onVolver,
        cta = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonPrimario("Exportar CSV", habilitado = filas.isNotEmpty(), onClick = { exportar(ctx, vm.hoy, filas) })
                BotonSecundario("Exportar Excel", habilitado = filas.isNotEmpty(), onClick = { exportarXlsx(ctx, vm.hoy, filas) })
                BotonSecundario("Ver consolidado semanal", onClick = onConsolidado, modifier = Modifier.fillMaxWidth())
            }
        },
    ) {
        if (filas.isEmpty()) Text("Aún no hay asistencias hoy", color = TextoSecundario)
        if (filas.isNotEmpty()) {
            Text("Resumen por persona · horas decimales", color = TextoSecundario, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        TarjetaInfo {
            filas.forEachIndexed { i, f ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Borde)
                val computo = f.asistencia.computo
                val completo = f.estado() == "completo"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${f.trabajador.nombres} ${f.trabajador.apellidos}", color = Tinta, fontWeight = FontWeight.Bold)
                        EstadoChip(
                            if (completo) "Registro completo" else "Registro pendiente de completar",
                            if (completo) VerdeAzulado else Provisional,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (f.horas().isEmpty()) "—" else f.horas(),
                            color = Tinta, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
                        )
                        if (!completo) {
                            Text("provisional", style = MaterialTheme.typography.labelSmall, color = Provisional, fontWeight = FontWeight.Bold)
                        } else if (computo != null && computo.extraMin + computo.horasExtraMin > 0) {
                            Text("${computo.horasExtraDecimal.toPlainString()} extra registradas", style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
                        }
                    }
                }
                TextButton(onClick = { onReportar(f.asistencia.id) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("Reportar disconformidad")
                }
            }
        }
        if (filas.isNotEmpty()) {
            val pendientes = filas.count { it.trabajador.estado != EstadoRegistro.CONFIRMADO }
            TarjetaInfo {
                Text("Pendientes", style = MaterialTheme.typography.labelMedium, color = TextoSecundario, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (pendientes == 1) "1 registro por completar" else "$pendientes registros por completar", color = Tinta)
                    if (pendientes > 0) EstadoChip("Pendiente", Provisional)
                }
            }
            Text("Las horas extra se registran como ejecutadas, sin aprobación.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
            ResumenTurno(filas)
        }
    }
}

private fun exportar(ctx: Context, fecha: LocalDate, filas: List<FilaCierre>) {
    val dir = File(ctx.cacheDir, "exportaciones").apply { mkdirs() }
    val archivo = File(dir, ExportadorCierreCsv.nombreArchivo(fecha))
    val contenido = ExportadorCierreCsv.generar(
        filas.map { FilaCierreCsv(it.asistencia.fechaIngreso, it.trabajador, it.asistencia) },
    )
    archivo.writeText(contenido)
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", archivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(envio, "Exportar CSV"))
}

private fun exportarXlsx(ctx: Context, fecha: LocalDate, filas: List<FilaCierre>) {
    val dir = File(ctx.cacheDir, "exportaciones").apply { mkdirs() }
    val archivo = File(dir, ExportadorCierreXlsx.nombreArchivo(fecha))
    archivo.writeBytes(
        ExportadorCierreXlsx.generar(
            filas.map { FilaCierreCsv(it.asistencia.fechaIngreso, it.trabajador, it.asistencia) },
        ),
    )
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", archivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = ExportadorCierreXlsx.MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(envio, "Exportar Excel"))
}

/** Resumen del turno (sección de Cierre): neto por trabajador; los turnos abiertos no tienen dato. */
@Composable
private fun ResumenTurno(filas: List<FilaCierre>) {
    fun hm(min: Long) = "${min / 60} h ${min % 60} min"
    fun hora(t: java.time.LocalDateTime?) = t?.toLocalTime()?.toString() ?: "—"
    Text("Resumen del turno", color = Tinta, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("TRABAJADOR · INGRESO → SALIDA", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Text("NETO", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    }
    TarjetaInfo {
        filas.forEachIndexed { i, f ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Borde)
            val c = f.asistencia.computo
            val extra = c?.let { it.extraMin + it.horasExtraMin } ?: 0L
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(f.trabajador.nombres, color = Tinta, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (c == null) "—" else hm(c.ordinariosMin), color = Tinta, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                "${hora(f.asistencia.ingresoReal)} → ${hora(f.asistencia.salidaReal)}" + (c?.let { " · desc. ${it.refrigerioMin} min" } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = TextoSecundario,
            )
            when {
                f.trabajador.estado != EstadoRegistro.CONFIRMADO ->
                    Text("Alta pendiente", style = MaterialTheme.typography.bodySmall, color = Tinta, fontWeight = FontWeight.ExtraBold)
                extra > 0 ->
                    Text("Horas extra registradas · ${hm(extra)}", style = MaterialTheme.typography.bodySmall, color = Tinta, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
    Text("Revisión [N.º] · Responsable [Nombre] · los pendientes salen marcados", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
}

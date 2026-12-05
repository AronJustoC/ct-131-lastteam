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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.ui.FilaCierre
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado
import java.io.File

private fun FilaCierre.horas(): String = asistencia.computo?.horasDecimal?.toPlainString() ?: ""
private fun FilaCierre.tardanza(): String = asistencia.computo?.tardanzaMin?.toString() ?: ""
private fun FilaCierre.estado(): String =
    if (trabajador.estado == EstadoRegistro.CONFIRMADO) "completo" else "provisional"

@Composable
fun CierreScreen(vm: TareoViewModel, onReportar: (Long) -> Unit, onVolver: () -> Unit) {
    val ctx = LocalContext.current
    val filas by vm.cierre.collectAsState()

    PantallaBase(
        kicker = "Cierre y consolidación de jornada",
        titulo = "Jornada del ${vm.hoy}",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Exportar CSV", habilitado = filas.isNotEmpty(), onClick = { exportar(ctx, vm.hoy.toString(), filas) })
        },
    ) {
        if (filas.isEmpty()) Text("Aún no hay asistencias hoy", color = androidx.compose.ui.graphics.Color.White)
        TarjetaInfo {
            filas.forEachIndexed { i, f ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("${f.trabajador.apellidos}, ${f.trabajador.nombres}", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            if (f.horas().isEmpty()) "Turno abierto" else "${f.horas()} h ordinarias",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        f.asistencia.computo?.takeIf { it.extraMin > 0 }?.let { computo ->
                            Text(
                                "${computo.horasExtraDecimal.toPlainString()} h extra · ${computo.horasTotalDecimal.toPlainString()} h en total",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Text("Tardanza: ${f.tardanza().ifEmpty { "0" }} min", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                    }
                    EstadoChip(
                        if (f.estado() == "completo") "Completo" else "Provisional",
                        if (f.estado() == "completo") VerdeAzulado else Provisional,
                    )
                }
                TextButton(onClick = { onReportar(f.asistencia.id) }) {
                    Text("Reportar disconformidad")
                }
            }
        }
    }
}

private fun csv(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

private fun exportar(ctx: Context, fecha: String, filas: List<FilaCierre>) {
    val dir = File(ctx.cacheDir, "exportaciones").apply { mkdirs() }
    val archivo = File(dir, "cierre-$fecha.csv")
    val sb = StringBuilder("codigo,apellidos,nombres,obra,ingreso_real,salida_real,horas_ordinarias,tardanza_min,estado\n")
    filas.forEach { f ->
        val a = f.asistencia
        sb.append(
            listOf(
                csv(f.trabajador.codigo), csv(f.trabajador.apellidos), csv(f.trabajador.nombres), csv(a.obra),
                a.ingresoReal.toString(), a.salidaReal?.toString() ?: "",
                f.horas(), f.tardanza(), f.estado(),
            ).joinToString(","),
        ).append('\n')
    }
    archivo.writeText(sb.toString())
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", archivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(envio, "Exportar CSV"))
}

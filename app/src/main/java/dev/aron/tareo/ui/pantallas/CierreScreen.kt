package dev.aron.tareo.ui.pantallas

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.aron.tareo.data.EstadoRemotoBot
import dev.aron.tareo.data.SyncClient
import dev.aron.tareo.data.SyncPreferencias
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.ExportadorCierreCsv
import dev.aron.tareo.domain.ExportadorCierreXlsx
import dev.aron.tareo.domain.FilaCierreCsv
import dev.aron.tareo.ui.FilaCierre
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private fun FilaCierre.horas(): String = asistencia.computo?.horasDecimal?.toPlainString() ?: ""
private fun FilaCierre.tardanza(): String = asistencia.computo?.tardanzaMin?.toString() ?: ""
private fun FilaCierre.estado(): String =
    if (trabajador.estado == EstadoRegistro.CONFIRMADO) "completo" else "provisional"

@Composable
fun CierreScreen(vm: TareoViewModel, onReportar: (Long) -> Unit, onVolver: () -> Unit) {
    val ctx = LocalContext.current
    val filas by vm.cierre.collectAsState()
    val scope = rememberCoroutineScope()

    var urlBot by remember { mutableStateOf(SyncPreferencias.obtenerUrl(ctx)) }
    var sincronizando by remember { mutableStateOf(false) }
    var consultandoBot by remember { mutableStateOf(false) }
    var mensajeSync by remember { mutableStateOf<String?>(null) }
    var estadoBot by remember { mutableStateOf<EstadoRemotoBot?>(null) }

    PantallaBase(
        kicker = "Cierre y consolidación de jornada",
        titulo = "Jornada del ${vm.hoy}",
        onVolver = onVolver,
        cta = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonPrimario("Exportar CSV", habilitado = filas.isNotEmpty(), onClick = { exportar(ctx, vm.hoy, filas) })
                BotonPrimario("Exportar Excel", habilitado = filas.isNotEmpty(), onClick = { exportarXlsx(ctx, vm.hoy, filas) })
            }
        },
    ) {
        if (filas.isEmpty()) Text("Aún no hay asistencias hoy", color = Blanco)
        if (filas.isNotEmpty()) {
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

        Spacer(Modifier.height(12.dp))
        CampoConEtiqueta(
            etiqueta = "URL del Bot IA (Telegram · auto-sincronización)",
            valor = urlBot,
            onValor = {
                urlBot = it
                SyncPreferencias.guardarUrl(ctx, it)
            },
            error = null,
        )
        Spacer(Modifier.height(8.dp))
        TarjetaInfo {
            Text("Bot de Telegram + IA", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
            Text(
                "Los cambios se sincronizan automáticamente en segundo plano al guardar marcas.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = "Sincronizar ahora con Bot IA",
                habilitado = filas.isNotEmpty() && urlBot.isNotBlank(),
                cargando = sincronizando,
                onClick = {
                    SyncPreferencias.guardarUrl(ctx, urlBot)
                    scope.launch {
                        sincronizando = true
                        mensajeSync = null
                        val res = SyncClient.subirCierreAlBot(
                            baseUrl = urlBot,
                            fecha = vm.hoy.toString(),
                            filas = filas,
                            apiKey = SyncPreferencias.obtenerApiKey(ctx),
                            notificarTelegram = true,
                        )
                        mensajeSync = res.fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
                        sincronizando = false
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = "Ver ediciones del Bot",
                habilitado = urlBot.isNotBlank(),
                cargando = consultandoBot,
                onClick = {
                    SyncPreferencias.guardarUrl(ctx, urlBot)
                    scope.launch {
                        consultandoBot = true
                        val res = SyncClient.descargarEstadoDelBot(
                            baseUrl = urlBot,
                            apiKey = SyncPreferencias.obtenerApiKey(ctx),
                        )
                        res.onSuccess {
                            estadoBot = it
                            mensajeSync = "Bot: ${it.obra} · R${it.revision} (${it.estadoCierre}) · ${it.incidenciasPendientes} incidencias pendientes"
                        }.onFailure {
                            mensajeSync = "Error: ${it.message}"
                        }
                        consultandoBot = false
                    }
                },
            )
            mensajeSync?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = NavyPrimary, fontWeight = FontWeight.Medium)
            }
            estadoBot?.let { bot ->
                if (bot.incidencias.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Incidencias registradas en Telegram:", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                    bot.incidencias.forEach { inc ->
                        Text(
                            "• ${inc.id} ${inc.trabajador}: ${inc.incidencia} (${inc.estado})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }
            }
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

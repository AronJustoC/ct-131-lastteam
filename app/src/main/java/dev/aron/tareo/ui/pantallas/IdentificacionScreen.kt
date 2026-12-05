package dev.aron.tareo.ui.pantallas

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.camara.CamaraEvidencia
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.ui.IdentificacionViewModel
import dev.aron.tareo.ui.Sugerencia
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.theme.Amarillo
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.RadioTarjeta
import dev.aron.tareo.ui.theme.Superficie
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado
import java.time.LocalDateTime

/** "+51 9•• ••• 218": solo si hay WhatsApp verificado y número suficiente; si no, null. */
internal fun destinoEnmascarado(t: Trabajador): String? {
    if (!t.celularWhatsapp) return null
    val digitos = t.celular.filter { it.isDigit() }
    return if (digitos.length < 3) null else "+51 9•• ••• ${digitos.takeLast(3)}"
}

@Composable
fun IdentificacionScreen(
    movimiento: Movimiento,
    onVolver: () -> Unit,
    onConfirmar: (Long) -> Unit,
    onProvisional: () -> Unit,
    vm: IdentificacionViewModel = hiltViewModel(),
) {
    val consulta by vm.consulta.collectAsState()
    val resultados by vm.resultados.collectAsState()
    val seleccionado by vm.seleccionado.collectAsState()
    val sugerencias by vm.sugerencias.collectAsState()
    val analizando by vm.analizando.collectAsState()
    val busquedaManual by vm.busquedaManual.collectAsState()
    val contexto = LocalContext.current
    var mostrarCamara by rememberSaveable { mutableStateOf(false) }
    var errorPermiso by rememberSaveable { mutableStateOf(false) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        mostrarCamara = concedido
        errorPermiso = !concedido
    }

    PantallaBase(
        kicker = "Situación A · Personal registrado",
        titulo = "Identificación del personal",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Confirmar identificación", habilitado = seleccionado != null, onClick = {
                seleccionado?.let { onConfirmar(it.id) }
            })
        },
    ) {
        if (mostrarCamara) {
            CamaraEvidencia(horaDisparo = { LocalDateTime.now() }) { foto ->
                vm.analizarFoto(foto.imagen)
                mostrarCamara = false
            }
            BotonSecundario("Cancelar cámara", onClick = { mostrarCamara = false })
        } else {
            BotonSecundario("Tomar foto", habilitado = !analizando, onClick = {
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
        if (errorPermiso) Text("Concede permiso de cámara para tomar la foto.", color = Error)

        val top: Sugerencia? = sugerencias?.firstOrNull()
        if (top != null && !busquedaManual) {
            TarjetaSugerencia(
                top,
                onConfirmar = { onConfirmar(top.trabajador.id) },
                onBuscarManual = vm::activarBusquedaManual,
            )
        } else if (sugerencias?.isEmpty() == true) {
            Text("No se encontró coincidencia. Busca manualmente.", color = TextoSecundario)
        }

        if (top == null || busquedaManual) {
            CampoConEtiqueta("Buscar en personal registrado", consulta, vm::buscar, null)
            if (consulta.isNotBlank()) {
                ContenidoEstado(resultados) { lista ->
                    if (lista.isEmpty()) Text("Sin resultados", color = Blanco)
                    lista.take(6).forEach { t -> FilaTrabajador(t, t.id == seleccionado?.id) { vm.seleccionar(t) } }
                }
            }
        }
        if (movimiento == Movimiento.INGRESO) {
            TextButton(onClick = onProvisional, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("No está registrado → Registro provisional", color = Amarillo, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TarjetaSugerencia(s: Sugerencia, onConfirmar: () -> Unit, onBuscarManual: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjeta),
        color = Superficie,
        border = BorderStroke(2.dp, Amarillo),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${s.trabajador.apellidos}, ${s.trabajador.nombres}", style = MaterialTheme.typography.titleMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
            Text(s.trabajador.codigo, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
            Text("${s.porcentaje} % de coincidencia", style = MaterialTheme.typography.titleSmall, color = VerdeAzulado, fontWeight = FontWeight.Bold)
            BotonPrimario("Confirmar identidad", onClick = onConfirmar)
            BotonSecundario("Buscar manualmente", onClick = onBuscarManual)
        }
    }
}

@Composable
private fun FilaTrabajador(t: Trabajador, elegido: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(RadioTarjeta),
        color = Superficie.copy(alpha = 0.92f),
        border = BorderStroke(if (elegido) 2.dp else 0.5.dp, if (elegido) Amarillo else Borde),
    ) {
        androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) {
            Text("${t.apellidos}, ${t.nombres}", style = MaterialTheme.typography.titleMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
            Text(t.codigo, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
            val rango = t.rango?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "—"
            Text("Especialidad: ${t.especialidad.ifBlank { "—" }} · Rango: $rango", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
            Spacer(Modifier.height(4.dp))
            val destino = destinoEnmascarado(t)
            if (destino != null) {
                Text("WhatsApp $destino · verificado", style = MaterialTheme.typography.bodySmall, color = VerdeAzulado, fontWeight = FontWeight.SemiBold)
            } else {
                Text("Sin WhatsApp verificado: no se enviará comprobante", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
            }
        }
    }
}

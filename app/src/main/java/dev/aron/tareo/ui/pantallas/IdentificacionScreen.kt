package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.ui.IdentificacionViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.theme.Amarillo
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.RadioTarjeta
import dev.aron.tareo.ui.theme.Superficie
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado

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

    PantallaBase(
        kicker = if (movimiento == Movimiento.INGRESO) "Ingreso" else "Salida",
        titulo = "Identificación del personal",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Confirmar identificación", habilitado = seleccionado != null, onClick = {
                seleccionado?.let { onConfirmar(it.id) }
            })
        },
    ) {
        CampoConEtiqueta("Buscar en personal registrado (nombre o código)", consulta, vm::buscar, null)
        if (consulta.isNotBlank()) {
            ContenidoEstado(resultados) { lista ->
                if (lista.isEmpty()) Text("Sin resultados", color = Color.White)
                lista.take(6).forEach { t -> FilaTrabajador(t, t.id == seleccionado?.id) { vm.seleccionar(t) } }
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

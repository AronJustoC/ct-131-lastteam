package dev.aron.tareo.ui.pantallas

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.ui.ProvisionalViewModel
import dev.aron.tareo.ui.UiEstado
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.SelectorConEtiqueta
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.TextoSecundario

@Composable
fun RegistroProvisionalScreen(
    onVolver: () -> Unit,
    onGuardado: (Long) -> Unit,
    vm: ProvisionalViewModel = hiltViewModel(),
) {
    val estado by vm.estado.collectAsState()
    val datos = (estado as? UiEstado.Success)?.datos
    LaunchedEffect(datos?.asistenciaId) { datos?.asistenciaId?.let(onGuardado) }

    PantallaBase(
        kicker = "Situación B · No registrado",
        titulo = "Registro provisional",
        onVolver = onVolver,
        cta = datos?.let { d ->
            { BotonPrimario("Registrar y continuar tareo", habilitado = !d.guardando && d.asistenciaId == null, onClick = vm::guardar) }
        },
    ) {
        ContenidoEstado(estado) { d ->
            EstadoChip("Registro provisional — pendiente de completar", Provisional)
            CampoConEtiqueta("Nombres", d.nombres, { v -> vm.editar { it.copy(nombres = v) } }, null)
            SelectorConEtiqueta(
                "Tipo de documento", d.tipo.etiqueta, TipoDocumento.entries.map { it.etiqueta },
                { i -> vm.editar { it.copy(tipo = TipoDocumento.entries[i]) } },
            )
            CampoConEtiqueta("Número de documento", d.documento, { v -> vm.editar { it.copy(documento = v) } }, null)
            CampoConEtiqueta("Obra", d.obra, { v -> vm.editar { it.copy(obra = v) } }, null)
            d.error?.let { Text(it, color = Error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
            Text(
                "Acumula asistencia desde este registro. El registro completo habilita el pago.",
                color = TextoSecundario, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

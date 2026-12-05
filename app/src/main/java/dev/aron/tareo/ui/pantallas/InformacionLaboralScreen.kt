package dev.aron.tareo.ui.pantallas

import dev.aron.tareo.ui.theme.RadioCampo
import dev.aron.tareo.ui.theme.RadioTarjeta
import dev.aron.tareo.ui.theme.Borde

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.RadioGrande
import dev.aron.tareo.ui.theme.RadioMedio
import dev.aron.tareo.ui.theme.RadioPequeno
import dev.aron.tareo.ui.theme.Superficie
import dev.aron.tareo.ui.theme.TextoSecundario
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.aron.tareo.domain.Especialidades
import dev.aron.tareo.domain.Rango
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary

@Composable
fun InformacionLaboralScreen(vm: TareoViewModel, trabajadorId: Long, onVolver: () -> Unit, onGuardado: () -> Unit) {
    val trabajadores by vm.trabajadores.collectAsState()
    val trabajador = trabajadores.find { it.id == trabajadorId }
    var especialidad by rememberSaveable { mutableStateOf<String?>(null) }
    var rango by rememberSaveable { mutableStateOf<Rango?>(null) }
    var intento by rememberSaveable { mutableStateOf(false) }

    PantallaBase(
        kicker = "Paso 2 de 2",
        titulo = "Información laboral",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Guardar ficha", onClick = {
                intento = true
                val e = especialidad
                val r = rango
                if (e != null && r != null) vm.confirmarInformacionLaboral(trabajadorId, e, r, onGuardado)
            })
        },
    ) {
        trabajador?.let {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(RadioTarjeta),
                color = Superficie,
                border = BorderStroke(1.dp, Borde),
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${it.nombres} ${it.apellidos}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                    Text("${it.tipoDocumento.name} · ·····${it.numeroDocumento.takeLast(3)}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column {
            Text("Especialidad", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(RadioTarjeta),
                color = Superficie,
                border = BorderStroke(1.dp, Borde),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    Especialidades.TODAS.forEach { OpcionRadio(it, especialidad == it) { especialidad = it } }
                }
            }
            if (intento && especialidad == null) Text("Selecciona una especialidad", color = Error, style = MaterialTheme.typography.bodySmall)
        }
        Column {
            Text("Rango", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(RadioCampo),
                color = Superficie,
                border = BorderStroke(1.dp, Borde),
            ) {
                Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Rango.entries.forEach { r ->
                        val sel = rango == r
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(RadioPequeno))
                                .background(if (sel) NavyPrimary else Superficie)
                                .selectable(selected = sel, role = Role.RadioButton, onClick = { rango = r }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                r.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Superficie else NavyPrimary,
                            )
                        }
                    }
                }
            }
            if (intento && rango == null) Text("Selecciona un rango", color = Error, style = MaterialTheme.typography.bodySmall)
        }
        Text("La obra se asigna al registrar asistencia, no en la ficha.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
    }
}

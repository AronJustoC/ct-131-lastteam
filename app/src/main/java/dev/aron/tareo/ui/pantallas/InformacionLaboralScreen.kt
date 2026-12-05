package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.layout.Column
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
        kicker = "Información laboral",
        titulo = trabajador?.let { "${it.nombres} ${it.apellidos}" } ?: "Información laboral",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Guardar información laboral", onClick = {
                intento = true
                val e = especialidad
                val r = rango
                if (e != null && r != null) vm.confirmarInformacionLaboral(trabajadorId, e, r, onGuardado)
            })
        },
    ) {
        Column {
            Text("Especialidad", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
            Especialidades.TODAS.forEach { OpcionRadio(it, especialidad == it) { especialidad = it } }
            if (intento && especialidad == null) Text("Selecciona una especialidad", color = Error, style = MaterialTheme.typography.bodySmall)
        }
        Column {
            Text("Rango", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
            Rango.entries.forEach { r ->
                OpcionRadio(r.name.lowercase().replaceFirstChar { it.uppercase() }, rango == r) { rango = r }
            }
            if (intento && rango == null) Text("Selecciona un rango", color = Error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

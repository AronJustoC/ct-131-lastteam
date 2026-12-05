package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import dev.aron.tareo.R
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.ui.theme.Fondo
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.componentes.SuperficieTranslucida
import dev.aron.tareo.ui.theme.VerdeAzulado

@Composable
fun LogoTareo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_logo_tareo),
        contentDescription = "Logo Tareo en obra",
        modifier = modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
    )
}

/** Estructura común: contenido desplazable arriba y CTA fijo abajo. */
@Composable
fun PantallaBase(
    kicker: String,
    titulo: String,
    onVolver: (() -> Unit)?,
    cta: (@Composable () -> Unit)? = null,
    contenido: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Fondo)
            .systemBarsPadding()
            .imePadding(),
    ) {
        SuperficieTranslucida(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogoTareo()
            Spacer(Modifier.width(10.dp))
            Text("Tareo en obra", style = MaterialTheme.typography.titleMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (onVolver != null) TextButton(onClick = onVolver, modifier = Modifier.heightIn(min = 48.dp)) { Text("Volver", color = NavyPrimary) }
        }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(kicker.uppercase(), style = MaterialTheme.typography.labelMedium, color = VerdeAzulado, fontWeight = FontWeight.Bold)
            Text(titulo, style = MaterialTheme.typography.headlineSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
            contenido()
            Spacer(Modifier.height(8.dp))
        }
        if (cta != null) SuperficieTranslucida(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) { cta() }
        }
    }
}

@Composable
fun OpcionRadio(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = seleccionada, onClick = null)
        Spacer(Modifier.width(10.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = NavyPrimary)
    }
}

@Composable
fun FilaDato(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
        Text(valor, color = NavyPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

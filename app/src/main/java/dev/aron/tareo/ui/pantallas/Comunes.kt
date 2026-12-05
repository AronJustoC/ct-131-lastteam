package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.Image
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize as fms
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
import androidx.compose.ui.unit.sp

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
    Box(Modifier.fillMaxSize().background(NavyPrimary)) {
    FondoFoto()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogoTareo()
            Spacer(Modifier.width(10.dp))
            Text("TAREO EN OBRA", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            if (onVolver != null) TextButton(onClick = onVolver, modifier = Modifier.heightIn(min = 48.dp)) { Text("Volver", color = Color.White) }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(kicker, style = MaterialTheme.typography.labelMedium, color = EyebrowClaro, fontWeight = FontWeight.Bold)
                Text(titulo, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
            contenido()
            Spacer(Modifier.height(8.dp))
        }
        if (cta != null) SuperficieTranslucida(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { cta() }
        }
    }
    }
}

// Verde azulado aclarado para contraste sobre el overlay navy.
private val EyebrowClaro = Color(0xFF6FE0D2)

/** Foto de cuadrilla: blur en API 31+; en 26-30 sin blur y overlay más opaco. */
@Composable
private fun FondoFoto() {
    val blurOk = Build.VERSION.SDK_INT >= 31
    Box(Modifier.fms().clipToBounds()) {
        Image(
            painter = painterResource(R.drawable.fondo_cuadrilla),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fms().then(if (blurOk) Modifier.graphicsLayer { scaleX = 1.1f; scaleY = 1.1f }.blur(18.dp) else Modifier),
        )
        Box(Modifier.fms().background(NavyPrimary.copy(alpha = if (blurOk) 0.62f else 0.78f)))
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
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
    }
}

@Composable
fun FilaDato(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
        Text(valor, color = NavyPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Pinta Loading / Error y delega el contenido en Success. */
@Composable
fun <T> ContenidoEstado(estado: dev.aron.tareo.ui.UiEstado<T>, contenido: @Composable (T) -> Unit) {
    when (estado) {
        dev.aron.tareo.ui.UiEstado.Loading -> Text("Cargando…", color = Color.White, style = MaterialTheme.typography.bodyLarge)
        is dev.aron.tareo.ui.UiEstado.Error -> Text(estado.mensaje, color = Color.White, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        is dev.aron.tareo.ui.UiEstado.Success -> contenido(estado.datos)
    }
}

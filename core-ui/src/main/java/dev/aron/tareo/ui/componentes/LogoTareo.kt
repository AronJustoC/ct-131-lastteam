package dev.aron.tareo.ui.componentes

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.aron.tareo.ui.core.R
import dev.aron.tareo.ui.theme.Fondo
import dev.aron.tareo.ui.theme.TareoTheme

/**
 * Logo vectorial del sistema. Al ser un VectorDrawable se mantiene nítido en
 * cualquier tamaño (32 dp en cabecera, 120 dp en presentación).
 */
@Composable
fun LogoTareo(
    modifier: Modifier = Modifier,
    tamano: Dp = 36.dp,
    radio: Dp = 8.dp,
) {
    Image(
        painter = painterResource(R.drawable.ic_logo_tareo),
        contentDescription = "Logo Tareo en obra",
        modifier = modifier.size(tamano).clip(RoundedCornerShape(radio)),
    )
}

@Preview(showBackground = true, name = "Logo 32 dp")
@Composable
private fun LogoTareo32Preview() {
    TareoTheme {
        Surface(color = Fondo) {
            Box(Modifier.padding(16.dp)) { LogoTareo(tamano = 32.dp, radio = 7.dp) }
        }
    }
}

@Preview(showBackground = true, name = "Logo 120 dp")
@Composable
private fun LogoTareo120Preview() {
    TareoTheme {
        Surface(color = Fondo) {
            Column(Modifier.padding(16.dp)) {
                LogoTareo(tamano = 120.dp, radio = 24.dp)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

package dev.aron.tareo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TareoColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = Amarillo,
    onPrimaryContainer = NavyPrimary,
    secondary = VerdeAzulado,
    onSecondary = Color.White,
    background = Fondo,
    onBackground = NavyPrimary,
    surface = Superficie,
    onSurface = NavyPrimary,
    outline = Borde,
    outlineVariant = Borde,
    error = Error,
    onError = Color.White,
)

@Composable
fun TareoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TareoColorScheme,
        typography = Typography(),
        shapes = TareoShapes,
        content = content,
    )
}

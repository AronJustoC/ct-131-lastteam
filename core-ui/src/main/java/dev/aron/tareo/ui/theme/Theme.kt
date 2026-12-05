package dev.aron.tareo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val TareoColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Blanco,
    primaryContainer = Amarillo,
    onPrimaryContainer = NavyPrimary,
    secondary = VerdeAzulado,
    onSecondary = Blanco,
    background = Fondo,
    onBackground = NavyPrimary,
    surface = Superficie,
    onSurface = NavyPrimary,
    outline = Borde,
    outlineVariant = Borde,
    error = Error,
    onError = Blanco,
)

@Composable
fun TareoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TareoColorScheme,
        typography = TareoTypography,
        shapes = TareoShapes,
        content = content,
    )
}

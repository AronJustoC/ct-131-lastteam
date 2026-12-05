package dev.aron.tareo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val TareoColorScheme = lightColorScheme(
    primary = Tinta,
    onPrimary = Blanco,
    primaryContainer = Acento,
    onPrimaryContainer = Tinta,
    secondary = VerdeAzulado,
    onSecondary = Blanco,
    background = Fondo,
    onBackground = Tinta,
    surface = Superficie,
    onSurface = Tinta,
    onSurfaceVariant = TextoSecundario,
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

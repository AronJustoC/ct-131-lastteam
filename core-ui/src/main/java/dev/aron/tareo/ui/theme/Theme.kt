package dev.aron.tareo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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

/** Escala 12/14/16/18/24/32; títulos 700, etiquetas 500, cuerpo 400. */
private fun t(size: Int, peso: FontWeight, alto: Int) =
    TextStyle(fontSize = size.sp, fontWeight = peso, lineHeight = alto.sp)

val TareoTypography = Typography(
    headlineLarge = t(32, FontWeight.Bold, 40),
    headlineMedium = t(24, FontWeight.Bold, 32),
    headlineSmall = t(24, FontWeight.Bold, 32),
    titleLarge = t(18, FontWeight.Bold, 24),
    titleMedium = t(16, FontWeight.Bold, 22),
    titleSmall = t(14, FontWeight.Bold, 20),
    bodyLarge = t(16, FontWeight.Normal, 24),
    bodyMedium = t(14, FontWeight.Normal, 20),
    bodySmall = t(12, FontWeight.Normal, 16),
    labelLarge = t(16, FontWeight.Medium, 22),
    labelMedium = t(14, FontWeight.Medium, 20),
    labelSmall = t(12, FontWeight.Medium, 16),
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

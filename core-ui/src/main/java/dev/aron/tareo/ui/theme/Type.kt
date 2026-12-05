package dev.aron.tareo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Familia tipográfica del sistema. Inter es la fuente del canvas; si los .ttf
 * no están disponibles se usa la sans del sistema para conservar la escala y
 * los pesos. Para embeber Inter, agrega inter_regular/medium/bold en res/font
 * y reemplaza esta familia por FontFamily(Font(R.font.inter_regular), ...).
 */
val Inter = FontFamily.SansSerif

/** Escala 12/14/16/18/24/30/34; títulos 700, etiquetas 500, cuerpo 400. */
private fun t(size: Int, peso: FontWeight, alto: Int, tracking: Double = 0.0) =
    TextStyle(fontSize = size.sp, fontWeight = peso, lineHeight = alto.sp, fontFamily = Inter, letterSpacing = tracking.sp)

/** Kicker: mayúsculas pequeñas; el texto debe pasarse ya en mayúsculas. */
val EstiloKicker = t(12, FontWeight.Bold, 16, 1.0)

val TareoTypography = Typography(
    headlineLarge = t(34, FontWeight.Bold, 40, -0.5),
    headlineMedium = t(30, FontWeight.Bold, 36, -0.5),
    headlineSmall = t(24, FontWeight.Bold, 30, -0.3),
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

package dev.aron.tareo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val RadioPequeno = 10.dp
val RadioMedio = 12.dp
val RadioGrande = 14.dp
val RadioTarjeta = 20.dp

/** Botones pill del canvas (radio al 50 %). */
val FormaPill = RoundedCornerShape(50)

val TareoShapes = Shapes(
    extraSmall = RoundedCornerShape(RadioPequeno),
    small = RoundedCornerShape(RadioPequeno),
    medium = RoundedCornerShape(RadioMedio),
    large = RoundedCornerShape(RadioGrande),
    extraLarge = RoundedCornerShape(RadioGrande),
)

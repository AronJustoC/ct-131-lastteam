package dev.aron.tareo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val RadioPequeno = 10.dp
val RadioMedio = 16.dp
val RadioGrande = 16.dp
val RadioTarjeta = 24.dp
val RadioCampo = 16.dp

/** Botones y chips pill (999 dp). */
val FormaPill = RoundedCornerShape(999.dp)

val TareoShapes = Shapes(
    extraSmall = RoundedCornerShape(RadioPequeno),
    small = RoundedCornerShape(RadioPequeno),
    medium = RoundedCornerShape(RadioCampo),
    large = RoundedCornerShape(RadioTarjeta),
    extraLarge = RoundedCornerShape(RadioTarjeta),
)

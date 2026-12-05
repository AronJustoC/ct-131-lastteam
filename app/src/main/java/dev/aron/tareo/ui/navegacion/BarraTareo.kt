package dev.aron.tareo.ui.navegacion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.Superficie
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.NavyPrimary

private class Destino(val ruta: String, val prefijo: String, val etiqueta: String, val off: ImageVector, val on: ImageVector)

private val destinos = listOf(
    Destino("inicio", "inicio", "Inicio", Icons.Outlined.Home, Icons.Filled.Home),
    Destino("registroPersonal", "registroPersonal", "Personal", Icons.Outlined.Person, Icons.Filled.Person),
    Destino("identificacion/INGRESO", "identificacion", "Asistencia", Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle),
    Destino("cierre", "cierre", "Cierre", Icons.Outlined.Lock, Icons.Filled.Lock),
)

@Composable
fun BarraTareo(rutaActual: String?, onIr: (String) -> Unit) {
    NavigationBar(containerColor = Superficie, contentColor = NavyPrimary, tonalElevation = 0.dp) {
        destinos.forEach { d ->
            val sel = rutaActual?.startsWith(d.prefijo) == true
            val escala by animateFloatAsState(if (sel) 1f else 0.96f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "escala")
            NavigationBarItem(
                selected = sel,
                onClick = { if (!sel) onIr(d.ruta) },
                icon = {
                    Icon(
                        if (sel) d.on else d.off,
                        contentDescription = d.etiqueta,
                        modifier = Modifier.graphicsLayer { scaleX = escala; scaleY = escala },
                    )
                },
                label = { Text(d.etiqueta, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NavyPrimary, selectedTextColor = NavyPrimary, indicatorColor = Borde,
                    unselectedIconColor = TextoSecundario, unselectedTextColor = TextoSecundario,
                ),
            )
        }
    }
}

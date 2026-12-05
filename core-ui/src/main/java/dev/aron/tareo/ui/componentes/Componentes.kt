package dev.aron.tareo.ui.componentes

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.aron.tareo.ui.theme.Amarillo
import dev.aron.tareo.ui.theme.Borde
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.Observado
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.Fondo
import dev.aron.tareo.ui.theme.RadioMedio
import dev.aron.tareo.ui.theme.RadioTarjeta
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.RadioPequeno
import dev.aron.tareo.ui.theme.Superficie
import dev.aron.tareo.ui.theme.TareoTheme
import dev.aron.tareo.ui.theme.VerdeAzulado

private val FormaPill = RoundedCornerShape(50)

/** Escala 0.96 mientras el botón está presionado (spring, solo transform). */
@Composable
private fun BotonPill(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier,
    habilitado: Boolean,
    colores: androidx.compose.material3.ButtonColors,
    borde: BorderStroke?,
) {
    val fuente = remember { MutableInteractionSource() }
    val presionado by fuente.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "escalaBoton",
    )
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer { scaleX = escala; scaleY = escala },
        enabled = habilitado,
        shape = FormaPill,
        border = borde,
        colors = colores,
        interactionSource = fuente,
    ) {
        Text(text = texto, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun BotonPrimario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) = BotonPill(
    texto, onClick, modifier, habilitado,
    ButtonDefaults.buttonColors(
        containerColor = Amarillo,
        contentColor = NavyPrimary,
        disabledContainerColor = Borde,
        disabledContentColor = TextoSecundario,
    ),
    borde = null,
)

@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) = BotonPill(
    texto, onClick, modifier, habilitado,
    ButtonDefaults.buttonColors(
        containerColor = Superficie,
        contentColor = NavyPrimary,
        disabledContainerColor = Fondo,
        disabledContentColor = TextoSecundario,
    ),
    borde = BorderStroke(1.dp, Borde),
)

/** Fondo blanco al 85 %; difuminado solo en API 31+, sólido en versiones anteriores. */
@Composable
fun SuperficieTranslucida(
    modifier: Modifier = Modifier,
    blurRadio: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        val capa = Modifier.matchParentSize()
        if (Build.VERSION.SDK_INT >= 31) {
            Box(capa.blur(blurRadio).background(Superficie.copy(alpha = 0.85f)))
        } else {
            Box(capa.background(Superficie))
        }
        content()
    }
}

@Composable
fun EstadoChip(
    texto: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(RadioPequeno),
        color = Superficie.copy(alpha = 0.92f),
        contentColor = color,
    ) {
        Text(
            text = texto,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
fun TarjetaInfo(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjeta),
        color = Superficie.copy(alpha = 0.92f),
        border = BorderStroke(0.5.dp, Borde),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun CampoConEtiqueta(
    etiqueta: String,
    valor: String,
    onValor: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier,
    /** Campo copiado/solo lectura: fondo gris claro y nota a la derecha. */
    nota: String? = null,
) {
    val fondoCampo = if (nota != null) Color(0xFFEEF2F7) else Superficie.copy(alpha = 0.92f)
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = valor,
            onValueChange = onValor,
            modifier = Modifier.fillMaxWidth(),
            isError = error != null,
            singleLine = true,
            readOnly = nota != null,
            trailingIcon = nota?.let { n ->
                {
                    Text(
                        text = n,
                        modifier = Modifier.padding(end = 12.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextoSecundario,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                }
            },
            shape = RoundedCornerShape(RadioMedio),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = fondoCampo,
                unfocusedContainerColor = fondoCampo,
                errorContainerColor = fondoCampo,
                focusedBorderColor = NavyPrimary,
                unfocusedBorderColor = Borde,
                errorBorderColor = Error,
            ),
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = error,
                color = Error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Select tipo dropdown (canvas): valor actual con flecha, menú con opciones. */
@Composable
fun SelectorConEtiqueta(
    etiqueta: String,
    seleccion: String,
    opciones: List<String>,
    onSeleccion: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var abierto by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = Color.White,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Box {
            Surface(
                onClick = { abierto = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(RadioMedio),
                color = Superficie.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Borde),
            ) {
                androidx.compose.foundation.layout.Row(
                    Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(seleccion, Modifier.weight(1f), color = NavyPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text("▼", color = TextoSecundario, style = MaterialTheme.typography.labelSmall)
                }
            }
            androidx.compose.material3.DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                opciones.forEachIndexed { i, o ->
                    androidx.compose.material3.DropdownMenuItem(text = { Text(o) }, onClick = { abierto = false; onSeleccion(i) })
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4F6F9)
@Composable
private fun BotonPrimarioPreview() {
    TareoTheme {
        BotonPrimario(
            texto = "Guardar",
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4F6F9)
@Composable
private fun BotonSecundarioPreview() {
    TareoTheme {
        BotonSecundario(
            texto = "Cancelar",
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4F6F9)
@Composable
private fun EstadoChipPreview() {
    TareoTheme {
        EstadoChip(
            texto = "Confirmado",
            color = VerdeAzulado,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4F6F9)
@Composable
private fun TarjetaInfoPreview() {
    TareoTheme {
        TarjetaInfo(modifier = Modifier.padding(16.dp)) {
            Text(text = "Tarjeta de información")
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4F6F9)
@Composable
private fun CampoConEtiquetaPreview() {
    TareoTheme {
        CampoConEtiqueta(
            etiqueta = "DNI",
            valor = "",
            onValor = {},
            error = "Ingresa un DNI válido",
            modifier = Modifier.padding(16.dp),
        )
    }
}

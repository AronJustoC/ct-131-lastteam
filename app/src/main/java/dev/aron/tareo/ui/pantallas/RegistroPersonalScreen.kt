package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import dev.aron.tareo.ui.componentes.SelectorConEtiqueta
import dev.aron.tareo.ui.theme.Amarillo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.Validadores
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.CampoConEtiqueta
import dev.aron.tareo.ui.theme.Blanco
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.TextoSecundario

@Composable
fun RegistroPersonalScreen(vm: TareoViewModel, onVolver: () -> Unit, onGuardado: (Long) -> Unit) {
    var apellidos by rememberSaveable { mutableStateOf("") }
    var nombres by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf(TipoDocumento.DNI) }
    var documento by rememberSaveable { mutableStateOf("") }
    var celular by rememberSaveable { mutableStateOf("") }
    var mismoWhatsapp by rememberSaveable { mutableStateOf(true) }
    var whatsapp by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }
    var errorGuardado by rememberSaveable { mutableStateOf<String?>(null) }

    val whatsappEfectivo = if (mismoWhatsapp) celular else whatsapp
    val eApellidos = Validadores.textoRequerido(apellidos).takeIf { intento }
    val eNombres = Validadores.textoRequerido(nombres).takeIf { intento }
    val eDoc = Validadores.documento(tipo, documento).takeIf { intento }
    val eCelular = Validadores.celular(celular).takeIf { intento }
    val eWhatsapp = Validadores.celular(whatsappEfectivo).takeIf { intento }
    val eCorreo = Validadores.correo(correo).takeIf { intento }

    PantallaBase(
        kicker = "Paso 1 de 2",
        titulo = "Registro de personal",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Continuar a información laboral", onClick = {
                intento = true
                val ok = listOf(
                    Validadores.textoRequerido(apellidos), Validadores.textoRequerido(nombres),
                    Validadores.documento(tipo, documento), Validadores.celular(celular),
                    Validadores.celular(whatsappEfectivo), Validadores.correo(correo),
                ).all { it == null }
                if (ok) {
                    vm.registrarTrabajador(
                        Trabajador(
                            codigo = "",
                            apellidos = apellidos.trim(),
                            nombres = nombres.trim(),
                            tipoDocumento = tipo,
                            numeroDocumento = documento.trim(),
                            celular = celular.trim(),
                            celularWhatsapp = mismoWhatsapp,
                            correo = correo.trim(),
                            especialidad = "",
                            rango = null,
                            estado = EstadoRegistro.PROVISIONAL,
                        ),
                    ) { id, error ->
                        if (id != null) onGuardado(id) else errorGuardado = error
                    }
                }
            })
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoConEtiqueta("Apellidos", apellidos, { apellidos = it }, eApellidos, Modifier.weight(1f))
            CampoConEtiqueta("Nombres", nombres, { nombres = it }, eNombres, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectorConEtiqueta(
                "Tipo de documento", tipo.etiqueta, TipoDocumento.entries.map { it.etiqueta },
                { tipo = TipoDocumento.entries[it] }, Modifier.weight(1f),
            )
            CampoConEtiqueta("Número de documento", documento, { documento = it }, eDoc, Modifier.weight(1f))
        }
        CampoConEtiqueta("Celular para llamadas", celular, { celular = it }, eCelular)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = mismoWhatsapp, onCheckedChange = { mismoWhatsapp = it },
                colors = CheckboxDefaults.colors(checkedColor = Amarillo, checkmarkColor = NavyPrimary, uncheckedColor = Blanco),
            )
            Spacer(Modifier.width(4.dp))
            Text("Mi número de WhatsApp es el mismo que mi número de celular", color = Blanco, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        }
        CampoConEtiqueta(
            "Celular para WhatsApp",
            whatsappEfectivo,
            { if (!mismoWhatsapp) whatsapp = it },
            eWhatsapp,
            nota = if (mismoWhatsapp) "Copiado del celular" else null,
        )
        CampoConEtiqueta("Correo electrónico", correo, { correo = it }, eCorreo)
        Column {
            Text("Fotos de referencia", style = MaterialTheme.typography.labelSmall, color = Blanco, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            // Solo visual: sin captura todavía.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Frontal", "Perfil izquierdo", "Perfil derecho").forEach {
                    Box(
                        Modifier.weight(1f).height(96.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFDCE3EC)).padding(8.dp, 10.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) { Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFF3A4658), fontWeight = FontWeight.Bold) }
                }
            }
        }
        errorGuardado?.let {
            Text(it, color = Error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
        }
    }
}

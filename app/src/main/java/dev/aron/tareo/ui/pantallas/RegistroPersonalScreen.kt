package dev.aron.tareo.ui.pantallas

import androidx.compose.foundation.layout.Column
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
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary

@Composable
fun RegistroPersonalScreen(vm: TareoViewModel, onVolver: () -> Unit, onGuardado: (Long) -> Unit) {
    var apellidos by rememberSaveable { mutableStateOf("") }
    var nombres by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf(TipoDocumento.DNI) }
    var documento by rememberSaveable { mutableStateOf("") }
    var celular by rememberSaveable { mutableStateOf("") }
    var mismoWhatsapp by rememberSaveable { mutableStateOf(false) }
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
        kicker = "Registro de personal",
        titulo = "Datos del trabajador",
        onVolver = onVolver,
        cta = {
            BotonPrimario("Guardar y continuar", onClick = {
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
        CampoConEtiqueta("Apellidos", apellidos, { apellidos = it }, eApellidos)
        CampoConEtiqueta("Nombres", nombres, { nombres = it }, eNombres)
        Column {
            Text("Tipo de documento", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
            TipoDocumento.entries.forEach {
                OpcionRadio(it.etiqueta, tipo == it) { tipo = it }
            }
        }
        CampoConEtiqueta("Número de documento", documento, { documento = it }, eDoc)
        CampoConEtiqueta("Celular para llamadas", celular, { celular = it }, eCelular)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = mismoWhatsapp, onCheckedChange = { mismoWhatsapp = it })
            Spacer(Modifier.width(4.dp))
            Text("Mi número de WhatsApp es el mismo que mi número de celular", color = NavyPrimary, style = MaterialTheme.typography.bodyMedium)
        }
        CampoConEtiqueta(
            "Celular para WhatsApp",
            whatsappEfectivo,
            { if (!mismoWhatsapp) whatsapp = it },
            eWhatsapp,
        )
        CampoConEtiqueta("Correo", correo, { correo = it }, eCorreo)
        errorGuardado?.let {
            Text(it, color = Error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
        }
    }
}

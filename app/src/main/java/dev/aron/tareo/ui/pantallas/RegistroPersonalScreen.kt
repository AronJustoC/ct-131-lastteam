package dev.aron.tareo.ui.pantallas

import dev.aron.tareo.ui.theme.RadioCampo
import dev.aron.tareo.ui.theme.Borde

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import dev.aron.tareo.camara.CamaraEvidencia
import dev.aron.tareo.domain.Rostro
import dev.aron.tareo.domain.TipoRostro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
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
    // Las fotos viven aquí hasta que el trabajador tenga id (al confirmar el registro).
    var fotos by remember { mutableStateOf<Map<TipoRostro, Bitmap>>(emptyMap()) }
    var capturando by remember { mutableStateOf<TipoRostro?>(null) }
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var permisoCamara by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permisoCamara = it }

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
                        if (id == null) { errorGuardado = error; return@registrarTrabajador }
                        scope.launch {
                            try {
                                val rostros = withContext(Dispatchers.IO) { guardarFotos(contexto.filesDir, id, fotos) }
                                vm.guardarRostros(rostros)
                                onGuardado(id)
                            } catch (c: CancellationException) {
                                throw c
                            } catch (_: IOException) {
                                errorGuardado = "Trabajador registrado, pero no se pudieron guardar las fotos"
                            }
                        }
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
                colors = CheckboxDefaults.colors(checkedColor = NavyPrimary, checkmarkColor = Blanco, uncheckedColor = NavyPrimary),
            )
            Spacer(Modifier.width(4.dp))
            Text("Mi número de WhatsApp es el mismo que mi número de celular", color = NavyPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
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
            Text("Fotos de referencia", style = MaterialTheme.typography.labelSmall, color = TextoSecundario, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoRostro.entries.forEach { t ->
                    val foto = fotos[t]
                    Box(
                        Modifier.weight(1f).height(96.dp).clip(RoundedCornerShape(RadioCampo)).background(Borde)
                            .clickable { capturando = t },
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        foto?.let { Image(it.asImageBitmap(), t.etiqueta, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        Text(
                            t.etiqueta + if (foto != null) " ✓" else "", Modifier.padding(8.dp, 10.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (foto != null) Color.White else TextoSecundario, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            capturando?.let { t ->
                Spacer(Modifier.height(8.dp))
                Text("Capturando: ", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                if (permisoCamara) {
                    CamaraEvidencia(LocalDateTime::now) { foto -> fotos = fotos + (t to foto.imagen); capturando = null }
                } else {
                    BotonPrimario("Permitir cámara", onClick = { pedirPermiso.launch(Manifest.permission.CAMERA) })
                }
                Text("Cancelar", color = NavyPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { capturando = null }.padding(8.dp))
            }
        }
        errorGuardado?.let {
            Text(it, color = Error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Guarda cada foto en filesDir/rostros/<trabajadorId>/<tipo>.jpg y devuelve las filas a persistir. */
private fun guardarFotos(base: File, trabajadorId: Long, fotos: Map<TipoRostro, Bitmap>): List<Rostro> {
    val dir = File(base, "rostros/$trabajadorId")
    if (fotos.isNotEmpty() && !dir.isDirectory && !dir.mkdirs()) throw IOException("No se pudo crear el directorio de rostros")
    return fotos.map { (tipo, bmp) ->
        val archivo = File(dir, "${tipo.name.lowercase()}.jpg")
        archivo.outputStream().use { if (!bmp.compress(Bitmap.CompressFormat.JPEG, 90, it)) throw IOException("No se pudo guardar la foto") }
        Rostro(trabajadorId = trabajadorId, tipo = tipo, ruta = archivo.absolutePath)
    }
}

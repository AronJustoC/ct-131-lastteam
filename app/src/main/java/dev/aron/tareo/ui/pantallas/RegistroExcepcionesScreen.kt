package dev.aron.tareo.ui.pantallas

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.componentes.BotonSecundario
import dev.aron.tareo.ui.componentes.EstadoChip
import dev.aron.tareo.ui.componentes.TarjetaInfo
import dev.aron.tareo.ui.theme.Error
import dev.aron.tareo.ui.theme.NavyPrimary
import dev.aron.tareo.ui.theme.Provisional
import dev.aron.tareo.ui.theme.TextoSecundario
import dev.aron.tareo.ui.theme.VerdeAzulado

data class InterpretacionExcepcionUi(
    val id: Long,
    val persona: String,
    val descripcion: String,
    val estado: EstadoInterpretacionUi,
)

enum class EstadoInterpretacionUi { PROPUESTA, PENDIENTE, CONFIRMADA, DESCARTADA }

/** Captura texto y presenta cada propuesta por separado para decisión de la persona. */
@Composable
fun RegistroExcepcionesScreen(
    interpretaciones: List<InterpretacionExcepcionUi>,
    onInterpretar: (String) -> Unit,
    onConfirmar: (Long) -> Unit,
    onDescartar: (Long) -> Unit,
    onVolver: () -> Unit,
    mensajeError: String? = null,
) {
    val context = LocalContext.current
    var texto by remember { mutableStateOf("") }
    var dictando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var locale by remember { mutableStateOf("es-PE") }
    var localeFallbackUsado by remember { mutableStateOf(false) }
    var baseDictado by remember { mutableStateOf("") }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    fun pedirDictado() {
        aviso = null
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            aviso = "El dictado no está disponible en este dispositivo. Puedes escribir la excepción."
            return
        }
        val reconocido = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { speechRecognizer = it }
        baseDictado = texto.trimEnd().let { if (it.isEmpty()) "" else "$it " }
        locale = "es-PE"
        localeFallbackUsado = false

        fun iniciarReconocimiento(idioma: String) {
            reconocido.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { dictando = true }
                override fun onBeginningOfSpeech() { dictando = true }
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() { dictando = false }
                override fun onError(error: Int) {
                    dictando = false
                    val idiomaNoDisponible = error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                    if (idioma == "es-PE" && idiomaNoDisponible && !localeFallbackUsado) {
                        localeFallbackUsado = true
                        locale = "es-ES"
                        iniciarReconocimiento("es-ES")
                    } else {
                        aviso = if (idiomaNoDisponible) {
                            "No se pudo iniciar el dictado en español. Revisa los idiomas disponibles o escribe la excepción."
                        } else {
                            "No se entendió el dictado. Puedes intentarlo otra vez o escribir la excepción."
                        }
                    }
                }
                override fun onResults(results: Bundle?) {
                    dictando = false
                    val frase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (frase.isNotBlank()) {
                        texto = baseDictado + frase.trim()
                        aviso = if (idioma == "es-ES") "Dictado en español general (es-ES). Revisa el texto antes de interpretar." else "Revisa el texto antes de interpretar."
                    } else aviso = "No se obtuvo texto. Puedes escribir la excepción."
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val parcial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (parcial.isNotBlank()) {
                        texto = baseDictado + parcial.trim()
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, idioma)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            reconocido.startListening(intent)
        }
        iniciarReconocimiento(locale)
    }

    val permisoMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) pedirDictado()
        else aviso = "Sin permiso de micrófono. Escribe la excepción en el campo de texto."
    }

    PantallaBase(
        kicker = "Registro de excepciones",
        titulo = "Novedades de la jornada",
        onVolver = onVolver,
        cta = {
            BotonPrimario(
                texto = "Interpretar excepción",
                habilitado = texto.isNotBlank() && !dictando,
                onClick = { onInterpretar(texto) },
            )
        },
    ) {
        Text("Escribe o dicta el cambio. Revisa el texto original antes de interpretar.", color = TextoSecundario)
        OutlinedTextField(
            value = texto,
            onValueChange = { texto = it; aviso = null },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            label = { Text("Excepción del turno") },
            placeholder = { Text("Ej.: Luis tuvo solamente treinta minutos de refrigerio") },
            shape = RoundedCornerShape(12.dp),
        )
        BotonSecundario(
            texto = if (dictando) "Escuchando…" else "Dictar excepción",
            habilitado = !dictando,
            onClick = {
                val permitido = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (permitido) pedirDictado() else permisoMic.launch(Manifest.permission.RECORD_AUDIO)
            },
        )
        (mensajeError ?: aviso)?.let { mensaje ->
            Text(
                mensaje,
                color = if (mensajeError != null || mensaje.startsWith("Sin permiso")) Error else TextoSecundario,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (interpretaciones.isNotEmpty()) {
            Text("Revisa cada interpretación", color = NavyPrimary, style = MaterialTheme.typography.titleMedium)
            interpretaciones.forEach { item ->
                TarjetaInfo {
                    Text(item.persona, color = NavyPrimary, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(item.descripcion, color = NavyPrimary)
                    Spacer(Modifier.height(8.dp))
                    val estadoTexto = when (item.estado) {
                        EstadoInterpretacionUi.PROPUESTA -> "Propuesta · requiere confirmación"
                        EstadoInterpretacionUi.PENDIENTE -> "Pendiente · revisa la persona o el dato"
                        EstadoInterpretacionUi.CONFIRMADA -> "Confirmada"
                        EstadoInterpretacionUi.DESCARTADA -> "Descartada"
                    }
                    val estadoColor = when (item.estado) {
                        EstadoInterpretacionUi.CONFIRMADA -> VerdeAzulado
                        EstadoInterpretacionUi.DESCARTADA -> TextoSecundario
                        EstadoInterpretacionUi.PENDIENTE -> Provisional
                        EstadoInterpretacionUi.PROPUESTA -> NavyPrimary
                    }
                    EstadoChip(estadoTexto, estadoColor)
                    if (item.estado == EstadoInterpretacionUi.PROPUESTA || item.estado == EstadoInterpretacionUi.PENDIENTE) {
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.estado == EstadoInterpretacionUi.PROPUESTA) {
                                BotonPrimario("Confirmar", onClick = { onConfirmar(item.id) }, modifier = Modifier.weight(1f))
                            }
                            BotonSecundario("Descartar", onClick = { onDescartar(item.id) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

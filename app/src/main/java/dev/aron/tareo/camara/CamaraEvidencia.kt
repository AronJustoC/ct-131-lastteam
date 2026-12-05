package dev.aron.tareo.camara

import android.graphics.ImageFormat
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.aron.tareo.ui.componentes.BotonPrimario
import dev.aron.tareo.ui.theme.Error
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

@Composable
internal fun CamaraEvidencia(horaDisparo: () -> LocalDateTime, onFoto: (FotoCapturada) -> Unit) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val ejecutor = remember(contexto) { ContextCompat.getMainExecutor(contexto) }
    val vista = remember(contexto) {
        PreviewView(contexto).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    val captura = remember { ImageCapture.Builder().build() }
    var disponible by remember { mutableStateOf(false) }
    var tomando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(ciclo, vista, captura) {
        val futuro = ProcessCameraProvider.getInstance(contexto)
        val previa = Preview.Builder().build().apply { setSurfaceProvider(vista.surfaceProvider) }
        var proveedor: ProcessCameraProvider? = null
        var activa = true
        futuro.addListener({
            if (activa) try {
                val actual = futuro.get()
                proveedor = actual
                val camara = if (actual.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }
                actual.bindToLifecycle(ciclo, camara, previa, captura)
                disponible = true
            } catch (_: Exception) {
                error = "No se pudo abrir la cámara"
            }
        }, ejecutor)
        onDispose {
            activa = false
            proveedor?.unbind(previa, captura)
        }
    }

    Column {
        AndroidView(factory = { vista }, modifier = Modifier.fillMaxWidth().height(200.dp))
        Text("Encuadra únicamente al trabajador seleccionado.")
        BotonPrimario("Tomar foto", habilitado = disponible && !tomando, onClick = {
            if (tomando) return@BotonPrimario
            tomando = true
            error = null
            vista.display?.rotation?.let { captura.targetRotation = it }
            val horaReal = horaDisparo()
            captura.takePicture(ejecutor, object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val grados = image.imageInfo.rotationDegrees
                    val datos = image.use {
                        if (it.format != ImageFormat.JPEG) return@use null
                        val buffer = it.planes[0].buffer
                        ByteArray(buffer.remaining()).also { bytes -> buffer.get(bytes) }
                    }
                    scope.launch {
                        try {
                            checkNotNull(datos)
                            val bitmap = withContext(Dispatchers.Default) { EvidenciaFotografica.orientar(datos, grados) }
                            onFoto(FotoCapturada(bitmap, horaReal))
                        } catch (cancelada: CancellationException) {
                            throw cancelada
                        } catch (_: Exception) {
                            error = "No se pudo preparar la foto. Intenta nuevamente."
                        } finally {
                            tomando = false
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    tomando = false
                    error = "No se pudo tomar la foto. Intenta nuevamente."
                }
            })
        })
        error?.let { Text(it, color = Error) }
    }
}

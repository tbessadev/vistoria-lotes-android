package br.ufc.vistoria.ui

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import br.ufc.vistoria.data.Imagens
import java.io.File

/** Câmera dentro do próprio app (sem abrir outro aplicativo). */
@Composable
fun CameraCaptura(titulo: String, aoCapturar: (File) -> Unit, aoFechar: () -> Unit, aoErro: (String) -> Unit) {
    val ctx = LocalContext.current
    val dono = LocalLifecycleOwner.current
    val captura = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    var ocupado by remember { mutableStateOf(false) }
    val previewView = remember { PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(dono) {
        val futuro = ProcessCameraProvider.getInstance(ctx)
        futuro.addListener({
            try {
                val provedor = futuro.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                provedor.unbindAll()
                provedor.bindToLifecycle(dono, CameraSelector.DEFAULT_BACK_CAMERA, preview, captura)
            } catch (e: Exception) {
                aoErro("Não foi possível abrir a câmera: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose {
            try { ProcessCameraProvider.getInstance(ctx).get().unbindAll() } catch (_: Exception) {}
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        Text(
            titulo, color = Color.White,
            modifier = Modifier.statusBarsPadding().padding(16.dp).background(Color(0x88000000)).padding(horizontal = 10.dp, vertical = 6.dp),
        )
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = aoFechar, modifier = Modifier.weight(1f)) { Text("Fechar", color = Color.White) }
            Box(
                Modifier.size(76.dp).border(4.dp, Color.White, CircleShape).padding(8.dp)
                    .background(if (ocupado) Color.Gray else Color.White, CircleShape)
                    .clickable(enabled = !ocupado) {
                        ocupado = true
                        val arq = Imagens.novoArquivoTemporario(ctx)
                        captura.takePicture(
                            ImageCapture.OutputFileOptions.Builder(arq).build(),
                            ContextCompat.getMainExecutor(ctx),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    ocupado = false
                                    aoCapturar(arq)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    ocupado = false
                                    arq.delete()
                                    aoErro("Falha ao tirar a foto: ${exception.message}")
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) { if (ocupado) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp) }
            Box(Modifier.weight(1f))
        }
    }
}

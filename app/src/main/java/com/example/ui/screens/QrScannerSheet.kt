package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.QrCodec
import com.example.ui.components.PermissionGateCard
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.LocalObsidianStyle
import java.util.concurrent.Executors

@Composable
fun QrScannerDialog(
  onDismiss: () -> Unit,
  onQrDecoded: (String) -> Unit,
  onOpenSettings: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  val permLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }
  var decodedOnce by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.mgmt_qr_scan)) },
    text = {
      if (!hasCameraPermission) {
        PermissionGateCard(
          icon = ObsidianIcons.Camera,
          title = "Accès caméra requis",
          description = "La caméra est utilisée uniquement hors ligne pour lire le QR code vCard.",
          onRequestPermission = { permLauncher.launch(Manifest.permission.CAMERA) },
          onOpenSettings = onOpenSettings,
        )
      } else {
        val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
        DisposableEffect(Unit) {
          onDispose { analyzerExecutor.shutdown() }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, style.accent),
          ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                  val previewView = PreviewView(ctx)
                  val providerFuture = ProcessCameraProvider.getInstance(ctx)
                  providerFuture.addListener(
                    {
                      val provider = providerFuture.get()
                      val preview =
                        Preview.Builder().build().also {
                          it.surfaceProvider = previewView.surfaceProvider
                        }
                      val analysis =
                        ImageAnalysis.Builder()
                          .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                          .build()
                          .also { imgAnalysis ->
                            imgAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                              try {
                                val plane = imageProxy.planes.firstOrNull()
                                if (plane != null && !decodedOnce) {
                                  val buffer = plane.buffer
                                  val bytes = ByteArray(buffer.remaining())
                                  buffer.get(bytes)
                                  val text =
                                    QrCodec.decodeYuvFrame(
                                      bytes,
                                      imageProxy.width,
                                      imageProxy.height,
                                    )
                                  if (!text.isNullOrBlank()) {
                                    decodedOnce = true
                                    ContextCompat.getMainExecutor(ctx).execute {
                                      onQrDecoded(text)
                                    }
                                  }
                                }
                              } finally {
                                imageProxy.close()
                              }
                            }
                          }
                      runCatching {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                          lifecycleOwner,
                          CameraSelector.DEFAULT_BACK_CAMERA,
                          preview,
                          analysis,
                        )
                      }
                    },
                    ContextCompat.getMainExecutor(ctx),
                  )
                  previewView
                },
              )
            }
          }
          Text(
            text = "Placez le QR code vCard dans le cadre.",
            style = MaterialTheme.typography.bodyMedium,
            color = style.textSecondary,
          )
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

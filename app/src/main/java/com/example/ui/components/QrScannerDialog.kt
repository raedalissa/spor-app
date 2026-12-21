package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AttendanceOperationException
import com.example.model.QrTokenType
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.launch

@Composable
fun <T> QrScannerDialog(
  operationType: QrTokenType?,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSubmitQrCode: suspend (String) -> Result<T>,
  onSuccess: (T) -> Unit,
  autoRequestPermission: Boolean = true,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var permissionDeniedOnce by remember { mutableStateOf(false) }
  var permissionAutoRequested by remember { mutableStateOf(false) }
  var cameraUnavailable by remember { mutableStateOf(false) }
  var manualCode by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var lastCameraPayload by remember { mutableStateOf<String?>(null) }
  var lastCameraSubmitMs by remember { mutableStateOf(0L) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
      onResult = { granted ->
        hasCameraPermission = granted
        if (!granted) {
          permissionDeniedOnce = true
        }
      },
    )

  LaunchedEffect(autoRequestPermission, hasCameraPermission) {
    if (autoRequestPermission && !hasCameraPermission && !permissionAutoRequested) {
      permissionAutoRequested = true
      runCatching { permissionLauncher.launch(Manifest.permission.CAMERA) }
    }
  }

  fun submitCode(rawValue: String, fromCamera: Boolean = false) {
    val trimmed = rawValue.trim()
    if (trimmed.isEmpty() || isSubmitting) return
    if (fromCamera) {
      val now = System.currentTimeMillis()
      if (trimmed == lastCameraPayload && (now - lastCameraSubmitMs) < 1800L) {
        return
      }
      lastCameraPayload = trimmed
      lastCameraSubmitMs = now
    }
    isSubmitting = true
    errorMessage = null
    scope.launch {
      val res = onSubmitQrCode(trimmed)
      isSubmitting = false
      res.fold(
        onSuccess = { log -> onSuccess(log) },
        onFailure = { err ->
          val code = (err as? AttendanceOperationException)?.code
          errorMessage =
            if (code != null) {
              strings.attendanceErrorMessage(code)
            } else {
              strings.errorGenericOperation
            }
        },
      )
    }
  }

  val title =
    when (operationType) {
      null -> strings.smartQrScanTitle
      QrTokenType.ACADEMY_CHECK_IN -> strings.scanQrCheckInTitle
      QrTokenType.ACADEMY_CHECK_OUT -> strings.scanQrCheckOutTitle
      QrTokenType.COURSE_ATTENDANCE, QrTokenType.SESSION_ATTENDANCE -> strings.scanCourseQrAction
    }
  val instructionText =
    if (operationType == null) strings.smartQrScanInstruction else strings.scanQrInstruction

  SafeFormDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = title,
    icon = {
      Icon(
        imageVector = Icons.Rounded.QrCodeScanner,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    footer = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSubmitting,
        modifier = Modifier.testTag("qr_dialog_close_button"),
      ) {
        Text(strings.closeLabel)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = { submitCode(manualCode) },
        enabled = manualCode.isNotBlank() && !isSubmitting,
        modifier = Modifier.testTag("qr_manual_submit_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(strings.submitManualQrAction)
      }
    },
  ) {
    Text(
      text = instructionText,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (hasCameraPermission && !cameraUnavailable) {
      val cameraSetup = remember {
        runCatching {
          val controller = LifecycleCameraController(context)
          val options =
            BarcodeScannerOptions.Builder()
              .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
              .build()
          val scanner = BarcodeScanning.getClient(options)
          val executor = ContextCompat.getMainExecutor(context)
          controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
          val analyzer =
            MlKitAnalyzer(
              listOf(scanner),
              CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
              executor,
            ) { result ->
              val barcodes = result?.getValue(scanner) ?: return@MlKitAnalyzer
              val qr = barcodes.firstOrNull()?.rawValue?.trim()
              if (!qr.isNullOrBlank()) {
                submitCode(qr, fromCamera = true)
              }
            }
          controller.setImageAnalysisAnalyzer(executor, analyzer)
          controller.bindToLifecycle(lifecycleOwner)
          Triple(controller, scanner, analyzer)
        }.onFailure {
          cameraUnavailable = true
        }.getOrNull()
      }

      if (cameraSetup != null) {
        val (controller, scanner, _) = cameraSetup
        DisposableEffect(controller) {
          onDispose {
            runCatching { controller.clearImageAnalysisAnalyzer() }
            runCatching { controller.unbind() }
            runCatching { scanner.close() }
          }
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(210.dp)
              .clip(RoundedCornerShape(16.dp))
              .testTag("qr_camera_preview_box"),
        ) {
          AndroidView(
            factory = { ctx ->
              PreviewView(ctx).apply {
                this.controller = controller
                scaleType = PreviewView.ScaleType.FILL_CENTER
              }
            },
            modifier = Modifier.fillMaxSize(),
          )
        }
      } else {
        CameraFallbackBanner(
          message = strings.cameraScannerUnavailableHint,
          noVerifyNotice = strings.cameraPermissionDeniedNoVerifyNotice,
        )
      }
    } else if (!hasCameraPermission) {
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().testTag("camera_permission_denied_banner"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalAlignment = Alignment.Start,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CameraAlt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text =
                if (permissionDeniedOnce) {
                  strings.cameraPermissionDeniedHint
                } else {
                  strings.cameraPermissionRequired
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = strings.cameraPermissionDeniedNoVerifyNotice,
            style = MaterialTheme.typography.labelSmall,
            color = StatusAbsent,
            fontWeight = FontWeight.SemiBold,
          )
          OutlinedButton(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            modifier = Modifier.testTag("qr_request_camera_button"),
          ) {
            Text(strings.grantCameraPermissionAction)
          }
        }
      }
    } else {
      CameraFallbackBanner(
        message = strings.cameraScannerUnavailableHint,
        noVerifyNotice = strings.cameraPermissionDeniedNoVerifyNotice,
      )
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

    Text(
      text = strings.manualQrFallbackLabel,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
    OutlinedTextField(
      value = manualCode,
      onValueChange = {
        manualCode = it
        errorMessage = null
      },
      placeholder = { Text(strings.manualQrPlaceholder) },
      singleLine = true,
      enabled = !isSubmitting,
      modifier = Modifier.fillMaxWidth().testTag("qr_manual_input"),
    )

    if (errorMessage != null) {
      Surface(
        color = StatusAbsentContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("qr_scanner_error_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = StatusAbsent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = StatusAbsent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("qr_scanner_error_text"),
          )
        }
      }
    }
  }
}

@Composable
private fun CameraFallbackBanner(
  message: String,
  noVerifyNotice: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("camera_permission_denied_banner"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.CameraAlt,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = noVerifyNotice,
          style = MaterialTheme.typography.labelSmall,
          color = StatusAbsent,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

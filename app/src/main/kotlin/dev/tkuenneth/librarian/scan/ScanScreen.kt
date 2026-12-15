/*
 * Copyright 2026 Thomas Künneth
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.tkuenneth.librarian.scan

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.SurfaceRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.screenMargin

@Composable
fun ScanRoute(viewModel: ScanViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var hasCameraPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var cameraPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        cameraPermanentlyDenied =
            !granted && activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCameraPermission = context.hasCameraPermission()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val rotation = LocalView.current.display.rotation
    var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
    val squareScanArea = currentWindowAdaptiveInfoV2().windowSizeClass
        .isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
    LaunchedEffect(lifecycleOwner, hasCameraPermission, viewfinderSize, rotation, squareScanArea) {
        if (hasCameraPermission && viewfinderSize != IntSize.Zero) {
            try {
                viewModel.showCamera(
                    lifecycleOwner,
                    Viewfinder(viewfinderSize.width, viewfinderSize.height, rotation, squareScanArea),
                )
            } catch (_: SecurityException) {
                hasCameraPermission = false
            }
        }
    }
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val feedbackPending = (state as? ScanState.Found)?.feedbackPending == true
    SideEffect(feedbackPending) {
        if (feedbackPending) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            viewModel.feedbackGiven()
        }
    }
    ScanScreen(
        hasCameraPermission = hasCameraPermission,
        cameraPermanentlyDenied = cameraPermanentlyDenied,
        squareScanArea = squareScanArea,
        surfaceRequest = surfaceRequest,
        state = state,
        onRequestCameraPermission = { permissionRequest.launch(Manifest.permission.CAMERA) },
        onOpenSettings = { context.openAppSettings() },
        onViewfinderSize = { viewfinderSize = it },
        onDownloadModel = viewModel::downloadModel,
        onSave = viewModel::save,
        onResume = viewModel::resume,
    )
}

@Composable
fun ScanScreen(
    hasCameraPermission: Boolean,
    cameraPermanentlyDenied: Boolean,
    squareScanArea: Boolean,
    surfaceRequest: SurfaceRequest?,
    state: ScanState,
    onRequestCameraPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onViewfinderSize: (IntSize) -> Unit,
    onDownloadModel: () -> Unit,
    onSave: () -> Unit,
    onResume: () -> Unit,
) {
    val margin = screenMargin()
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged(onViewfinderSize)
        ) {
            if (hasCameraPermission) {
                surfaceRequest?.let { request ->
                    CameraXViewfinder(surfaceRequest = request, modifier = Modifier.fillMaxSize())
                }
                if (squareScanArea) {
                    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA)
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(SCAN_AREA_SCRIM_TAG)
                            .drawBehind {
                                val side = size.minDimension
                                val band = Size((size.width - side) / 2, (size.height - side) / 2)
                                if (band.height > 0) {
                                    drawRect(scrim, size = Size(size.width, band.height))
                                    drawRect(scrim, Offset(0f, band.height + side), Size(size.width, band.height))
                                } else {
                                    drawRect(scrim, size = Size(band.width, size.height))
                                    drawRect(scrim, Offset(band.width + side, 0f), Size(band.width, size.height))
                                }
                            }
                    )
                }
                val overlayModifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(margin)
                    .fillMaxWidth()
                when (state) {
                    ScanState.Scanning -> Unit
                    ScanState.ModelMissing -> ModelMissingCard(onDownloadModel, overlayModifier)
                    is ScanState.ModelDownloading ->
                        ProgressCard(stringResource(R.string.model_downloading), state.fraction, overlayModifier)
                    ScanState.ModelStarting -> ProgressCard(stringResource(R.string.model_starting), null, overlayModifier)
                    ScanState.ModelStartFailed -> MessageCard(stringResource(R.string.model_start_failed), overlayModifier)
                    is ScanState.Stored -> StoredRecordCard(state.record, state.cover, onResume, overlayModifier)
                    is ScanState.New -> NewRecordCard(state.record, state.cover, onSave, onResume, overlayModifier)
                    ScanState.Failed -> MessageCard(stringResource(R.string.model_failed), overlayModifier)
                }
            } else {
                CameraPermissionRequest(
                    permanentlyDenied = cameraPermanentlyDenied,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .safeDrawingPadding()
                        .padding(margin),
                )
            }
        }
    }
}

@Composable
private fun CameraPermissionRequest(
    permanentlyDenied: Boolean,
    onRequestCameraPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                if (permanentlyDenied) R.string.camera_permission_denied else R.string.camera_permission_rationale
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = if (permanentlyDenied) onOpenSettings else onRequestCameraPermission,
            shapes = ButtonDefaults.shapes(),
        ) {
            Text(stringResource(if (permanentlyDenied) R.string.open_settings else R.string.allow_camera))
        }
    }
}

@Composable
private fun ModelMissingCard(onDownloadModel: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(text = stringResource(R.string.model_missing), style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onDownloadModel, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.download_model))
            }
        }
    }
}

@Composable
private fun ProgressCard(message: String, fraction: Float?, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text = message, style = MaterialTheme.typography.bodyLarge)
            if (fraction == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun MessageCard(message: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Text(text = message, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun StoredRecordCard(
    record: RecognizedRecord,
    cover: Bitmap?,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onResume, modifier = modifier) {
        RecordContent(
            record = record,
            cover = cover,
            icon = R.drawable.ic_check_circle_filled,
            tint = if (isSystemInDarkTheme()) StoredDark else StoredLight,
            status = stringResource(R.string.record_stored),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun NewRecordCard(
    record: RecognizedRecord,
    cover: Bitmap?,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RecordContent(
                record = record,
                cover = cover,
                icon = R.drawable.ic_cancel_filled,
                tint = MaterialTheme.colorScheme.error,
                status = stringResource(R.string.record_new),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.dismiss))
                }
                Button(onClick = onSave, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

@Composable
private fun RecordContent(
    record: RecognizedRecord,
    cover: Bitmap?,
    icon: Int,
    tint: Color,
    status: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cover != null) {
            Image(
                bitmap = cover.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(COVER_SIZE)
                    .clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop,
            )
        }
        Icon(painter = painterResource(icon), contentDescription = null, tint = tint)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = record.album, style = MaterialTheme.typography.titleLarge)
            Text(text = record.artist, style = MaterialTheme.typography.bodyLarge)
            Text(text = stringResource(record.kind.label), style = MaterialTheme.typography.labelLarge)
            Text(text = status, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    try {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts(PACKAGE_SCHEME, packageName, null)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.settings_not_found, Toast.LENGTH_LONG).show()
    }
}

private const val PACKAGE_SCHEME = "package"
private const val SCRIM_ALPHA = 0.32f
private val COVER_SIZE = 72.dp
internal const val SCAN_AREA_SCRIM_TAG = "scanAreaScrim"
private val StoredLight = Color(0xFF2E7D32)
private val StoredDark = Color(0xFF81C995)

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
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.SurfaceRequest
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tkuenneth.librarian.DialogButton
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.SingleBadge
import dev.tkuenneth.librarian.StatusBarProtection
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.screenMargin
import dev.tkuenneth.librarian.startActivityCatching
import kotlinx.coroutines.flow.filter

@Composable
fun ScanRoute(onShowInLibrary: () -> Unit, viewModel: ScanViewModel = hiltViewModel()) {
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
    val rotation by rememberDisplayRotation()
    var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(lifecycleOwner, hasCameraPermission) {
        if (hasCameraPermission) {
            val viewfinders = snapshotFlow { Viewfinder(viewfinderSize.width, viewfinderSize.height, rotation) }
                .filter { it.width > 0 && it.height > 0 }
            try {
                viewModel.showCamera(lifecycleOwner, viewfinders)
            } catch (_: SecurityException) {
                hasCameraPermission = false
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.stopWaitingForPicture() }
    }
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tapFocus by viewModel.tapFocus.collectAsStateWithLifecycle()
    ReportDrawnWhen { !hasCameraPermission || surfaceRequest != null }
    ScanScreen(
        hasCameraPermission = hasCameraPermission,
        cameraPermanentlyDenied = cameraPermanentlyDenied,
        surfaceRequest = surfaceRequest,
        state = state,
        tapFocus = tapFocus,
        onRequestCameraPermission = { permissionRequest.launch(Manifest.permission.CAMERA) },
        onOpenSettings = { context.openAppSettings() },
        onViewfinderSize = { viewfinderSize = it },
        onTapToFocus = viewModel::tapToFocus,
        onDownloadModel = viewModel::downloadModel,
        onCapture = viewModel::capture,
        onSave = viewModel::save,
        onResume = viewModel::resume,
        onShowInLibrary = {
            viewModel.showInLibrary()
            onShowInLibrary()
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScanScreen(
    hasCameraPermission: Boolean,
    cameraPermanentlyDenied: Boolean,
    surfaceRequest: SurfaceRequest?,
    state: ScanState,
    tapFocus: TapFocus?,
    onRequestCameraPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onViewfinderSize: (IntSize) -> Unit,
    onTapToFocus: (Offset, Int) -> Unit,
    onDownloadModel: () -> Unit,
    onCapture: () -> Unit,
    onSave: () -> Unit,
    onResume: () -> Unit,
    onShowInLibrary: () -> Unit,
) {
    val margin = screenMargin()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            CaptureButton(visible = hasCameraPermission && state == ScanState.Ready, onCapture = onCapture)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged(onViewfinderSize)
        ) {
            if (hasCameraPermission) {
                surfaceRequest?.let { request ->
                    CameraXViewfinder(
                        surfaceRequest = request,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(VIEWFINDER_TAG),
                        isTapToFocusEnabled = true,
                        onTapToFocus = onTapToFocus,
                        autoCancelDurationMillis = TAP_FOCUS_MILLIS,
                    )
                }
                tapFocus?.let { FocusRing(it) }
                val overlayModifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(innerPadding)
                    .padding(margin)
                    .fillMaxWidth()
                when (state) {
                    ScanState.Ready -> Unit
                    ScanState.Recognizing -> ContainedLoadingIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag(RECOGNIZING_TAG)
                    )
                    ScanState.NotRecognized -> MessageDialog(stringResource(R.string.not_recognized), onResume)
                    ScanState.ModelMissing -> ModelMissingCard(onDownloadModel, overlayModifier)
                    is ScanState.ModelDownloading ->
                        ProgressCard(stringResource(R.string.model_downloading), state.fraction, overlayModifier)
                    ScanState.ModelStarting -> ProgressCard(stringResource(R.string.model_starting), null, overlayModifier)
                    ScanState.ModelStartFailed -> ModelCard(stringResource(R.string.model_start_failed), overlayModifier)
                    is ScanState.Stored -> RecordDialog(
                        record = state.record,
                        cover = state.cover,
                        confirmLabel = stringResource(R.string.show_in_library),
                        onConfirm = onShowInLibrary,
                        onDismiss = onResume,
                    )
                    is ScanState.New -> RecordDialog(
                        record = state.record,
                        cover = state.cover,
                        confirmLabel = stringResource(R.string.save),
                        onConfirm = onSave,
                        onDismiss = onResume,
                    )
                    ScanState.Failed -> MessageDialog(stringResource(R.string.model_failed), onResume)
                }
            } else {
                CameraPermissionRequest(
                    permanentlyDenied = cameraPermanentlyDenied,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(innerPadding)
                        .padding(margin),
                )
            }
            StatusBarProtection()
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
        MainActionButton(
            label = stringResource(if (permanentlyDenied) R.string.open_settings else R.string.allow_camera),
            onClick = if (permanentlyDenied) onOpenSettings else onRequestCameraPermission,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainActionButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        modifier = modifier.heightIn(height),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = false, hasEndIcon = false),
    ) {
        Text(text = label, style = ButtonDefaults.textStyleFor(height))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModelCard(message: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit = {}) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Text(text = message, style = MaterialTheme.typography.titleLargeEmphasized)
            content()
        }
    }
}

@Composable
private fun ModelMissingCard(onDownloadModel: () -> Unit, modifier: Modifier = Modifier) {
    ModelCard(message = stringResource(R.string.model_missing), modifier = modifier) {
        MainActionButton(
            label = stringResource(R.string.download_model),
            onClick = onDownloadModel,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressCard(message: String, fraction: Float?, modifier: Modifier = Modifier) {
    ModelCard(message = message, modifier = modifier) {
        if (fraction == null) {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            val animatedFraction by animateFloatAsState(fraction, ProgressIndicatorDefaults.ProgressAnimationSpec)
            LinearWavyProgressIndicator(progress = { animatedFraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MessageDialog(message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(stringResource(R.string.dismiss), onDismiss) },
        text = { Text(message) },
    )
}

@Composable
private fun RecordDialog(
    record: RecognizedRecord,
    cover: Bitmap,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(confirmLabel, onConfirm) },
        dismissButton = { DialogButton(stringResource(R.string.dismiss), onDismiss) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.clip(MaterialTheme.shapes.medium)) {
                    Image(
                        bitmap = cover.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth,
                    )
                    if (record.kind == RecordKind.Single) SingleBadge()
                }
                Text(text = record.artist, style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
                Text(text = record.album, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FocusRing(focus: TapFocus) {
    val scale by animateFloatAsState(
        targetValue = if (focus.isFocused) FOCUSED_RING_SCALE else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    Box(
        modifier = Modifier
            .absoluteOffset {
                val radius = FOCUS_RING_SIZE.toPx() / 2
                (focus.position - Offset(radius, radius)).round()
            }
            .testTag(FOCUS_TAG)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(FOCUS_RING_SIZE)
            .border(FOCUS_RING_WIDTH, Color.White, CircleShape)
    )
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivityCatching(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts(PACKAGE_SCHEME, packageName, null)),
        R.string.settings_not_found,
    )
}

private const val PACKAGE_SCHEME = "package"
private val FOCUS_RING_SIZE = 56.dp
private val FOCUS_RING_WIDTH = 2.dp
private const val FOCUSED_RING_SCALE = 0.8f
internal const val RECOGNIZING_TAG = "recognizing"
internal const val VIEWFINDER_TAG = "viewfinder"
internal const val FOCUS_TAG = "focus"

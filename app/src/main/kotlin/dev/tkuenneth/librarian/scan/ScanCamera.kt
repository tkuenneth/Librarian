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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Rational
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.guava.await

data class Viewfinder(val width: Int, val height: Int, val rotation: Int)

private fun Viewfinder.showsTheSameAreaAs(other: Viewfinder): Boolean =
    width == other.width && height == other.height && (rotation - other.rotation) % 2 == 0

interface ScanCamera {
    val surfaceRequest: StateFlow<SurfaceRequest?>
    val frames: Flow<Bitmap>
    suspend fun show(lifecycleOwner: LifecycleOwner, viewfinders: Flow<Viewfinder>)
    suspend fun focus()
}

class CameraXScanCamera @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ScanCamera {

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    override val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private var camera: Camera? = null

    private val preview = Preview.Builder().build().apply {
        setSurfaceProvider { request -> _surfaceRequest.value = request }
    }

    private val analysis = ImageAnalysis.Builder()
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .setResolutionSelector(
            ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(ANALYSIS_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                )
                .build()
        )
        .build()

    override val frames: Flow<Bitmap> = callbackFlow {
        val executor = Executors.newSingleThreadExecutor()
        analysis.setAnalyzer(executor) { image ->
            image.use { trySendBlocking(it.visibleArea()) }
        }
        awaitClose {
            analysis.clearAnalyzer()
            executor.shutdown()
        }
    }.buffer(Channel.RENDEZVOUS)

    override suspend fun show(lifecycleOwner: LifecycleOwner, viewfinders: Flow<Viewfinder>) {
        val cameraProvider = ProcessCameraProvider.awaitInstance(context)
        var bound: Pair<Viewfinder, SessionConfig>? = null
        try {
            viewfinders.collect { viewfinder ->
                preview.targetRotation = viewfinder.rotation
                analysis.targetRotation = viewfinder.rotation
                if (bound?.first?.showsTheSameAreaAs(viewfinder) != true) {
                    val session = session(viewfinder)
                    camera = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, session)
                    bound = viewfinder to session
                }
            }
        } finally {
            bound?.let { (_, session) -> cameraProvider.unbind(session) }
            camera = null
            _surfaceRequest.value = null
        }
    }

    override suspend fun focus() {
        val cameraControl = camera?.cameraControl ?: return
        val center = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(CENTER, CENTER)
        val action = FocusMeteringAction.Builder(center, FocusMeteringAction.FLAG_AF).build()
        try {
            cameraControl.startFocusAndMetering(action).await()
        } catch (_: CameraControl.OperationCanceledException) {
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun session(viewfinder: Viewfinder): SessionConfig {
        val viewPort = ViewPort.Builder(Rational(viewfinder.width, viewfinder.height), viewfinder.rotation)
            .setScaleType(ViewPort.FILL_CENTER)
            .build()
        return SessionConfig.Builder(preview, analysis).setViewPort(viewPort).build()
    }

    private companion object {
        val ANALYSIS_SIZE = Size(1920, 1440)
        const val CENTER = 0.5f
    }
}

private fun ImageProxy.visibleArea(): Bitmap {
    val upright = Matrix().apply { postRotate(imageInfo.rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(
        toBitmap(), cropRect.left, cropRect.top, cropRect.width(), cropRect.height(), upright, true
    )
}

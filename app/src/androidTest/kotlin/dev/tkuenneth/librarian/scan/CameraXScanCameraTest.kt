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
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Surface
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.google.common.truth.Truth.assertThat
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CameraXScanCameraTest {

    @get:Rule
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val camera = runBlocking(Dispatchers.Main) { CameraXScanCamera(context) }
    private val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)

    private val surfaceRequests = mutableListOf<SurfaceRequest>()

    private fun <T> showing(viewfinders: Flow<Viewfinder>, block: suspend () -> T): T = runBlocking {
        val showing = launch(Dispatchers.Main) { camera.show(lifecycleOwner, viewfinders) }
        val previewing = launch(Dispatchers.Main) {
            camera.surfaceRequest.filterNotNull().collect { request ->
                surfaceRequests += request
                val texture = SurfaceTexture(0).apply {
                    setDefaultBufferSize(request.resolution.width, request.resolution.height)
                }
                val surface = Surface(texture)
                request.provideSurface(surface, context.mainExecutor) {
                    surface.release()
                    texture.release()
                }
            }
        }
        try {
            withTimeout(FIRST_FRAME_TIMEOUT_MILLIS) { block() }
        } finally {
            previewing.cancelAndJoin()
            showing.cancelAndJoin()
        }
    }

    private fun firstFrame(viewfinder: Viewfinder): Bitmap = showing(MutableStateFlow(viewfinder)) { camera.frames.first() }

    private fun Bitmap.turned(): Bitmap =
        Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(HALF_TURN) }, true)

    private fun Bitmap.differenceTo(other: Bitmap): Double {
        val mine = scale(COMPARED_SIDE, COMPARED_SIDE)
        val theirs = other.scale(COMPARED_SIDE, COMPARED_SIDE)
        return (0 until COMPARED_SIDE * COMPARED_SIDE).sumOf {
            val x = it % COMPARED_SIDE
            val y = it / COMPARED_SIDE
            abs(Color.green(mine[x, y]) - Color.green(theirs[x, y]))
        } / (COMPARED_SIDE * COMPARED_SIDE).toDouble()
    }

    @Test
    fun frames_areLargerThanCameraXDeliversByDefault() {
        val frame = firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0))
        assertThat(frame.width).isGreaterThan(DEFAULT_ANALYSIS_SHORT_SIDE)
    }

    @Test
    fun theWholePreview_deliversUprightFramesWithItsProportions() {
        val frame = firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0))
        assertThat(frame.width.toFloat() / frame.height)
            .isWithin(PROPORTION_TOLERANCE)
            .of(PREVIEW_WIDTH.toFloat() / PREVIEW_HEIGHT)
    }

    @Test
    fun turningTheDeviceUpsideDown_turnsTheFramesOfTheRunningCamera() {
        val viewfinders = MutableStateFlow(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0))
        showing(viewfinders) {
            val before = camera.frames.first { it.differenceTo(it.turned()) > CLEAR_DIFFERENCE }
            viewfinders.value = viewfinders.value.copy(rotation = Surface.ROTATION_180)
            camera.frames.first { it.turned().differenceTo(before) < it.differenceTo(before) / 2 }
        }
        assertThat(surfaceRequests).hasSize(1)
    }

    @Test
    fun turningTheDeviceOnItsSide_deliversFramesInTheNewProportions() {
        val viewfinders = MutableStateFlow(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0))
        val frame = showing(viewfinders) {
            camera.frames.first()
            viewfinders.value = Viewfinder(PREVIEW_HEIGHT, PREVIEW_WIDTH, Surface.ROTATION_90)
            camera.frames.first { it.width > it.height }
        }
        assertThat(frame.width.toFloat() / frame.height)
            .isWithin(PROPORTION_TOLERANCE)
            .of(PREVIEW_HEIGHT.toFloat() / PREVIEW_WIDTH)
    }

    @Test
    fun focusing_replacesTheFocusThatWasRunning() {
        val replaced = showing(MutableStateFlow(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0))) {
            camera.frames.first()
            withContext(Dispatchers.Main) {
                val running = ProcessCameraProvider.awaitInstance(context)
                    .bindToLifecycle(TestLifecycleOwner(Lifecycle.State.RESUMED), CameraSelector.DEFAULT_BACK_CAMERA)
                    .cameraControl
                    .startFocusAndMetering(
                        FocusMeteringAction.Builder(SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(0f, 0f)).build()
                    )
                camera.focus()
                runCatching { running.await() }.exceptionOrNull()
            }
        }
        assertThat(replaced).isInstanceOf(CameraControl.OperationCanceledException::class.java)
    }

    @Test
    fun onceTheCameraIsNoLongerShown_thePreviewIsGone() {
        firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0))
        assertThat(camera.surfaceRequest.value).isNull()
    }

    private companion object {
        const val PREVIEW_WIDTH = 1080
        const val HALF_TURN = 180f
        const val COMPARED_SIDE = 32
        const val CLEAR_DIFFERENCE = 10.0
        const val PREVIEW_HEIGHT = 1920
        const val PROPORTION_TOLERANCE = 0.02f
        const val DEFAULT_ANALYSIS_SHORT_SIDE = 480
        const val FIRST_FRAME_TIMEOUT_MILLIS = 30_000L
    }
}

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
import android.graphics.SurfaceTexture
import android.view.Surface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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

    private fun firstFrame(viewfinder: Viewfinder): Bitmap = runBlocking {
        val showing = launch(Dispatchers.Main) { camera.show(lifecycleOwner, viewfinder) }
        val previewing = launch(Dispatchers.Main) {
            val request = camera.surfaceRequest.filterNotNull().first()
            val texture = SurfaceTexture(0).apply {
                setDefaultBufferSize(request.resolution.width, request.resolution.height)
            }
            val surface = Surface(texture)
            request.provideSurface(surface, context.mainExecutor) {
                surface.release()
                texture.release()
            }
        }
        try {
            withTimeout(FIRST_FRAME_TIMEOUT_MILLIS) { camera.frames.first() }
        } finally {
            previewing.cancelAndJoin()
            showing.cancelAndJoin()
        }
    }

    @Test
    fun aSquareScanArea_deliversSquareFrames() {
        val frame = firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0, squareScanArea = true))
        assertThat(frame.width).isGreaterThan(0)
        assertThat(frame.width).isEqualTo(frame.height)
    }

    @Test
    fun frames_areLargerThanCameraXDeliversByDefault() {
        val frame = firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0, squareScanArea = true))
        assertThat(frame.width).isGreaterThan(DEFAULT_ANALYSIS_SHORT_SIDE)
    }

    @Test
    fun theWholePreview_deliversUprightFramesWithItsProportions() {
        val frame = firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0, squareScanArea = false))
        assertThat(frame.width.toFloat() / frame.height)
            .isWithin(PROPORTION_TOLERANCE)
            .of(PREVIEW_WIDTH.toFloat() / PREVIEW_HEIGHT)
    }

    @Test
    fun onceTheCameraIsNoLongerShown_thePreviewIsGone() {
        firstFrame(Viewfinder(PREVIEW_WIDTH, PREVIEW_HEIGHT, Surface.ROTATION_0, squareScanArea = true))
        assertThat(camera.surfaceRequest.value).isNull()
    }

    private companion object {
        const val PREVIEW_WIDTH = 1080
        const val PREVIEW_HEIGHT = 1920
        const val PROPORTION_TOLERANCE = 0.02f
        const val DEFAULT_ANALYSIS_SHORT_SIDE = 480
        const val FIRST_FRAME_TIMEOUT_MILLIS = 30_000L
    }
}

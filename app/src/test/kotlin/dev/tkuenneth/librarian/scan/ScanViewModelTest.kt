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

import android.graphics.Bitmap
import dev.tkuenneth.librarian.testsupport.FakeMediaRecognizer
import dev.tkuenneth.librarian.testsupport.FakeScanCamera
import dev.tkuenneth.librarian.testsupport.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ScanViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val camera = FakeScanCamera()
    private val frame = Bitmap.createBitmap(FRAME_SIZE, FRAME_SIZE, Bitmap.Config.ARGB_8888)

    @Test
    fun aFrameTheModelRecognizes_isPublished() = runTest {
        val recognizer = FakeMediaRecognizer(recognized = ALBUM)
        val viewModel = ScanViewModel(camera, recognizer)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.recognized.collect() }

        camera.frames.emit(frame)

        assertEquals(listOf(frame), recognizer.frames)
        assertEquals(ALBUM, viewModel.recognized.value)
    }

    @Test
    fun aFrameTheModelDoesNotRecognize_publishesNothing() = runTest {
        val recognizer = FakeMediaRecognizer(recognized = null)
        val viewModel = ScanViewModel(camera, recognizer)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.recognized.collect() }

        camera.frames.emit(frame)

        assertEquals(listOf(frame), recognizer.frames)
        assertNull(viewModel.recognized.value)
    }

    @Test
    fun withoutAModel_noFramesAreTakenFromTheCamera() = runTest {
        val viewModel = ScanViewModel(camera, FakeMediaRecognizer(isAvailable = false, recognized = ALBUM))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.recognized.collect() }

        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun withAModel_framesAreTakenOnlyWhileTheResultIsObserved() = runTest {
        val viewModel = ScanViewModel(camera, FakeMediaRecognizer(recognized = ALBUM))
        assertEquals(0, camera.frames.subscriptionCount.value)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.recognized.collect() }

        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    private companion object {
        const val FRAME_SIZE = 2
        val ALBUM = RecognizedMedia(artist = "The Paper Lanterns", title = "Night Ferry", format = MediaFormat.Vinyl)
    }
}

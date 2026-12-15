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
import dev.tkuenneth.librarian.testsupport.FakeModelStore
import dev.tkuenneth.librarian.testsupport.FakeRecordRecognizer
import dev.tkuenneth.librarian.testsupport.FakeRecordRepository
import dev.tkuenneth.librarian.testsupport.FakeScanCamera
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.MainDispatcherRule
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    private val modelStore = FakeModelStore()
    private val recognizer = FakeRecordRecognizer()
    private val repository = FakeRecordRepository()
    private val viewModel = ScanViewModel(camera, modelStore, recognizer, repository)
    private val frame = Bitmap.createBitmap(FRAME_SIZE, FRAME_SIZE, Bitmap.Config.ARGB_8888)

    private fun TestScope.observeWithModel() {
        modelStore.state.value = ModelState.Ready(MODEL_PATH)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
    }

    @Test
    fun withoutTheModel_theStateAsksForItAndTakesNoFrames() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        assertEquals(ScanState.ModelMissing, viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun downloadingTheModel_isAskedOfTheStoreAndShownWithItsProgress() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        viewModel.downloadModel()
        modelStore.state.value = ModelState.Downloading(HALF)
        assertEquals(1, modelStore.downloads)
        assertEquals(ScanState.ModelDownloading(HALF), viewModel.state.value)
    }

    @Test
    fun withTheModel_framesAreTakenOnlyWhileTheStateIsObserved() = runTest {
        modelStore.state.value = ModelState.Ready(MODEL_PATH)
        assertEquals(0, camera.frames.subscriptionCount.value)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        assertEquals(ScanState.Scanning, viewModel.state.value)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aFrameWithoutARecord_keepsScanning() = runTest {
        observeWithModel()
        camera.frames.emit(frame)
        assertEquals(listOf(MODEL_PATH), recognizer.modelPaths)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aRecordThatIsNotStored_isOfferedAndScanningStops() = runTest {
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        assertEquals(ScanState.New(NIGHT_FERRY), viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aRecordThatIsStored_isConfirmedWhateverItsCaseAndScanningStops() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        val shouted = NIGHT_FERRY.copy(artist = " ${NIGHT_FERRY.artist.uppercase()} ", album = NIGHT_FERRY.album.lowercase())
        recognizer.recognized = shouted
        camera.frames.emit(frame)
        assertEquals(ScanState.Stored(shouted), viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun theSameAlbumAsAnotherKind_isNotStored() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        val single = NIGHT_FERRY.copy(kind = GLASS_HARBOUR.kind)
        recognizer.recognized = single
        camera.frames.emit(frame)
        assertEquals(ScanState.New(single), viewModel.state.value)
    }

    @Test
    fun saving_storesTheRecordAndConfirmsIt() = runTest {
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        viewModel.save()
        assertEquals(listOf(NIGHT_FERRY), repository.records.value.map { it.record })
        assertEquals(ScanState.Stored(NIGHT_FERRY), viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun dismissing_storesNothingAndScansAgain() = runTest {
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        viewModel.resume()
        assertTrue(repository.records.value.isEmpty())
        assertEquals(ScanState.Scanning, viewModel.state.value)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aDismissedRecordStillInView_isNotOfferedAgain() = runTest {
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        viewModel.resume()
        camera.frames.emit(frame)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aDismissedRecord_isOfferedAgainOnceItHasLeftTheView() = runTest {
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        viewModel.resume()
        recognizer.recognized = null
        camera.frames.emit(frame)
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        assertEquals(ScanState.New(NIGHT_FERRY), viewModel.state.value)
    }

    @Test
    fun afterADismissal_anotherRecordIsOffered() = runTest {
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        viewModel.resume()
        recognizer.recognized = GLASS_HARBOUR
        camera.frames.emit(frame)
        assertEquals(ScanState.New(GLASS_HARBOUR), viewModel.state.value)
    }

    @Test
    fun continuingAfterAStoredRecord_scansAgainAndIgnoresItWhileInView() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        recognizer.recognized = NIGHT_FERRY
        camera.frames.emit(frame)
        viewModel.resume()
        camera.frames.emit(frame)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aModelThatFails_isReported() = runTest {
        observeWithModel()
        recognizer.failure = IllegalStateException()
        camera.frames.emit(frame)
        assertEquals(ScanState.Failed, viewModel.state.value)
    }

    private companion object {
        const val FRAME_SIZE = 2
        const val HALF = 0.5f
        const val MODEL_PATH = "/models/gemma.litertlm"
    }
}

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
import dev.tkuenneth.librarian.data.LibrarySelection
import dev.tkuenneth.librarian.record.RecognizedRecord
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
import org.junit.Assert.assertSame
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
    private val selection = LibrarySelection()
    private val viewModel = ScanViewModel(camera, modelStore, recognizer, repository, selection)
    private val frame = Bitmap.createBitmap(FRAME_SIZE, FRAME_SIZE, Bitmap.Config.ARGB_8888)

    private fun TestScope.observe() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
    }

    private fun TestScope.observeWithModel() {
        modelStore.state.value = ModelState.Ready(MODEL_PATH)
        observe()
    }

    private suspend fun show(record: RecognizedRecord?) {
        recognizer.recognized = record
        camera.frames.emit(frame)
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
    fun whileTheModelStarts_thatIsShownAndNoFramesAreTaken() = runTest {
        recognizer.loadGate.value = false
        observeWithModel()
        assertEquals(ScanState.ModelStarting, viewModel.state.value)
        assertEquals(listOf(MODEL_PATH), recognizer.modelPaths)
        assertEquals(0, camera.frames.subscriptionCount.value)
        recognizer.loadGate.value = true
        assertEquals(ScanState.Scanning, viewModel.state.value)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aModelThatCannotStart_isReportedAndTheFileIsCheckedAgain() = runTest {
        recognizer.loadFailure = IllegalStateException()
        observeWithModel()
        assertEquals(ScanState.ModelStartFailed, viewModel.state.value)
        assertEquals(1, modelStore.refreshes)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aStartedModel_isNotStartedAgainWhenTheStateIsObservedAgain() = runTest {
        modelStore.state.value = ModelState.Ready(MODEL_PATH)
        val first = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        first.cancel()
        testScheduler.advanceTimeBy(STOP_TIMEOUT_MILLIS + 1)
        observe()
        assertEquals(listOf(MODEL_PATH), recognizer.modelPaths)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aFrameWithoutARecord_keepsScanning() = runTest {
        observeWithModel()
        show(null)
        assertEquals(1, recognizer.recognitions)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aRecordThatIsNotStored_isOfferedAndScanningStops() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, feedbackPending = true), viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aRecordThatIsStored_isConfirmedWhateverItsCaseAndScanningStops() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        val shouted = NIGHT_FERRY.copy(artist = " ${NIGHT_FERRY.artist.uppercase()} ", album = NIGHT_FERRY.album.lowercase())
        show(shouted)
        assertEquals(ScanState.Stored(shouted, feedbackPending = true), viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun theSameAlbumAsAnotherKind_isNotStored() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        val single = NIGHT_FERRY.copy(kind = GLASS_HARBOUR.kind)
        show(single)
        assertEquals(ScanState.New(single, feedbackPending = true), viewModel.state.value)
    }

    @Test
    fun saving_storesTheRecordClosesTheDialogAndScansAgain() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.save()
        assertEquals(listOf(NIGHT_FERRY), repository.records.value.map { it.record })
        assertEquals(ScanState.Scanning, viewModel.state.value)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun theRecordJustSaved_isNotOfferedAgainWhileItStaysInView() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.save()
        show(NIGHT_FERRY)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun showingAStoredRecordInTheLibrary_selectsItThereAndScansAgain() = runTest {
        repository.save(GLASS_HARBOUR)
        repository.save(NIGHT_FERRY)
        observeWithModel()
        show(GLASS_HARBOUR)
        viewModel.showInLibrary()
        assertEquals(setOf(repository.idOf(GLASS_HARBOUR)), selection.selectedIds.value)
        assertEquals(repository.idOf(GLASS_HARBOUR), selection.revealId.value)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aNewRecord_cannotBeShownInTheLibrary() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.showInLibrary()
        assertTrue(selection.selectedIds.value.isEmpty())
        assertEquals(ScanState.New(NIGHT_FERRY, feedbackPending = true), viewModel.state.value)
    }

    @Test
    fun aRecognizedCover_isShownAndSavedWithTheRecord() = runTest {
        recognizer.cover = frame
        observeWithModel()
        show(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, feedbackPending = true, cover = frame), viewModel.state.value)
        viewModel.save()
        assertSame(frame, repository.covers[NIGHT_FERRY])
    }

    @Test
    fun aStoredRecord_isShownWithTheCoverJustSeen() = runTest {
        repository.save(NIGHT_FERRY)
        recognizer.cover = frame
        observeWithModel()
        show(NIGHT_FERRY)
        assertEquals(ScanState.Stored(NIGHT_FERRY, feedbackPending = true, cover = frame), viewModel.state.value)
    }

    @Test
    fun dismissing_storesNothingAndScansAgain() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.resume()
        assertTrue(repository.records.value.isEmpty())
        assertEquals(ScanState.Scanning, viewModel.state.value)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aDismissedRecordStillInView_isNotOfferedAgain() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.resume()
        camera.frames.emit(frame)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun aDismissedRecord_isOfferedAgainOnceItHasLeftTheView() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.resume()
        show(null)
        show(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, feedbackPending = true), viewModel.state.value)
    }

    @Test
    fun afterADismissal_anotherRecordIsOffered() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.resume()
        show(GLASS_HARBOUR)
        assertEquals(ScanState.New(GLASS_HARBOUR, feedbackPending = true), viewModel.state.value)
    }

    @Test
    fun continuingAfterAStoredRecord_scansAgainAndIgnoresItWhileInView() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.resume()
        camera.frames.emit(frame)
        assertEquals(ScanState.Scanning, viewModel.state.value)
    }

    @Test
    fun onceTheFeedbackIsGiven_itIsNoLongerPendingAndTheRecordStays() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        viewModel.feedbackGiven()
        assertEquals(ScanState.New(NIGHT_FERRY), viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun whileARecordIsShown_theModelSeesNoFurtherFrames() = runTest {
        observeWithModel()
        show(NIGHT_FERRY)
        camera.frames.emit(frame)
        assertEquals(1, recognizer.recognitions)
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
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

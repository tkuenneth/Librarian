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
import androidx.camera.viewfinder.core.FocusState
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    private val frame = Bitmap.createBitmap(FRAME_SIZE, FRAME_SIZE, Bitmap.Config.ARGB_8888)
    private val recognizer = FakeRecordRecognizer().apply { cover = frame }
    private val repository = FakeRecordRepository()
    private val selection = LibrarySelection()
    private val viewModel by lazy { ScanViewModel(camera, modelStore, recognizer, repository, selection) }

    private fun TestScope.observe() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
    }

    private fun TestScope.observeWithModel() {
        modelStore.state.value = ModelState.Ready(MODEL_PATH)
        observe()
    }

    private suspend fun recognize(record: RecognizedRecord?) {
        recognizer.recognized = record
        viewModel.capture()
        camera.frames.emit(frame)
    }

    @Test
    fun beforeTheModelIsKnown_nothingIsCaptured() = runTest {
        viewModel.capture()
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun withoutTheModel_theStateAsksForItAndNothingIsCaptured() = runTest {
        observe()
        viewModel.capture()
        assertEquals(ScanState.ModelMissing, viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun downloadingTheModel_isAskedOfTheStoreAndShownWithItsProgress() = runTest {
        observe()
        viewModel.downloadModel()
        modelStore.state.value = ModelState.Downloading(HALF)
        assertEquals(1, modelStore.downloads)
        assertEquals(ScanState.ModelDownloading(HALF), viewModel.state.value)
    }

    @Test
    fun withTheModel_noFrameIsTakenUntilTheButtonIsPressed() = runTest {
        observeWithModel()
        assertEquals(ScanState.Ready, viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
        viewModel.capture()
        assertEquals(ScanState.Recognizing, viewModel.state.value)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun onePress_sendsOneFrameToTheModel() = runTest {
        observeWithModel()
        viewModel.capture()
        viewModel.capture()
        assertEquals(1, camera.frames.subscriptionCount.value)
        camera.frames.emit(frame)
        camera.frames.emit(frame)
        assertEquals(1, recognizer.recognitions)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun notWaitingForThePictureAnyMore_endsTheCapture() = runTest {
        observeWithModel()
        viewModel.capture()
        viewModel.stopWaitingForPicture()
        assertEquals(ScanState.Ready, viewModel.state.value)
        camera.frames.emit(frame)
        assertEquals(0, recognizer.recognitions)
        assertEquals(ScanState.Ready, viewModel.state.value)
    }

    @Test
    fun onceThePictureIsTaken_theAnswerIsKept() = runTest {
        observeWithModel()
        recognize(NIGHT_FERRY)
        viewModel.stopWaitingForPicture()
        assertEquals(ScanState.New(NIGHT_FERRY, frame), viewModel.state.value)
    }

    @Test
    fun whileTheModelStarts_thatIsShownAndNothingIsCaptured() = runTest {
        recognizer.loadGate.value = false
        observeWithModel()
        viewModel.capture()
        assertEquals(ScanState.ModelStarting, viewModel.state.value)
        assertEquals(listOf(MODEL_PATH), recognizer.modelPaths)
        assertEquals(0, camera.frames.subscriptionCount.value)
        recognizer.loadGate.value = true
        assertEquals(ScanState.Ready, viewModel.state.value)
    }

    @Test
    fun aModelThatCannotStart_isReportedAndTheFileIsCheckedAgain() = runTest {
        recognizer.loadFailure = IllegalStateException()
        observeWithModel()
        assertEquals(ScanState.ModelStartFailed, viewModel.state.value)
        assertEquals(1, modelStore.refreshes)
    }

    @Test
    fun aStartedModel_isNotStartedAgainWhenTheStateIsObservedAgain() = runTest {
        modelStore.state.value = ModelState.Ready(MODEL_PATH)
        val first = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        first.cancel()
        testScheduler.advanceTimeBy(STOP_TIMEOUT_MILLIS + 1)
        observe()
        assertEquals(listOf(MODEL_PATH), recognizer.modelPaths)
        assertEquals(ScanState.Ready, viewModel.state.value)
    }

    @Test
    fun aPictureWithoutARecord_isReportedAndAnotherCanBeTaken() = runTest {
        observeWithModel()
        recognize(null)
        assertEquals(ScanState.NotRecognized, viewModel.state.value)
        viewModel.resume()
        recognize(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, frame), viewModel.state.value)
    }

    @Test
    fun aRecordThatIsNotStored_isOffered() = runTest {
        observeWithModel()
        recognize(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, frame), viewModel.state.value)
    }

    @Test
    fun aRecordThatIsStored_isFoundWhateverItsCase() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        val shouted = NIGHT_FERRY.copy(artist = " ${NIGHT_FERRY.artist.uppercase()} ", album = NIGHT_FERRY.album.lowercase())
        recognize(shouted)
        assertEquals(ScanState.Stored(shouted, frame), viewModel.state.value)
    }

    @Test
    fun theSameAlbumAsAnotherKind_isNotStored() = runTest {
        repository.save(NIGHT_FERRY)
        observeWithModel()
        val single = NIGHT_FERRY.copy(kind = GLASS_HARBOUR.kind)
        recognize(single)
        assertEquals(ScanState.New(single, frame), viewModel.state.value)
    }

    @Test
    fun saving_storesTheRecordAndClosesTheDialog() = runTest {
        observeWithModel()
        recognize(NIGHT_FERRY)
        viewModel.save()
        assertEquals(listOf(NIGHT_FERRY), repository.records.value.map { it.record })
        assertEquals(ScanState.Ready, viewModel.state.value)
    }

    @Test
    fun dismissing_storesNothingAndTheSameRecordCanBeCapturedAgain() = runTest {
        observeWithModel()
        recognize(NIGHT_FERRY)
        viewModel.resume()
        assertTrue(repository.records.value.isEmpty())
        assertEquals(ScanState.Ready, viewModel.state.value)
        recognize(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, frame), viewModel.state.value)
    }

    @Test
    fun showingAStoredRecordInTheLibrary_selectsItThereAndClosesTheDialog() = runTest {
        repository.save(GLASS_HARBOUR)
        repository.save(NIGHT_FERRY)
        observeWithModel()
        recognize(GLASS_HARBOUR)
        viewModel.showInLibrary()
        assertEquals(setOf(repository.idOf(GLASS_HARBOUR)), selection.selectedIds.value)
        assertEquals(repository.idOf(GLASS_HARBOUR), selection.revealId.value)
        assertEquals(ScanState.Ready, viewModel.state.value)
    }

    @Test
    fun aNewRecord_cannotBeShownInTheLibrary() = runTest {
        observeWithModel()
        recognize(NIGHT_FERRY)
        viewModel.showInLibrary()
        assertTrue(selection.selectedIds.value.isEmpty())
        assertEquals(ScanState.New(NIGHT_FERRY, frame), viewModel.state.value)
    }

    @Test
    fun theModel_isToldEveryKnownArtistOnceAndTheLatestFirst() = runTest {
        repository.save(NIGHT_FERRY)
        repository.save(NIGHT_FERRY.copy(artist = NIGHT_FERRY.artist.uppercase(), album = GLASS_HARBOUR.album))
        repository.save(NIGHT_FERRY.copy(album = NIGHT_FERRY.album.reversed()))
        repository.save(GLASS_HARBOUR)
        observeWithModel()
        recognize(null)
        assertEquals(listOf(GLASS_HARBOUR.artist, NIGHT_FERRY.artist), recognizer.knownArtists)
    }

    @Test
    fun aRecognizedCover_isSavedWithTheRecord() = runTest {
        observeWithModel()
        recognize(NIGHT_FERRY)
        viewModel.save()
        assertSame(frame, repository.covers[NIGHT_FERRY])
    }

    @Test
    fun aModelThatFails_isReportedAndAnotherPictureCanBeTaken() = runTest {
        observeWithModel()
        recognizer.failure = IllegalStateException()
        recognize(NIGHT_FERRY)
        assertEquals(ScanState.Failed, viewModel.state.value)
        recognizer.failure = null
        viewModel.resume()
        recognize(NIGHT_FERRY)
        assertEquals(ScanState.New(NIGHT_FERRY, frame), viewModel.state.value)
    }

    @Test
    fun aPress_focusesBeforeThePictureIsTaken() = runTest {
        camera.focusGate.value = false
        observeWithModel()
        viewModel.capture()
        assertEquals(1, camera.focusRequests)
        assertEquals(ScanState.Recognizing, viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
        camera.focusGate.value = true
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun notWaitingForTheFocusAnyMore_endsTheCapture() = runTest {
        camera.focusGate.value = false
        observeWithModel()
        viewModel.capture()
        viewModel.stopWaitingForPicture()
        camera.focusGate.value = true
        assertEquals(ScanState.Ready, viewModel.state.value)
        assertEquals(0, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aTap_isShownUntilItsFocusIsReleased() = runTest {
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        assertEquals(TapFocus(TAPPED, isFocused = false), viewModel.tapFocus.value)
        viewModel.tapToFocus(TAPPED, FocusState.FOCUSED)
        testScheduler.advanceTimeBy(TAP_FOCUS_MILLIS)
        assertEquals(TapFocus(TAPPED, isFocused = true), viewModel.tapFocus.value)
        testScheduler.advanceTimeBy(1)
        assertNull(viewModel.tapFocus.value)
    }

    @Test
    fun aTapThatCannotFocus_isNotShownAnyMore() = runTest {
        listOf(FocusState.NOT_FOCUSED, FocusState.FAILED).forEach { result ->
            viewModel.tapToFocus(TAPPED, FocusState.STARTED)
            viewModel.tapToFocus(TAPPED, result)
            assertNull(viewModel.tapFocus.value)
        }
    }

    @Test
    fun theLateResultOfAnEarlierTap_doesNotChangeTheLatestOne() = runTest {
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        testScheduler.advanceTimeBy(TAP_FOCUS_MILLIS / 2)
        viewModel.tapToFocus(TAPPED_LATER, FocusState.STARTED)
        viewModel.tapToFocus(TAPPED, FocusState.FAILED)
        testScheduler.advanceTimeBy(TAP_FOCUS_MILLIS)
        assertEquals(TapFocus(TAPPED_LATER, isFocused = false), viewModel.tapFocus.value)
    }

    @Test
    fun aPressAfterATap_keepsTheTappedFocus() = runTest {
        observeWithModel()
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        viewModel.tapToFocus(TAPPED, FocusState.FOCUSED)
        viewModel.capture()
        assertEquals(0, camera.focusRequests)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aPressDuringATapsFocus_waitsForItsResult() = runTest {
        observeWithModel()
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        viewModel.capture()
        assertEquals(0, camera.frames.subscriptionCount.value)
        viewModel.tapToFocus(TAPPED, FocusState.FOCUSED)
        assertEquals(0, camera.focusRequests)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aPressAfterATapThatCannotFocus_focusesItself() = runTest {
        observeWithModel()
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        viewModel.capture()
        viewModel.tapToFocus(TAPPED, FocusState.NOT_FOCUSED)
        assertEquals(1, camera.focusRequests)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun aPressDuringATapWithoutAResult_focusesItselfOnceTheTapIsOver() = runTest {
        observeWithModel()
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        viewModel.capture()
        testScheduler.advanceTimeBy(TAP_FOCUS_MILLIS + 1)
        assertEquals(1, camera.focusRequests)
        assertEquals(1, camera.frames.subscriptionCount.value)
    }

    @Test
    fun showingTheCameraAgain_forgetsTheTap() = runTest {
        viewModel.tapToFocus(TAPPED, FocusState.STARTED)
        viewModel.showCamera(TestLifecycleOwner(Lifecycle.State.RESUMED), emptyFlow())
        assertNull(viewModel.tapFocus.value)
    }

    private companion object {
        val TAPPED = Offset(120f, 340f)
        val TAPPED_LATER = Offset(500f, 60f)
        const val FRAME_SIZE = 2
        const val HALF = 0.5f
        const val MODEL_PATH = "/models/gemma.litertlm"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

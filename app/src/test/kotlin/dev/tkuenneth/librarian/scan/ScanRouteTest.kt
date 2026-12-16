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
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.activity.FullyDrawnReporter
import androidx.activity.FullyDrawnReporterOwner
import androidx.activity.compose.LocalFullyDrawnReporterOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.data.LibrarySelection
import dev.tkuenneth.librarian.testsupport.FakeModelStore
import dev.tkuenneth.librarian.testsupport.FakeRecordRecognizer
import dev.tkuenneth.librarian.testsupport.FakeRecordRepository
import dev.tkuenneth.librarian.testsupport.FakeScanCamera
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ScanRouteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val camera = FakeScanCamera()
    private val modelStore = FakeModelStore().apply { state.value = ModelState.Ready(MODEL_PATH) }
    private val recognizer = FakeRecordRecognizer()
    private val repository = FakeRecordRepository()
    private val selection = LibrarySelection()
    private val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
    private var isOnScan by mutableStateOf(true)
    private var shownInLibrary = 0
    private val performed = mutableListOf<HapticFeedbackType>()
    private val haptics = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private var fullyDrawnReported = false
    private val reportsAtOnce = object : FullyDrawnReporterOwner {
        override val fullyDrawnReporter = FullyDrawnReporter(Runnable::run) { fullyDrawnReported = true }
    }

    private fun showRoute(hasCameraPermission: Boolean = true) {
        if (hasCameraPermission) shadowOf(application).grantPermissions(android.Manifest.permission.CAMERA)
        val viewModel = ScanViewModel(camera, modelStore, recognizer, repository, selection)
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalHapticFeedback provides haptics,
                LocalLifecycleOwner provides lifecycleOwner,
                LocalFullyDrawnReporterOwner provides reportsAtOnce,
            ) {
                LibrarianTheme {
                    if (isOnScan) ScanRoute(onShowInLibrary = { shownInLibrary++ }, viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private val captureButton = application.getString(R.string.recognize_record)

    private fun capture() {
        composeTestRule.onNodeWithContentDescription(captureButton).performClick()
        composeTestRule.waitForIdle()
    }

    private fun see(frame: Bitmap = Bitmap.createBitmap(FRAME_SIZE, FRAME_SIZE, Bitmap.Config.ARGB_8888)) {
        composeTestRule.runOnIdle { runBlocking { camera.frames.emit(frame) } }
        composeTestRule.waitForIdle()
    }

    @Test
    fun whileThePreviewIsMissing_theScreenIsNotReportedAsFullyDrawn() {
        showRoute()
        assertFalse(fullyDrawnReported)
    }

    @Test
    fun whenTheCameraMayNotBeUsedYet_theScreenIsReportedAsFullyDrawn() {
        showRoute(hasCameraPermission = false)
        assertTrue(fullyDrawnReported)
    }

    @Test
    fun theCamera_isShownInTheSizeOfThePreview() {
        showRoute()
        val viewfinder = camera.viewfinders.last()
        assertTrue(viewfinder.width > 0 && viewfinder.height > 0)
    }

    @Test
    fun turningTheDisplayUpsideDown_reachesTheCameraWithoutStartingItAgain() {
        showRoute()
        val before = camera.viewfinders.last()
        val display = application.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        composeTestRule.runOnIdle { shadowOf(display).setRotation(Surface.ROTATION_180) }
        composeTestRule.waitForIdle()
        assertEquals(before.copy(rotation = Surface.ROTATION_180), camera.viewfinders.last())
        assertEquals(1, camera.shownTo.size)
    }

    @Test
    fun pressingTheButton_buzzesAtOnceAndShowsThatTheModelWorks() {
        showRoute()
        assertTrue(performed.isEmpty())
        capture()
        assertEquals(listOf(HapticFeedbackType.Confirm), performed)
        assertEquals(0, recognizer.recognitions)
        composeTestRule.onNodeWithTag(RECOGNIZING_TAG).assertIsDisplayed()
    }

    private fun assertNothingIsCapturedWithoutAPress() {
        see()
        assertEquals(0, recognizer.recognitions)
        composeTestRule.onNodeWithContentDescription(captureButton).assertIsDisplayed()
    }

    @Test
    fun leavingScanBeforeThePictureIsTaken_endsTheCapture() {
        showRoute()
        capture()
        isOnScan = false
        composeTestRule.waitForIdle()
        isOnScan = true
        composeTestRule.waitForIdle()
        assertNothingIsCapturedWithoutAPress()
    }

    @Test
    fun leavingTheAppBeforeThePictureIsTaken_endsTheCapture() {
        showRoute()
        capture()
        composeTestRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeTestRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeTestRule.waitForIdle()
        assertNothingIsCapturedWithoutAPress()
    }

    @Test
    fun theAnswer_isShownWithoutAnotherBuzz() {
        recognizer.recognized = NIGHT_FERRY
        showRoute()
        capture()
        see()
        composeTestRule.onNodeWithTag(RECOGNIZING_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertIsDisplayed()
        assertEquals(listOf(HapticFeedbackType.Confirm), performed)
    }

    @Test
    fun savingTheRecord_closesTheDialog() {
        recognizer.recognized = NIGHT_FERRY
        showRoute()
        capture()
        see()
        composeTestRule.onNodeWithText(application.getString(R.string.save)).performClick()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertDoesNotExist()
        assertEquals(listOf(NIGHT_FERRY), repository.records.value.map { it.record })
    }

    @Test
    fun showInLibrary_selectsTheRecordAndLeavesScan() {
        runBlocking { repository.save(NIGHT_FERRY) }
        recognizer.recognized = NIGHT_FERRY
        showRoute()
        capture()
        see()
        composeTestRule.onNodeWithText(application.getString(R.string.show_in_library)).performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, shownInLibrary)
        assertEquals(1, selection.selectedIds.value.size)
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertDoesNotExist()
    }

    private companion object {
        const val FRAME_SIZE = 2
        const val MODEL_PATH = "/models/gemma.litertlm"
    }
}

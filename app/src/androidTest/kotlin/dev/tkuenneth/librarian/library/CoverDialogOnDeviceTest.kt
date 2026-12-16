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

package dev.tkuenneth.librarian.library

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CoverDialogOnDeviceTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val scrim = hasContentDescription(context.getString(R.string.close_cover))
    private val cover = hasContentDescription(ALBUM)

    @Test
    fun theCover_coversTheWholeScreen_andARealTapOrBackClosesIt() {
        val stored = StoredRecord(1, RecognizedRecord("The Paper Lanterns", ALBUM, RecordKind.Lp))
        var shown by mutableStateOf<StoredRecord?>(stored)
        composeTestRule.setContent {
            LibrarianTheme {
                Box(Modifier.fillMaxSize())
                CoverDialog(shown, onDismiss = { shown = null })
            }
        }
        composeTestRule.waitUntilExactlyOneExists(cover, TIMEOUT)
        val size = composeTestRule.onNode(scrim).fetchSemanticsNode().size
        assertEquals(device.displayWidth, size.width)
        assertEquals(device.displayHeight, size.height)

        device.click(device.displayWidth / 2, device.displayHeight / 2)
        composeTestRule.waitUntilDoesNotExist(cover, TIMEOUT)

        shown = stored
        composeTestRule.waitUntilExactlyOneExists(cover, TIMEOUT)
        device.pressBack()
        composeTestRule.waitUntilDoesNotExist(cover, TIMEOUT)
    }

    private companion object {
        const val ALBUM = "Night Ferry"
        const val TIMEOUT = 15_000L
    }
}

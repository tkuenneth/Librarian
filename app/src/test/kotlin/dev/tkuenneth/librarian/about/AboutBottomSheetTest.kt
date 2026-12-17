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

package dev.tkuenneth.librarian.about

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.Insets
import androidx.core.net.toUri
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tkuenneth.librarian.DEFAULT_FADING_EDGE_HEIGHT
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
class AboutBottomSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val application = shadowOf(ApplicationProvider.getApplicationContext<Application>())
    private val openSourceLicenses = context.getString(R.string.open_source_licenses)
    private val sourceCode = context.getString(R.string.source_code)

    @Test
    fun about_showsTheIconNameVersionCopyrightLicenceAndIconAttribution() {
        show()
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val version = context.getString(
            R.string.version_format,
            packageInfo.versionName.orEmpty(),
            PackageInfoCompat.getLongVersionCode(packageInfo),
        )

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.app_name)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.app_name)).assertIsDisplayed()
        composeTestRule.onNodeWithText(version).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.copyright)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.license_note)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.third_party_note)).assertIsDisplayed()
    }

    @Test
    fun openSourceLicenses_comesBeforeTheSourceCodeLink() {
        show()

        val licences = composeTestRule.onNodeWithText(openSourceLicenses).getUnclippedBoundsInRoot()
        val source = composeTestRule.onNodeWithText(sourceCode).getUnclippedBoundsInRoot()

        assertTrue("Open source licenses at ${licences.top} is not above Source code at ${source.top}", licences.bottom <= source.top)
    }

    @Test
    fun sourceCode_opensTheRepositoryInABrowser() {
        show()

        composeTestRule.onNodeWithText(sourceCode).performScrollTo().performClick()

        val started = application.nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(context.getString(R.string.source_code_url).toUri(), started.data)
    }

    @Test
    fun withoutABrowser_theSourceCodeLinkSaysSoInsteadOfCrashing() {
        application.checkActivities(true)
        show()

        composeTestRule.onNodeWithText(sourceCode).performScrollTo().performClick()

        assertNull(application.nextStartedActivity)
        assertEquals(context.getString(R.string.something_went_wrong), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun openSourceLicenses_listsTheLibrariesTheAppShips() {
        show()

        composeTestRule.onNodeWithText(openSourceLicenses).performScrollTo().performClick()

        composeTestRule.waitUntil("The licences sheet does not list $A_LIBRARY_THE_APP_SHIPS", LIBRARIES_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithText(A_LIBRARY_THE_APP_SHIPS).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun tappingLibyuvOnTheLicencesSheet_showsItsWholeLicense() {
        val license = File("../third_party/libyuv/LICENSE").readText()
        show()
        composeTestRule.onNodeWithText(openSourceLicenses).performScrollTo().performClick()
        composeTestRule.waitUntil("The licences sheet does not list $A_LIBRARY_THE_APP_SHIPS", LIBRARIES_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithText(A_LIBRARY_THE_APP_SHIPS).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(LIBYUV))

        composeTestRule.onNodeWithText(LIBYUV).performClick()

        assertNull("Tapping the license left the app", application.nextStartedActivity)
        val shown = composeTestRule.onNodeWithText(A_SENTENCE_OF_THE_LICENSE, substring = true)
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(separator = "") { it.text }
        assertEquals(license.wordsInOrder(), shown.wordsInOrder())
    }

    @Test
    @Config(qualifiers = "w360dp-h240dp")
    fun inAShortWindow_theLastEntryCanBeScrolledIntoView() {
        show()
        composeTestRule.onNodeWithText(sourceCode).assertIsNotDisplayed()

        composeTestRule.onNodeWithText(sourceCode).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h240dp")
    fun scrolledToTheEnd_theLastEntryEndsAboveTheNavigationBar() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, NAVIGATION_BAR))
            .build()
        val icon = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap()
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                LibrarianTheme { AboutContent(icon, "", {}, {}) }
            }
        }

        composeTestRule.onNode(hasScrollAction()).performTouchInput { repeat(SWIPES_TO_THE_END) { swipeUp() } }

        val bar = with(composeTestRule.density) { NAVIGATION_BAR.toDp() }
        val window = composeTestRule.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        val lastEntry = composeTestRule.onNodeWithText(sourceCode).getUnclippedBoundsInRoot()
        assertEquals((window.bottom - bar).value, lastEntry.bottom.value, ROUNDING)
    }

    @Test
    fun theIcon_startsBelowTheFade() {
        show()

        val list = composeTestRule.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        val icon = composeTestRule.onNodeWithContentDescription(context.getString(R.string.app_name)).getUnclippedBoundsInRoot()

        assertEquals(DEFAULT_FADING_EDGE_HEIGHT, icon.top - list.top)
    }

    private fun String.wordsInOrder(): List<String> = trim().split(Regex("""\s+"""))

    private fun show() {
        composeTestRule.setContent { LibrarianTheme { AboutBottomSheet(onDismissRequest = {}) } }
        composeTestRule.waitForIdle()
    }

    private companion object {
        const val NAVIGATION_BAR = 48
        const val SWIPES_TO_THE_END = 3
        const val ROUNDING = 1f
        const val A_LIBRARY_THE_APP_SHIPS = "AboutLibraries Core Library"
        const val LIBRARIES_TIMEOUT_MILLIS = 10_000L
        const val LIBYUV = "libyuv"
        const val A_SENTENCE_OF_THE_LICENSE = "Redistribution and use in source and binary forms"
    }
}

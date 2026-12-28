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

package dev.tkuenneth.librarian

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShippedLicenseTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val page =
        JSONObject(context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() })
    private val libraries = page.getJSONArray("libraries").let { all -> List(all.length(), all::getJSONObject) }

    @Test
    fun theLicencesPage_listsLibyuvFromCameraX_withTheTextOfItsLicense() {
        assertEquals(listOf(File("../third_party/libyuv/LICENSE").readText()), licenseTextsOf(library("org.chromium.libyuv:libyuv")))
    }

    @Test
    fun theLicencesPage_showsTheNoticesOfJakartaInject_besideItsLicense() {
        val texts = licenseTextsOf(library("jakarta.inject:jakarta.inject-api"))

        assertTrue("The Apache License is missing", texts.any { APACHE_LICENSE in it })
        assertTrue("The notices are missing", File("../third_party/jakarta.inject/NOTICE.md").readText() in texts)
    }

    @Test
    fun theLicencesPage_listsComponentsBundledWithTheLibraries_withTheirOwnCopyrightLines() {
        val copyrightOfComponent = mapOf(
            "Zstandard" to "Copyright (c) Meta Platforms, Inc. and affiliates.",
            "aho-corasick" to "Copyright (c) 2015 Andrew Gallant",
            "XCB library" to "Copyright (C) 2001-2006 Bart Massey, Jamey Sharp, and Josh Triplett.",
            "J2ObjC" to APACHE_LICENSE,
        )

        copyrightOfComponent.forEach { (component, copyright) ->
            val texts = licenseTextsOf(library("third-party-notice:$component"))
            assertTrue("$component is listed without: $copyright", texts.any { copyright in it })
        }
    }

    @Test
    fun theLicencesPage_takesNoLineInsideANoticeForAComponent() {
        val components = libraries.map { it.getString("name") }

        assertEquals(emptyList<String>(), components.filter { it == "Files" || it.startsWith("From ") })
    }

    @Test
    fun everyLicenceOnThePage_hasATextOrAnAddress() {
        val licenses = page.getJSONObject("licenses")

        val withoutBoth = licenses.keys().asSequence().map(licenses::getJSONObject)
            .filter { it.optString("content").isBlank() && it.optString("url").isBlank() }.map { it.getString("name") }.toList()

        assertEquals(emptyList<String>(), withoutBoth)
    }

    @Test
    fun noLicenceOnThePage_hasABlankWhereTheCopyrightHolderBelongs() {
        val licenses = page.getJSONObject("licenses")

        val withBlanks = licenses.keys().asSequence().filterNot { it.startsWith(BUNDLED_NOTICE) }
            .filter { BLANK in licenses.getJSONObject(it).optString("content") }.toList()

        assertEquals(emptyList<String>(), withBlanks)
    }

    @Test
    fun theTextOfLibyuv_isShownOnlyAtCameraXAndLibyuv() {
        val text = File("../third_party/libyuv/LICENSE").readText()
        val showingIt = libraries.filter { text in licenseTextsOf(it) }.map { it.getString("uniqueId") }

        assertEquals(setOf("androidx.camera:camera-core", "org.chromium.libyuv:libyuv"), showingIt.toSet())
    }

    private fun library(uniqueId: String): JSONObject = checkNotNull(libraries.singleOrNull { it.getString("uniqueId") == uniqueId }) {
        "The licences page does not list $uniqueId among ${libraries.size} libraries"
    }

    private fun licenseTextsOf(library: JSONObject): List<String> = library.getJSONArray("licenses").let { hashes ->
        List(hashes.length()) { page.getJSONObject("licenses").getJSONObject(hashes.getString(it)).getString("content") }
    }

    private companion object {
        const val APACHE_LICENSE = "Apache License"
        const val BUNDLED_NOTICE = "notice-"
        val BLANK = Regex("<<var|copyright (\\(c\\) )?[<\\[]year[>\\]] [<\\[](owner|copyright holders?|fullname)[>\\]]", RegexOption.IGNORE_CASE)
    }
}

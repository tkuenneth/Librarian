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

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArtworkTest {

    @get:Rule
    val project = TemporaryFolder()

    @Before
    fun requireTheTools() {
        listOf(PYTHON, "rsvg-convert", "magick").forEach { assumeTrue("$it is not available", isAvailable(it)) }
    }

    @Test
    fun theIconScript_writesTheCommittedIcons_byteForByte() {
        val script = File("../$ICON_SCRIPT").copyTo(File(project.root, ICON_SCRIPT))

        run(script)

        assertWritten(ICONS, besides = ICON_SCRIPT)
    }

    @Test
    fun thePreviewScript_writesTheCommittedPreview_byteForByte() {
        run(File("../$PREVIEW_SCRIPT"), project.root.path)

        assertWritten(setOf(PREVIEW))
    }

    private fun run(script: File, vararg arguments: String) {
        val process = ProcessBuilder(PYTHON, "-I", script.path, *arguments).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        assertEquals("The script failed: $log", 0, process.waitFor())
    }

    private fun assertWritten(expected: Set<String>, besides: String? = null) {
        val files = project.root.walk().filter(File::isFile).map { it.relativeTo(project.root).invariantSeparatorsPath }
        assertEquals(expected, files.toSet() - setOfNotNull(besides))
        expected.forEach { file ->
            assertArrayEquals(
                "$file differs from what the script writes",
                File(project.root, file).readBytes(),
                File("../$file").readBytes(),
            )
        }
    }

    private fun isAvailable(tool: String) =
        runCatching { ProcessBuilder(tool, "--version").start().waitFor() == 0 }.getOrDefault(false)

    private companion object {
        const val PYTHON = "python3"
        const val ICON_SCRIPT = "artwork/render_app_icon.py"
        const val PREVIEW_SCRIPT = "artwork/render_github_preview.py"
        const val PREVIEW = "artwork/GitHub social media preview.png"
        const val RES = "app/src/main/res"
        val ICONS = setOf(
            "artwork/app_icon.svg",
            "artwork/play_store_icon.png",
            "$RES/drawable/ic_launcher_foreground.xml",
            "$RES/drawable/ic_launcher_monochrome.xml",
            "$RES/mipmap-anydpi/ic_launcher.xml",
            "$RES/values/ic_launcher_background.xml",
        )
    }
}

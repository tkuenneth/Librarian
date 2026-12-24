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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArtworkTest {

    @get:Rule
    val project = TemporaryFolder()

    @Test
    fun theIconScript_writesTheCommittedIcons_byteForByte() {
        listOf(PYTHON, "rsvg-convert", "magick").forEach { assumeTrue("$it is not available", isAvailable(it)) }
        val script = File("../$SCRIPT").copyTo(File(project.root, SCRIPT))

        val process = ProcessBuilder(PYTHON, "-I", script.path).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        assertEquals("The script failed: $log", 0, process.waitFor())

        val written = project.root.walk().filter(File::isFile).map { it.relativeTo(project.root).invariantSeparatorsPath }
        assertEquals(ICONS, written.toSet() - SCRIPT)
        ICONS.forEach { icon ->
            assertArrayEquals(
                "$icon differs from what the script writes",
                File(project.root, icon).readBytes(),
                File("../$icon").readBytes(),
            )
        }
    }

    private fun isAvailable(tool: String) =
        runCatching { ProcessBuilder(tool, "--version").start().waitFor() == 0 }.getOrDefault(false)

    private companion object {
        const val PYTHON = "python3"
        const val SCRIPT = "artwork/render_app_icon.py"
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

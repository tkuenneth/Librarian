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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BaselineProfileTest {

    @Test
    fun theBaselineProfile_namesTheAppTheViewfinderAndTheCovers_byTheirRealNames() {
        val classes = classesIn(BASELINE_PROFILE)
        listOf(MAIN_ACTIVITY, SCAN, LIBRARY, VIEWFINDER, COVER_IMAGE).forEach {
            assertTrue("The baseline profile does not name $it", it in classes)
        }
    }

    @Test
    fun theStartupProfile_namesTheActivityTheAppStartsWith_byItsRealName() {
        assertTrue("The startup profile does not name $MAIN_ACTIVITY", MAIN_ACTIVITY in classesIn(STARTUP_PROFILE))
    }

    @Test
    fun noProfile_namesAClassWithoutAPackage_asAnObfuscatedBuildWould() {
        listOf(BASELINE_PROFILE, STARTUP_PROFILE).forEach { profile ->
            assertEquals("Classes without a package in $profile", emptyList<String>(), classesIn(profile).filter { '/' !in it }.take(SHOWN_AT_MOST))
        }
    }

    private fun classesIn(profile: String): Set<String> {
        val rules = File(PROFILES, profile).readLines().filter { it.isNotBlank() }
        assertTrue("$profile holds no rules", rules.isNotEmpty())
        return rules.map { rule -> rule.substring(rule.indexOf('L'), rule.indexOf(';') + 1) }.toSet()
    }

    private companion object {
        const val PROFILES = "src/release/generated/baselineProfiles"
        const val BASELINE_PROFILE = "baseline-prof.txt"
        const val STARTUP_PROFILE = "startup-prof.txt"
        const val MAIN_ACTIVITY = "Ldev/tkuenneth/librarian/MainActivity;"
        const val SCAN = "Ldev/tkuenneth/librarian/scan/ScanScreenKt;"
        const val LIBRARY = "Ldev/tkuenneth/librarian/library/LibraryScreenKt;"
        const val VIEWFINDER = "Landroidx/camera/compose/CameraXViewfinderKt;"
        const val COVER_IMAGE = "Lcoil3/compose/AsyncImagePainter;"
        const val SHOWN_AT_MOST = 5
    }
}

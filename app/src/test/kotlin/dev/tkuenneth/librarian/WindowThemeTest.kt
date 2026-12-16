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
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WindowThemeTest {

    private fun windowThemeIsLight(): Boolean {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val value = TypedValue()
        val found = ContextThemeWrapper(context, context.applicationInfo.theme).theme
            .resolveAttribute(android.R.attr.isLightTheme, value, true)
        assertTrue("the window theme says whether it is light", found)
        return value.data != 0
    }

    @Test
    @Config(qualifiers = "notnight")
    fun inLightMode_theWindowIsLight() = assertTrue(windowThemeIsLight())

    @Test
    @Config(qualifiers = "night")
    fun inDarkMode_theWindowIsDark() = assertFalse(windowThemeIsLight())
}

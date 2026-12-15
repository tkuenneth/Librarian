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

package dev.tkuenneth.librarian.backup

import android.content.Context
import android.graphics.Bitmap
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import dev.tkuenneth.librarian.data.CoverStore
import dev.tkuenneth.librarian.di.DataModule
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

annotation class BackupRoundTrip

@BackupRoundTrip
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val records = InstrumentationRegistry.getArguments().getString("records", "3").toInt()
    private val allCoversFit = InstrumentationRegistry.getArguments().getString("allCoversFit", "true").toBoolean()
    private val repository =
        DataModule.recordRepository(DataModule.database(context), CoverStore(context, Dispatchers.IO))
    private val preferences = context.getSharedPreferences("round_trip", Context.MODE_PRIVATE)
    private val settings = File(context.filesDir, "datastore/round_trip.preferences_pb")
    private val model = File(context.getExternalFilesDir(null), "model.bin")
    private val cached = File(context.cacheDir, "cached.bin")

    private fun record(number: Int) = RecognizedRecord("Artist $number", "Album $number", RecordKind.Lp)

    private fun noise(seed: Int): Bitmap {
        val random = Random(seed)
        return Bitmap.createBitmap(
            IntArray(COVER_SIDE * COVER_SIDE) { random.nextInt() or OPAQUE }, COVER_SIDE, COVER_SIDE, Bitmap.Config.ARGB_8888
        )
    }

    @Test
    fun fill() = runBlocking {
        repeat(records) { repository.save(record(it), noise(it)) }
        preferences.edit(commit = true) { putString(KEY, VALUE) }
        checkNotNull(settings.parentFile).mkdirs()
        settings.writeText(VALUE)
        model.writeBytes(ByteArray(LARGE_FILE_SIZE))
        cached.writeBytes(ByteArray(LARGE_FILE_SIZE))
    }

    @Test
    fun check() = runBlocking {
        val restored = repository.records.first()
        assertThat(restored.map { it.record }).containsExactlyElementsIn(List(records, ::record))
        assertThat(preferences.getString(KEY, null)).isEqualTo(VALUE)
        assertThat(settings.readText()).isEqualTo(VALUE)
        assertThat(model.exists()).isFalse()
        assertThat(cached.exists()).isFalse()
        val withCover = restored.filter { it.cover?.exists() == true }.map { it.record }
        if (allCoversFit) {
            assertThat(withCover).hasSize(records)
        } else {
            assertThat(withCover).contains(record(records - 1))
            assertThat(withCover).doesNotContain(record(0))
        }
    }

    private companion object {
        const val COVER_SIDE = 640
        const val OPAQUE = 0xFF shl 24
        const val KEY = "key"
        const val VALUE = "restored"
        const val LARGE_FILE_SIZE = 30 * 1024 * 1024
    }
}
